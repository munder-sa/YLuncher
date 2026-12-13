package com.gt8d.launcher.media

import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.net.Uri
import android.util.Log
import com.gt8d.launcher.diag.DiagLog

/** Callbacks update cached fields; controller I/O is repeated only to recover a missing snapshot. */
internal class MediaSessionCache<C : Any>(
    private val access: Access<C>,
    private val onChanged: (NowPlaying?) -> Unit,
    private val artworkFallback: ArtworkFallback? = null,
) {
    // Preserve existing MediaSessionCache(access) { ... } call sites.
    constructor(access: Access<C>, onChanged: (NowPlaying?) -> Unit) : this(access, onChanged, null)

    internal interface Access<C : Any> {
        fun packageName(controller: C): String
        fun sessionKey(controller: C): Any = controller
        fun metadata(controller: C): MediaMetadata?
        fun playbackState(controller: C): PlaybackState?
        fun appLabel(pkg: String): String
        fun register(controller: C, callback: MediaController.Callback)
        fun unregister(controller: C, callback: MediaController.Callback)
    }

    private inner class Entry(controller: C) {
        var controller: C? = controller
        val pkg = access.packageName(controller)
        val registration = Any()
        var cachedSessionKey: Any? = null
        var item: BoardItem? = null
        val transition = MusicTransition()
        var advertised = false
        var state: Int? = null
        var actions = 0L
        var queueId = -1L
        var favorite: PlaybackState.CustomAction? = null
        var active = true
        var registered = false
        var snapshot: SessionSnapshot? = null
        var metadataSeen = false
        var lastTitle: String? = null
        var lastArtworkDiag: String? = null
        var fallbackUri: String? = null
        var fallbackBitmap: Bitmap? = null
        var fallbackCancel: ArtworkFallback.Cancel? = null

        fun sessionKey(): Any = cachedSessionKey
            ?: access.sessionKey(checkNotNull(controller)).also { cachedSessionKey = it }

        val callback = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) {
                update(this@Entry) { it.withPlaybackState(this@Entry, state) }
            }

            override fun onMetadataChanged(metadata: MediaMetadata?) {
                update(this@Entry) { withMetadata(this@Entry, it, metadata) }
            }

            override fun onSessionDestroyed() {
                if (!active) return
                entries.remove(this@Entry)
                dispose(this@Entry)
                if (entries.none { it.pkg == pkg }) labels.remove(pkg)
                publish()
            }
        }
    }

    private val entries = mutableListOf<Entry>()
    private val boardObservers = mutableSetOf<() -> Unit>()

    fun addBoardObserver(observer: () -> Unit) { boardObservers.add(observer) }
    fun removeBoardObserver(observer: () -> Unit) { boardObservers.remove(observer) }

    fun boardCandidates(): List<BoardCandidate> = entries.mapNotNull(::boardCandidate)

    fun selectedBoardCandidate(): BoardCandidate? = selected?.let(::boardCandidate)

    private fun boardCandidate(entry: Entry): BoardCandidate? {
        if (!entry.active || !entry.registered) return null
        val snapshot = entry.snapshot ?: return null
        val item = entry.item ?: return null
        return BoardCandidate(
            entry.sessionKey(), entry.registration, snapshot, item,
            entry.queueId, entry.state, entry.advertised, entry.actions,
            awaitingMetadata = entry.transition.awaitingMetadata,
        )
    }

    fun boardController(
        target: BoardCandidate,
        requireSelected: Boolean = false,
    ): Pair<C, PlaybackState.CustomAction?>? {
        val entry = entries.singleOrNull {
            (!requireSelected || it === selected) && it.active && it.registered &&
                it.registration === target.registration && it.snapshot === target.snapshot
        } ?: return null
        return (entry.controller ?: return null) to entry.favorite
    }

    private val labels = mutableMapOf<String, String>()
    // Preserve the previous watcher's package preference across stop/start.
    private var lastActivePkg: String? = null
    private var selected: Entry? = null
    val selectedController: C? get() = selected?.controller
    val controllers: List<C> get() = entries.mapNotNull { it.controller }

    fun activePackagesMissingArtwork(): Set<String> = entries.mapNotNull { entry ->
        val snapshot = entry.snapshot
        if (snapshot != null && snapshot.artwork == null) entry.pkg else null
    }.toSet()

    fun replaceControllers(controllers: List<C>) {
        val replacements = controllers.map(::Entry)
        // 前後の一覧で一意に対応する場合だけ、読み直す曲情報と再生状態の比較元を残す。
        if (entries.isNotEmpty() && replacements.isNotEmpty()) {
            val previous = entries.groupBy { it.pkg to it.sessionKey() }
            for ((key, matches) in replacements.groupBy { it.pkg to it.sessionKey() }) {
                val old = previous[key]?.singleOrNull() ?: continue
                val next = matches.singleOrNull() ?: continue
                if (old.registered) next.transition.copyFrom(old.transition)
            }
        }
        discardEntries()
        for (entry in replacements) {
            val controller = checkNotNull(entry.controller)
            entries += entry
            try {
                access.register(controller, entry.callback)
                entry.registered = true
            } catch (e: Exception) {
                Log.w("GT8D", "Failed to register MediaController callback for ${entry.pkg}", e)
            }
            try {
                entry.snapshot = readSnapshot(entry, controller)
            } catch (e: Exception) {
                Log.w("GT8D", "Failed to read media snapshot for ${entry.pkg}", e)
            }
        }
        publish()
    }

    fun clear() {
        discardEntries()
        boardObservers.toList().forEach { it() }
        onChanged(null)
    }

    /** A package broadcast refreshes that package; a locale change refreshes all labels. */
    fun invalidateLabels(pkg: String? = null) {
        if (pkg == null) labels.clear() else labels.remove(pkg)
        for (entry in entries) {
            if (pkg == null || entry.pkg == pkg) {
                entry.snapshot = entry.snapshot?.copy(appLabel = label(entry.pkg))
            }
        }
        publish()
    }

    private fun discardEntries() {
        val old = entries.toList()
        entries.clear()
        selected = null
        // Invalidate every callback before unregistering any of them.
        old.forEach { it.active = false }
        old.forEach(::dispose)
        labels.clear()
    }

    private fun dispose(entry: Entry) {
        entry.active = false
        clearFallback(entry)
        val controller = entry.controller
        // Queued callbacks may still own Entry: release its bitmap and controller references too.
        entry.snapshot = null
        entry.cachedSessionKey = null
        entry.item = null
        entry.transition.clear()
        entry.favorite = null
        entry.controller = null
        entry.lastTitle = null
        entry.lastArtworkDiag = null
        entry.metadataSeen = false
        if (entry.registered && controller != null) {
            try {
                access.unregister(controller, entry.callback)
            } catch (e: Exception) {
                Log.w("GT8D", "Failed to unregister MediaController callback", e)
            }
        }
        entry.registered = false
    }

    private inline fun update(entry: Entry, change: (SessionSnapshot) -> SessionSnapshot) {
        if (!entry.active) return
        try {
            val snapshot = entry.snapshot ?: try {
                readSnapshot(entry, checkNotNull(entry.controller))
            } catch (e: Exception) {
                Log.w("GT8D", "Failed to recover media snapshot for ${entry.pkg}", e)
                emptySnapshot(entry)
            }
            entry.snapshot = change(snapshot)
        } catch (e: Exception) {
            entry.snapshot = null
            Log.w("GT8D", "Failed to update media snapshot for ${entry.pkg}", e)
        }
        publish()
    }

    private fun readSnapshot(entry: Entry, controller: C) =
        withMetadata(entry, emptySnapshot(entry), access.metadata(controller))
            .withPlaybackState(entry, access.playbackState(controller))

    private fun publish() {
        val picked = pickSession(entries.mapNotNull { it.snapshot }, lastActivePkg)
        selected = if (picked == null) null else entries.firstOrNull { it.snapshot === picked }
        if (picked?.playing == true) lastActivePkg = picked.pkg
        if (boardObservers.isNotEmpty()) boardObservers.toList().forEach { it() }
        onChanged(picked?.toNowPlaying())
    }

    private fun label(pkg: String): String = labels.getOrPut(pkg) { access.appLabel(pkg) }

    private fun emptySnapshot(entry: Entry) = SessionSnapshot(
        pkg = entry.pkg,
        appLabel = label(entry.pkg),
        title = null,
        artist = null,
        artwork = null,
        durationMs = 0L,
        positionMs = 0L,
        positionUpdatedAt = 0L,
        speed = 1f,
        playing = false,
        hasFavoriteAction = false,
    )

    private fun withMetadata(entry: Entry, snapshot: SessionSnapshot, metadata: MediaMetadata?): SessionSnapshot {
        val title = metadata?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString()
        if (!entry.metadataSeen || entry.lastTitle != title) {
            entry.metadataSeen = true
            entry.lastTitle = title
            DiagLog.d("Lyrics", "metadata keys pkg=${entry.pkg} ${metadata?.keySet()?.sorted()?.joinToString(",").orEmpty()}")
        }
        val bmpDesc = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)?.let {
            "ALBUM_ART:${it.width}x${it.height}"
        } ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)?.let {
            "ART:${it.width}x${it.height}"
        } ?: "null"
        val dispDesc = metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)?.let {
            "${it.width}x${it.height}"
        } ?: "null"
        val uriDesc = listOf(
            "ALBUM_ART_URI" to MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
            "ART_URI" to MediaMetadata.METADATA_KEY_ART_URI,
            "DISPLAY_ICON_URI" to MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
        ).firstNotNullOfOrNull { (which, key) ->
            metadata?.getString(key)?.takeIf { it.isNotEmpty() }?.let { raw ->
                "$which:${Uri.parse(raw).scheme?.lowercase() ?: "noscheme"}"
            }
        } ?: "none"
        val keys = metadata?.keySet()?.sorted()?.joinToString(",").orEmpty()
        val diag = "meta pkg=${entry.pkg} hasTitle=${!title.isNullOrBlank()} bmp=$bmpDesc dispIcon=$dispDesc uri=$uriDesc keys=$keys"
        if (entry.lastArtworkDiag != diag) {
            entry.lastArtworkDiag = diag
            DiagLog.d("Artwork", diag)
        }
        val ids = LyricsMetadataProbe.read(metadata, entry.pkg)
        val updated = snapshot.copy(
            title = title,
            artist = metadata?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString(),
            artwork = artwork(entry, metadata),
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            album = metadata?.getText(MediaMetadata.METADATA_KEY_ALBUM)?.toString(),
            lyricsIdentity = lyricsIdentity(entry.pkg, ids),
        )
        val item = BoardItem(
            ids.standard.value, ids.apple.value, ids.appleItemType, title,
            updated.artist, updated.album, updated.durationMs,
        )
        entry.item = item
        val wasAdvertised = entry.advertised
        entry.advertised = metadata?.getLong("android.media.metadata.ADVERTISEMENT") == 1L
        if (wasAdvertised && !entry.advertised) {
            // 広告中の一時的なキューを除き、復帰時に残った変更だけを先に照合する。
            entry.transition.onPlayback(entry.queueId, entry.state)
        }
        when {
            entry.advertised || title.isNullOrBlank() -> entry.transition.discardEarlyMetadata()
            item.kind(entry.pkg) == BoardKind.Music -> entry.transition.onMetadata(item)
            else -> entry.transition.clear()
        }
        return updated
    }

    private fun clearFallback(entry: Entry) {
        val cancel = entry.fallbackCancel
        entry.fallbackUri = null
        entry.fallbackBitmap = null
        entry.fallbackCancel = null
        cancel?.cancel()
    }

    private fun artwork(entry: Entry, metadata: MediaMetadata?): Bitmap? {
        val inline = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        if (inline != null) {
            clearFallback(entry)
            return inline
        }
        val uri = listOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
            MediaMetadata.METADATA_KEY_ART_URI,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
        ).firstNotNullOfOrNull { key -> metadata?.getString(key)?.takeIf { it.isNotEmpty() } }
            ?.takeIf { Uri.parse(it).scheme?.lowercase() in setOf("https", "http") }
        if (uri == null) {
            clearFallback(entry)
            return null
        }
        if (uri != entry.fallbackUri) {
            clearFallback(entry)
            entry.fallbackUri = uri
            entry.fallbackCancel = artworkFallback?.request(uri) { bitmap ->
                if (entry.active && entry.fallbackUri == uri && entry.snapshot?.artwork == null) {
                    entry.fallbackBitmap = bitmap
                    entry.snapshot = entry.snapshot?.copy(artwork = bitmap)
                    publish()
                }
            }
        }
        return entry.fallbackBitmap
    }

    private fun SessionSnapshot.withPlaybackState(entry: Entry, state: PlaybackState?): SessionSnapshot {
        entry.state = state?.state
        entry.actions = state?.actions ?: 0L
        entry.queueId = state?.activeQueueItemId ?: -1L
        if (!entry.advertised) entry.transition.onPlayback(entry.queueId, entry.state)
        entry.favorite = state?.customActions?.firstOrNull { it.action in FAVORITE_ACTION_IDS }
        return copy(
            positionMs = state?.position ?: 0L,
            positionUpdatedAt = state?.lastPositionUpdateTime ?: 0L,
            speed = state?.playbackSpeed ?: 1f,
            playing = state?.state == PlaybackState.STATE_PLAYING,
            paused = state?.state == PlaybackState.STATE_PAUSED,
            hasFavoriteAction = entry.favorite != null,
        )
    }

    companion object {
        val FAVORITE_ACTION_IDS: Set<String> = setOf("com.apple.android.music.playback.action.FAVORITE")
    }
}

/** セッションごとに通知順を照合する。位置通知で先着の曲情報は確定するが、曲情報待ちは解除しない。 */
private class MusicTransition {
    private enum class Phase { Matched, MetadataFirst, QueueFirst, SkipFirst }

    private var phase = Phase.Matched
    private var lastItem: BoardItem? = null
    private var knownQueueId = -1L
    val awaitingMetadata get() = phase == Phase.QueueFirst || phase == Phase.SkipFirst

    fun copyFrom(previous: MusicTransition) {
        phase = previous.phase
        lastItem = previous.lastItem
        knownQueueId = previous.knownQueueId
    }

    fun clear() {
        phase = Phase.Matched
        lastItem = null
        knownQueueId = -1L
    }

    fun discardEarlyMetadata() {
        if (phase == Phase.MetadataFirst) phase = Phase.Matched
    }

    fun onMetadata(item: BoardItem) {
        val previous = lastItem
        if (previous == null) {
            lastItem = item
            return
        }
        if (!item.differsFrom(previous)) {
            // ID が欠けた通知を次のキューに対応付けず、比較には最後の既知値を残す。
            if ((!previous.mediaId.isNullOrBlank() && item.mediaId.isNullOrBlank()) ||
                (!previous.appleId.isNullOrBlank() && item.appleId.isNullOrBlank())
            ) {
                discardEarlyMetadata()
            } else {
                lastItem = item
            }
            return
        }
        lastItem = item
        // スキップだけ先に届いた場合、キュー変更は曲情報よりも後に来ることがある。
        phase = if (phase == Phase.QueueFirst || knownQueueId == -1L) Phase.Matched else Phase.MetadataFirst
    }

    fun onPlayback(queueId: Long, state: Int?) {
        if (state == null || state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_ERROR) {
            discardEarlyMetadata()
            return
        }
        val changed = queueId != -1L && knownQueueId != -1L && queueId != knownQueueId
        if (queueId != -1L) knownQueueId = queueId
        if (lastItem == null) return
        when {
            // 曲情報の後にもう一度スキップされたら、その先の曲情報が必要。
            changed && phase == Phase.MetadataFirst && !state.isSkipping() -> phase = Phase.Matched
            changed -> phase = Phase.QueueFirst
            state.isSkipping() && phase != Phase.QueueFirst -> phase = Phase.SkipFirst
            // 通常再生に戻った時点で、先着分を後のキュー変更には持ち越さない。
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_PAUSED -> discardEarlyMetadata()
        }
    }

    // 同じタイトルで ID の変化も観測できない曲は、アルバムや長さの補正と区別できない。
    private fun BoardItem.differsFrom(old: BoardItem): Boolean {
        fun changed(a: String?, b: String?) = !a.isNullOrBlank() && !b.isNullOrBlank() && a != b
        return title != old.title || changed(mediaId, old.mediaId) || changed(appleId, old.appleId)
    }
}
