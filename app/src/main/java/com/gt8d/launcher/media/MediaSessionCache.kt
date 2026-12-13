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
        withMetadata(entry, emptySnapshot(entry), access.metadata(controller), fromSnapshot = true)
            .withPlaybackState(entry, access.playbackState(controller), fromSnapshot = true)

    private fun publish() {
        val picked = pickSession(entries.mapNotNull { it.snapshot }, lastActivePkg)
        selected = if (picked == null) null else entries.firstOrNull { it.snapshot === picked }
        if (picked?.playing == true) lastActivePkg = picked.pkg
        val now = selected?.let { entry ->
            entry.snapshot?.toNowPlaying(
                lyricsEligible = !entry.advertised && entry.item?.knownKind(entry.pkg) != BoardKind.Video,
            )
        }
        if (boardObservers.isNotEmpty()) boardObservers.toList().forEach { it() }
        onChanged(now)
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

    private fun withMetadata(
        entry: Entry,
        snapshot: SessionSnapshot,
        metadata: MediaMetadata?,
        fromSnapshot: Boolean = false,
    ): SessionSnapshot {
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
            entry.transition.onPlayback(entry.queueId, entry.state, snapshot, item, fromSnapshot = true)
        }
        when {
            entry.advertised || title.isNullOrBlank() -> entry.transition.discardEvidence()
            item.kind(entry.pkg) == BoardKind.Music -> entry.transition.onMetadata(item, fromSnapshot)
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

    private fun SessionSnapshot.withPlaybackState(
        entry: Entry,
        state: PlaybackState?,
        fromSnapshot: Boolean = false,
    ): SessionSnapshot {
        entry.state = state?.state
        entry.actions = state?.actions ?: 0L
        entry.queueId = state?.activeQueueItemId ?: -1L
        entry.favorite = state?.customActions?.firstOrNull { it.action in FAVORITE_ACTION_IDS }
        val updated = copy(
            positionMs = state?.position ?: 0L,
            positionUpdatedAt = state?.lastPositionUpdateTime ?: 0L,
            speed = state?.playbackSpeed ?: 1f,
            playing = state?.state == PlaybackState.STATE_PLAYING,
            paused = state?.state == PlaybackState.STATE_PAUSED,
            hasFavoriteAction = entry.favorite != null,
        )
        if (!entry.advertised) {
            entry.transition.onPlayback(entry.queueId, entry.state, updated, entry.item, fromSnapshot)
        }
        return updated
    }

    companion object {
        val FAVORITE_ACTION_IDS: Set<String> = setOf("com.apple.android.music.playback.action.FAVORITE")
    }
}

/** キューの実際の変更と、区別できた曲の変更をセッションごとに一対一で照合する。 */
private class MusicTransition {
    private data class Playback(
        val queueId: Long,
        val state: Int?,
        val position: Long,
        val updatedAt: Long,
        val speed: Float,
    ) {
        fun isMidSongOn(queue: Long) = queue != -1L && queue == queueId && position > 0L &&
            (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_PAUSED)
    }

    private enum class Skip { Other, Previous, PreviousWithMetadata, PreviousAtStart }

    private var lastItem: BoardItem? = null
    private var lastPlayback: Playback? = null
    private var knownQueueId = -1L
    // キューが先行した分だけ数える。キュー未着のスキップと先着の曲情報は各一回分で、三者は排他。
    private var pendingQueues = 0L
    private var skip: Skip? = null
    private var earlyMetadata = false
    val awaitingMetadata get() = pendingQueues > 0 || skip != null

    fun copyFrom(previous: MusicTransition) {
        lastItem = previous.lastItem
        lastPlayback = previous.lastPlayback
        knownQueueId = previous.knownQueueId
        pendingQueues = previous.pendingQueues
        skip = previous.skip
        earlyMetadata = previous.earlyMetadata
    }

    fun clear() {
        lastItem = null
        lastPlayback = null
        knownQueueId = -1L
        pendingQueues = 0L
        skip = null
        earlyMetadata = false
    }

    fun discardEvidence() {
        // 広告やタイトル欠落をまたいで、ID のない曲の歌手を比較に使わない。
        val item = lastItem
        if (item != null && !item.hasId() && !item.artist.isNullOrBlank()) {
            lastItem = item.copy(artist = null)
        }
        discardPendingEvidence()
    }

    private fun discardPendingEvidence() {
        earlyMetadata = false
        if (skip != null) skip = Skip.Other
    }

    fun onMetadata(item: BoardItem, fromSnapshot: Boolean) {
        val previous = lastItem
        val changed = previous != null && item.differsFrom(previous)
        // ID が欠けただけなら照合せず、比較には最後の既知値を残す。
        if (!changed && previous != null && item.missingIdFrom(previous)) {
            discardPendingEvidence()
            return
        }
        // 表示用の曲情報は通知どおり。ID のない同名曲で歌手が欠けたときだけ比較元を残す。
        if (!changed && previous != null && !previous.hasId() && !item.hasId() &&
            !previous.artist.isNullOrBlank() && item.artist.isNullOrBlank()
        ) return
        lastItem = item
        if (!changed) {
            // Previous は既知 ID からのみ開始する。ID の欠落・相違を除いた実通知だけが再通知。
            if (!fromSnapshot) {
                skip = when (skip) {
                    Skip.Previous -> Skip.PreviousWithMetadata
                    Skip.PreviousAtStart -> null
                    else -> skip
                }
            }
            return
        }
        if (pendingQueues > 0) {
            pendingQueues--
        } else {
            // スキップだけ先に届いた場合、対応するキュー変更は曲情報よりも後に来ることがある。
            skip = null
            earlyMetadata = knownQueueId != -1L
        }
    }

    fun onPlayback(
        queueId: Long,
        state: Int?,
        snapshot: SessionSnapshot,
        item: BoardItem?,
        fromSnapshot: Boolean,
    ) {
        val previous = lastPlayback
        val current = Playback(queueId, state, snapshot.positionMs, snapshot.positionUpdatedAt, snapshot.speed)
        lastPlayback = current
        if (state == null || state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_ERROR) {
            discardPendingEvidence()
            return
        }
        // 読み直しは曲情報が先。同じ既知の再生状態なら、今初めて得た先着分も確定させない。
        if (fromSnapshot && queueId != -1L && current == previous) return
        val changed = queueId != -1L && knownQueueId != -1L && queueId != knownQueueId
        if (queueId != -1L) knownQueueId = queueId
        if (lastItem == null) return
        if (queueId == -1L && skip != null) skip = Skip.Other
        // 同じ種類のスキップが続く間も、既知キューの変更自体は毎回数える。
        val newSkip = state.isSkipping() && (previous == null || previous.state != state ||
            previous.queueId == -1L || queueId == -1L)
        when {
            changed -> {
                // スキップ待ちは実際の変更に置き換える。スキップ中に先着した曲も一度だけ使う。
                if (!earlyMetadata || newSkip) pendingQueues++
                skip = null
                earlyMetadata = false
            }
            newSkip && pendingQueues == 0L -> {
                skip = if (!fromSnapshot && !earlyMetadata && skip == null &&
                    state == PlaybackState.STATE_SKIPPING_TO_PREVIOUS &&
                    previous?.isMidSongOn(queueId) == true &&
                    item != null && item == lastItem && item.hasId()
                ) Skip.Previous else Skip.Other
                earlyMetadata = false
            }
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_PAUSED -> {
                earlyMetadata = false
                if (!fromSnapshot && current.position == 0L) {
                    skip = when (skip) {
                        Skip.Previous -> Skip.PreviousAtStart
                        Skip.PreviousWithMetadata -> null
                        else -> skip
                    }
                }
            }
        }
    }

    private fun BoardItem.hasId() = !mediaId.isNullOrBlank() || !appleId.isNullOrBlank()

    private fun BoardItem.missingIdFrom(old: BoardItem) =
        (!old.mediaId.isNullOrBlank() && mediaId.isNullOrBlank()) ||
            (!old.appleId.isNullOrBlank() && appleId.isNullOrBlank())

    private fun BoardItem.differsFrom(old: BoardItem): Boolean {
        fun changed(a: String?, b: String?) = !a.isNullOrBlank() && !b.isNullOrBlank() && a != b
        return title != old.title || changed(mediaId, old.mediaId) || changed(appleId, old.appleId) ||
            (!hasId() && !old.hasId() && changed(artist, old.artist))
    }
}
