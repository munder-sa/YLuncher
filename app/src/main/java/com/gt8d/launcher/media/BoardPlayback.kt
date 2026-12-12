package com.gt8d.launcher.media

import android.media.session.MediaController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 参照同一性で照合する購読中だけのキー。実際のトークンや曲 ID は公開しない。 */
internal class BoardPlaybackKey internal constructor(val session: Any, val item: Any)

internal data class BoardPlaybackState(
    val kind: BoardKind = BoardKind.None,
    val nowPlaying: NowPlaying? = null,
    val key: BoardPlaybackKey? = null,
    val actions: Set<BoardAction> = emptySet(),
    // 保留中も表示を維持するための識別子。操作には使わない。
    val displayItemKey: Any? = null,
)

/** キャッシュと同じく Main 上で使う。通知を同期処理して短時間の消失や曲の往復も見落とさない。 */
internal class BoardPlayback(
    private val scope: CoroutineScope,
    partnerPkg: String?,
    private val cache: MediaSessionCache<MediaController>,
    private val home: Boolean = false,
) {
    private val output = MutableStateFlow(BoardPlaybackState())
    val state = output.asStateFlow()
    private var partner = partnerPkg
    private var selection: BoardSelection? = null
    private var allowRestore = true
    private var expiry: Job? = null
    private val observer: () -> Unit = { refresh(partnerChanged = false) }

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (!isActive) return@launch
            cache.addBoardObserver(observer)
            try {
                observer()
                awaitCancellation()
            } finally {
                cache.removeBoardObserver(observer)
                expiry?.cancel()
                selection = null
                output.value = BoardPlaybackState()
            }
        }
    }

    fun updatePartner(partnerPkg: String?) {
        if (home || partnerPkg == partner || !scope.isActive) return
        // 初回の相手情報は遅れて届き得る。確定後の交換・失効で初回復元は終了。
        if (partner != null) allowRestore = false
        val confirmedCurrent = partner == null && partnerPkg == selection?.target?.pkg
        partner = partnerPkg
        refresh(partnerChanged = !confirmedCurrent)
    }

    private fun refresh(partnerChanged: Boolean) {
        if (!scope.isActive) return
        val old = selection
        val next = if (home) {
            cache.selectedBoardCandidate()?.let { current ->
                // 初回の選択のみ復元し、失効後は再生が始まるまで待つ。
                val keepPaused = allowRestore || old != null
                allowRestore = false
                resolveBoardPlayback(current, old, keepPaused, partnerChanged = false)
            }
        } else {
            val candidates = cache.boardCandidates()
            val selected = selectBoardPlayback(candidates, partner, old, partnerChanged, allowRestore)
            if (selected != null || candidates.any { it.snapshot.playing }) allowRestore = false
            selected
        }
        selection = next
        if (next?.hold != BoardHold.Missing) {
            expiry?.cancel()
            expiry = null
        } else if (expiry == null) {
            // 同じ欠落中の位置通知では期限を延ばさない。
            expiry = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                delay(500)
                if (expiry === coroutineContext[Job]) {
                    expiry = null
                    selection = null
                    output.value = BoardPlaybackState()
                }
            }
        }

        output.value = when {
            next == null -> BoardPlaybackState()
            next.hold != null -> output.value.copy(key = null, actions = emptySet())
            else -> {
                val target = next.target
                val previous = old?.target
                val shown = output.value
                val key = shown.key
                val sameSession = previous?.sameSession(target) == true
                val sameItem = previous?.sameItem(target) == true
                val actions = target.supported()
                val nextKey = if (key != null && sameItem &&
                    previous.registration === target.registration &&
                    previous.state == target.state && shown.actions == actions
                ) key else BoardPlaybackKey(
                    session = key?.session?.takeIf { sameSession } ?: Any(),
                    item = key?.item?.takeIf { sameItem } ?: Any(),
                )
                BoardPlaybackState(
                    target.kind(), target.snapshot.toNowPlaying(), nextKey, actions,
                    displayItemKey = shown.displayItemKey?.takeIf { sameItem } ?: Any(),
                )
            }
        }
    }

    /** タップ時の表示キー、シークならドラッグ開始時のキーを渡す。 */
    fun send(key: BoardPlaybackKey, action: BoardAction, positionMs: Long? = null): Boolean {
        val shown = output.value
        if (!scope.isActive || shown.key !== key || action !in shown.actions) return false
        val target = selection?.target ?: return false
        val (controller, favorite) = cache.boardController(target, requireSelected = home) ?: return false
        return try {
            val controls = controller.transportControls
            when (action) {
                BoardAction.Previous -> controls.skipToPrevious()
                BoardAction.Next -> controls.skipToNext()
                BoardAction.Play -> controls.play()
                BoardAction.Pause -> controls.pause()
                BoardAction.Stop -> controls.stop()
                BoardAction.PlayPause -> if (target.snapshot.playing) controls.pause() else controls.play()
                BoardAction.Seek -> {
                    if (positionMs == null || positionMs !in 0L..target.item.durationMs) return false
                    controls.seekTo(positionMs)
                }
                BoardAction.Favorite -> {
                    if (favorite == null) return false
                    controls.sendCustomAction(favorite, favorite.extras)
                }
            }
            true
        } catch (_: RuntimeException) {
            false
        }
    }
}
