package com.gt8d.launcher.media

import android.media.session.PlaybackState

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
)

internal data class BoardCandidate(
    val session: Any,
    val registration: Any,
    val snapshot: SessionSnapshot,
    val item: BoardItem,
    val queueId: Long,
    val state: Int?,
    val advertised: Boolean,
    val actions: Long,
) {
    val pkg get() = snapshot.pkg

    fun sameSession(other: BoardCandidate) = session == other.session && pkg == other.pkg

    fun sameItem(other: BoardCandidate) =
        sameSession(other) && item == other.item && queueId == other.queueId

    fun kind(): BoardKind = when (pkg) {
        APPLE_MUSIC_PACKAGE -> if (item.appleType == 2L) BoardKind.Video else BoardKind.Music
        "com.spotify.music", "com.google.android.apps.youtube.music",
        "app.morphe.android.apps.youtube.music" -> BoardKind.Music
        "com.google.android.youtube", "app.morphe.android.youtube",
        "com.netflix.mediaclient", "jp.unext.mediaplayer" -> BoardKind.Video
        else -> BoardKind.Video // 判別不能なら小型表示
    }

    fun supported(): Set<BoardAction> = buildSet {
        fun has(bit: Long) = actions and bit != 0L
        if (has(PlaybackState.ACTION_SKIP_TO_PREVIOUS)) add(BoardAction.Previous)
        if (has(PlaybackState.ACTION_SKIP_TO_NEXT)) add(BoardAction.Next)
        if (has(PlaybackState.ACTION_STOP)) add(BoardAction.Stop)
        val toggle = has(PlaybackState.ACTION_PLAY_PAUSE)
        if (toggle) add(BoardAction.PlayPause)
        if (snapshot.playing && (toggle || has(PlaybackState.ACTION_PAUSE))) add(BoardAction.Pause)
        if (snapshot.paused && (toggle || has(PlaybackState.ACTION_PLAY))) add(BoardAction.Play)
        if (item.durationMs > 0 && has(PlaybackState.ACTION_SEEK_TO)) add(BoardAction.Seek)
        if (snapshot.hasFavoriteAction) add(BoardAction.Favorite)
    }
}

internal enum class BoardHold { BufferingOrAd, Missing }

internal data class BoardSelection(
    val target: BoardCandidate,
    val keepPaused: Boolean,
    val hold: BoardHold? = null,
)

/** 再生中の競合を先に解決し、停止済みの別セッションには繰り下げない。 */
internal fun selectBoardPlayback(
    candidates: List<BoardCandidate>,
    partnerPkg: String?,
    previous: BoardSelection?,
    partnerChanged: Boolean,
    allowRestore: Boolean,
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
        allowRestore && partnerPkg != null ->
            candidates.singleOrNull { it.pkg == partnerPkg && it.snapshot.paused }
        else -> null
    } ?: return null

    val continuing = previous != null && previous.target.sameSession(current)
    val keepPaused = (!continuing || (previous.keepPaused && !partnerChanged)) &&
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
        (current.state == PlaybackState.STATE_SKIPPING_TO_NEXT ||
            current.state == PlaybackState.STATE_SKIPPING_TO_PREVIOUS ||
            current.state == PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM) &&
            previous?.target?.kind() == BoardKind.Music && current.kind() == BoardKind.Music -> BoardHold.Missing
        current.snapshot.playing || current.snapshot.paused -> null
        else -> return null
    }
    if (hold != null) {
        if (previous == null || !previous.target.sameSession(current) || partnerChanged) return null
        return previous.copy(keepPaused = keepPaused, hold = hold)
    }
    if (current.snapshot.paused && previous != null && !previous.target.sameItem(current)) return null
    return BoardSelection(current, keepPaused)
}
