package com.gt8d.launcher.media

import android.media.session.MediaController
import android.os.SystemClock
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
    val awaitingMetadata: Boolean = false,
) {
    // キュー番号が先に届いた場合、操作キーがあっても表示中の曲情報は未確定。
    val confirmedMusic: Boolean
        get() = kind == BoardKind.Music && nowPlaying != null && key != null && !awaitingMetadata
}

/** キャッシュと同じく Main 上で使う。通知を同期処理して短時間の消失や曲の往復も見落とさない。 */
internal class BoardPlayback(
    private val scope: CoroutineScope,
    partnerPkg: String?,
    private val cache: MediaSessionCache<MediaController>,
    private val splitMemory: BoardPlaybackMemory?,
) {
    private val output = MutableStateFlow(BoardPlaybackState())
    val state = output.asStateFlow()
    private var partner = partnerPkg
    private var selection: BoardSelection? = null
    private var allowHomeRestore = true
    private val generation = if (scope.isActive) splitMemory?.attach() else null
    private val active get() = scope.isActive && generation == splitMemory?.generation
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
        if (splitMemory == null || partnerPkg == partner || !active) return
        // 再生中の相手が初めて確定した場合だけは交換扱いにしない。
        val confirmedCurrent = partner == null && partnerPkg == selection?.target?.pkg
        partner = partnerPkg
        refresh(partnerChanged = !confirmedCurrent)
    }

    private fun refresh(partnerChanged: Boolean) {
        if (!active) return
        val old = selection
        val next = if (splitMemory == null) {
            cache.selectedBoardCandidate()?.let { current ->
                // 初回の選択のみ復元し、失効後は再生が始まるまで待つ。
                val keepPaused = allowHomeRestore || old != null
                allowHomeRestore = false
                resolveBoardPlayback(current, old, keepPaused, partnerChanged = false)
            }
        } else {
            val candidates = cache.boardCandidates()
            splitMemory.expireInitialRestoreIfNeeded(partner, candidates)
            selectBoardPlayback(
                candidates, partner, old, partnerChanged,
                allowRestore = splitMemory.allowInitialRestore,
                resume = splitMemory.takeIf { old == null && !it.allowInitialRestore },
            ).also {
                // 通知時に記録し、遅れて終了する旧購読の finally からは書き戻さない。
                splitMemory.record(it, partner)
            }
        }
        selection = next
        if (next?.hold != BoardHold.Missing) {
            expiry?.cancel()
            expiry = null
        } else if (expiry == null) {
            // 同じ欠落中の位置通知では期限を延ばさない。
            expiry = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                delay(500)
                if (active && expiry === coroutineContext[Job]) {
                    expiry = null
                    selection = null
                    splitMemory?.record(null, partner)
                    output.value = BoardPlaybackState()
                }
            }
        }

        output.value = when {
            next == null -> BoardPlaybackState()
            next.hold != null -> {
                val shown = output.value
                // 欠落・スキップの猶予中は従来どおり。バッファ・広告は直前の表示だけを一度止める。
                val frozen = if (next.hold == BoardHold.BufferingOrAd && old?.hold != next.hold) {
                    shown.nowPlaying?.let {
                        val now = SystemClock.elapsedRealtime()
                        it.copy(positionMs = it.positionAt(now), positionUpdatedAt = now, speed = 0f, playing = false)
                    }
                } else shown.nowPlaying
                shown.copy(nowPlaying = frozen, key = null, actions = emptySet())
            }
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
                    displayItemKey = shown.displayItemKey?.takeIf {
                        previous != null && target.continuesDisplay(previous)
                    } ?: Any(),
                    awaitingMetadata = target.awaitingMetadata,
                )
            }
        }
    }

    /** タップ時の表示キー、シークならドラッグ開始時のキーを渡す。 */
    fun send(key: BoardPlaybackKey, action: BoardAction, positionMs: Long? = null): Boolean {
        val shown = output.value
        if (!active || shown.key !== key || action !in shown.actions) return false
        val target = selection?.target ?: return false
        val (controller, favorite) = cache.boardController(target, requireSelected = splitMemory == null) ?: return false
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
