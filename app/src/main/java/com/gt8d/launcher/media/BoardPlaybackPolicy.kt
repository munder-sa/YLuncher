package com.gt8d.launcher.media

import android.media.session.PlaybackState
import com.gt8d.launcher.config.Defaults

internal enum class BoardKind { None, Music, Video }
internal enum class BoardAction { Previous, Next, Play, Pause, Stop, PlayPause, Seek, Favorite }

// セッション内でも同名曲や曲と PV を区別する。アートや位置の遅着は項目変更にしない。
internal data class BoardItem(
    val mediaId: String?,
    val appleId: String?,
    val appleType: Long?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
) {
    fun completes(previous: BoardItem): Boolean =
        mediaId == previous.mediaId && appleId == previous.appleId && appleType == previous.appleType &&
            title == previous.title &&
            (previous.artist.isNullOrBlank() || artist == previous.artist) &&
            (previous.album.isNullOrBlank() || album == previous.album) &&
            (previous.durationMs <= 0L || durationMs == previous.durationMs)

    // 未判定は分割の表示だけ小型にし、通常の歌詞検索では動画扱いしない。
    fun kind(pkg: String): BoardKind = knownKind(pkg) ?: BoardKind.Video

    fun knownKind(pkg: String): BoardKind? = when (pkg) {
        APPLE_MUSIC_PACKAGE -> if (appleType == 2L) BoardKind.Video else BoardKind.Music
        "com.spotify.music", "com.google.android.apps.youtube.music",
        "app.morphe.android.apps.youtube.music" -> BoardKind.Music
        Defaults.PKG_YOUTUBE, "app.morphe.android.youtube", "com.netflix.mediaclient",
        Defaults.PKG_UNEXT, Defaults.PKG_TVER, Defaults.PKG_PRIME_VIDEO, Defaults.PKG_ABEMA,
        Defaults.PKG_VIDEO, "com.apple.atve.androidtv.appletv", Defaults.PKG_NEWPIPE -> BoardKind.Video
        else -> null
    }
}

internal fun Int?.isSkipping() = this == PlaybackState.STATE_SKIPPING_TO_NEXT ||
    this == PlaybackState.STATE_SKIPPING_TO_PREVIOUS || this == PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM

internal data class BoardCandidate(
    val session: Any,
    val registration: Any,
    val snapshot: SessionSnapshot,
    val item: BoardItem,
    val queueId: Long,
    val state: Int?,
    val advertised: Boolean,
    val actions: Long,
    val awaitingMetadata: Boolean = false,
) {
    val pkg get() = snapshot.pkg

    fun sameSession(other: BoardCandidate) = session == other.session && pkg == other.pkg

    fun sameItem(other: BoardCandidate) =
        sameSession(other) && item == other.item && queueId == other.queueId

    fun continuesDisplay(previous: BoardCandidate) = sameItem(previous) ||
        (snapshot.paused && previous.snapshot.paused && sameSession(previous) &&
            queueId == previous.queueId && item.completes(previous.item))

    fun kind(): BoardKind = item.kind(pkg)

    fun supported(): Set<BoardAction> = buildSet {
        fun has(bit: Long) = actions and bit != 0L
        if (has(PlaybackState.ACTION_SKIP_TO_PREVIOUS)) add(BoardAction.Previous)
        if (has(PlaybackState.ACTION_SKIP_TO_NEXT)) add(BoardAction.Next)
        if (has(PlaybackState.ACTION_STOP)) add(BoardAction.Stop)
        val toggle = has(PlaybackState.ACTION_PLAY_PAUSE)
        if (toggle) add(BoardAction.PlayPause)
        if (snapshot.playing && (toggle || has(PlaybackState.ACTION_PAUSE))) add(BoardAction.Pause)
        if (snapshot.paused && (toggle || has(PlaybackState.ACTION_PLAY))) add(BoardAction.Play)
        if (!awaitingMetadata) {
            if (item.durationMs > 0 && has(PlaybackState.ACTION_SEEK_TO)) add(BoardAction.Seek)
            if (snapshot.hasFavoriteAction) add(BoardAction.Favorite)
        }
    }
}

internal enum class BoardHold { BufferingOrAd, Missing }

internal data class BoardSelection(
    val target: BoardCandidate,
    val keepPaused: Boolean,
    val hold: BoardHold? = null,
)

/** 分割パネルごとに Main で更新。登録の印はキャッシュの Entry やトークンを参照しない。 */
internal class BoardPlaybackMemory {
    var generation = 0L
        private set
    var allowInitialRestore = true
        private set
    private var registration: Any? = null
    private var pkg: String? = null
    private var partner: String? = null
    private var item: BoardItem? = null
    private var queueId = -1L
    private var wasPaused = false
    private var keepPaused = false

    fun attach(): Long = ++generation

    fun expireInitialRestoreIfNeeded(partnerPkg: String?, candidates: List<BoardCandidate>) {
        if (!allowInitialRestore) return
        // 初回の相手の遅着は許す。確定後の変更や選べない再生も初回復元を終了させる。
        if ((partner != null && partner != partnerPkg) || candidates.any { it.snapshot.playing }) {
            allowInitialRestore = false
        }
    }

    fun record(selection: BoardSelection?, partnerPkg: String?) {
        if (selection != null) allowInitialRestore = false
        val target = selection?.target
        registration = target?.registration
        pkg = target?.pkg
        partner = partnerPkg
        keepPaused = selection?.keepPaused == true
        // 保留中の表示やキューに対応する曲情報が未着の表示からは復元しない。
        val confirmed = selection?.takeIf { it.keepPaused && it.hold == null && !it.target.awaitingMetadata }
        item = confirmed?.target?.item
        queueId = confirmed?.target?.queueId ?: -1L
        wasPaused = confirmed?.target?.snapshot?.paused == true
    }

    private fun sameRegistration(current: BoardCandidate) =
        registration === current.registration && pkg == current.pkg

    fun matchesPause(current: BoardCandidate, partnerPkg: String?): Boolean {
        val previous = item ?: return false
        if (!current.snapshot.paused || current.awaitingMetadata) return false
        if (!sameRegistration(current) || queueId != current.queueId) return false
        return current.item == previous ||
            (wasPaused && partner == partnerPkg && current.item.completes(previous))
    }

    // 再生が続いていても、相手変更で失った一時停止の維持権は戻さない。
    fun allowsPause(current: BoardCandidate, partnerPkg: String?) =
        !sameRegistration(current) || (keepPaused &&
            (partner == partnerPkg || (partner == null && partnerPkg == pkg)))
}

/** 再生中の競合を先に解決し、停止済みの別セッションには繰り下げない。 */
internal fun selectBoardPlayback(
    candidates: List<BoardCandidate>,
    partnerPkg: String?,
    previous: BoardSelection?,
    partnerChanged: Boolean,
    allowRestore: Boolean,
    resume: BoardPlaybackMemory? = null,
): BoardSelection? {
    val last = previous?.target
    val playing = candidates.filter { it.snapshot.playing }
    val current = when {
        playing.isNotEmpty() -> {
            // 広告・欠落より通常再生を優先。広告だけでも裏の一時停止に戻さない。
            val ready = playing.filterNot { it.advertised || it.item.title.isNullOrBlank() }
                .ifEmpty { playing }
            val matches = ready.filter { it.pkg == partnerPkg }.ifEmpty { ready }
            matches.singleOrNull() ?: matches.singleOrNull { last?.sameSession(it) == true }
        }
        last != null -> candidates.singleOrNull { last.sameSession(it) }
        resume != null -> candidates.singleOrNull { resume.matchesPause(it, partnerPkg) }
        allowRestore && partnerPkg != null ->
            candidates.singleOrNull { it.pkg == partnerPkg && it.snapshot.paused }
                ?.takeUnless { it.awaitingMetadata }
        else -> null
    } ?: return null

    val continuing = previous != null && previous.target.sameSession(current)
    val keepPaused = (!continuing || (previous.keepPaused && !partnerChanged)) &&
        resume?.allowsPause(current, partnerPkg) != false &&
        (partnerPkg != "jp.hamitv.hamiand1" || partnerPkg == current.pkg)
    return resolveBoardPlayback(current, previous, keepPaused, partnerChanged)
}

/** 選択経路によらず、同じセッションだけを保留し、一時停止中の別項目には移らない。 */
internal fun resolveBoardPlayback(
    current: BoardCandidate,
    previous: BoardSelection?,
    keepPaused: Boolean,
    partnerChanged: Boolean,
): BoardSelection? {
    if (current.snapshot.paused && !keepPaused) return null
    val hold = when {
        current.state == PlaybackState.STATE_STOPPED || current.state == PlaybackState.STATE_ERROR -> return null
        current.state == null || current.item.title.isNullOrBlank() -> BoardHold.Missing
        current.advertised || current.state == PlaybackState.STATE_BUFFERING ||
            current.state == PlaybackState.STATE_CONNECTING -> BoardHold.BufferingOrAd
        current.state.isSkipping() &&
            previous?.target?.kind() == BoardKind.Music && current.kind() == BoardKind.Music -> BoardHold.Missing
        current.snapshot.playing || current.snapshot.paused -> null
        else -> return null
    }
    if (hold != null) {
        if (previous == null || !previous.target.sameSession(current) || partnerChanged) return null
        return previous.copy(keepPaused = keepPaused, hold = hold)
    }
    if (current.snapshot.paused && previous != null && !current.continuesDisplay(previous.target)) return null
    return BoardSelection(current, keepPaused)
}
