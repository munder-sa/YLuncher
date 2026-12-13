package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.media.BoardAction
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackKey
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.MediaWatcher
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.media.lyricsRequest
import com.gt8d.launcher.ui.lifecycle.VisibleUiEffect
import com.gt8d.launcher.weather.WeatherState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class BoardTabSelection(
    initial: BoardTab,
    private val scope: CoroutineScope,
    private val save: suspend (BoardTab) -> Unit,
) {
    var selected by mutableStateOf(initial)
        private set
    private var saved = initial
    private var observed = initial
    private var awaitingConfig = false
    private var pending = 0
    private val mutex = Mutex()

    fun restore(tab: BoardTab) {
        observed = tab
        // 保存完了後に先行分の設定通知だけが遅れて届く場合もある。
        if (pending != 0 || (awaitingConfig && tab != saved)) return
        awaitingConfig = false
        saved = tab
        selected = tab
    }

    fun select(tab: BoardTab) {
        if (tab == selected) return
        selected = tab
        pending++
        // タップ順にロックを取り、先行する保存の結果では後続の選択を上書きしない。
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                mutex.withLock {
                    if (tab != saved) {
                        save(tab)
                        saved = tab
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DiagLog.d("Panel", "board tab save failed")
            } finally {
                pending--
                if (pending == 0) {
                    awaitingConfig = observed != saved
                    selected = saved
                }
            }
        }
    }
}

@Composable
internal fun rememberBoardTabSelection(tab: BoardTab): BoardTabSelection {
    val scope = rememberCoroutineScope()
    val selection = remember {
        BoardTabSelection(tab, scope) { target ->
            AppGraph.config.update { it.copy(boardTab = target) }
        }
    }
    LaunchedEffect(tab) { selection.restore(tab) }
    return selection
}

internal class BoardPanelBinding(
    val playback: BoardPlaybackState,
    private val send: (BoardPlaybackKey, BoardAction, Long?) -> Boolean,
) {
    private val supported = if (playback.key == null) emptySet() else playback.actions
    val controls = BoardControls(
        play = BoardAction.Play in supported, pause = BoardAction.Pause in supported,
        previous = BoardAction.Previous in supported, next = BoardAction.Next in supported,
        seek = BoardAction.Seek in supported,
    )
    val now = playback.nowPlaying?.let {
        if (it.hasFavorite && BoardAction.Favorite !in supported) it.copy(hasFavorite = false) else it
    }

    fun onAction(action: MediaAction) {
        val key = playback.key ?: return
        val command = when (action) {
            MediaAction.Play -> BoardAction.Play
            MediaAction.Pause -> BoardAction.Pause
            MediaAction.Prev -> BoardAction.Previous
            MediaAction.Next -> BoardAction.Next
            MediaAction.Favorite -> BoardAction.Favorite
        }
        if (command in supported) send(key, command, null)
    }

    fun seek(start: BoardPlaybackKey?, position: Long) {
        if (start != null && start === playback.key && controls.seek) send(start, BoardAction.Seek, position)
    }
}

@Composable
internal fun rememberBoardBinding(home: Boolean = false): State<BoardPanelBinding?> {
    val partner = if (home) null else AppGraph.runner.panelPartner
    val binding = remember(partner) { mutableStateOf<BoardPanelBinding?>(null) }
    VisibleUiEffect(partner) {
        val playback = if (partner == null) {
            MediaWatcher.homeBoardPlayback(this)
        } else {
            MediaWatcher.boardPlayback(this, partner.value).also { board ->
                launch { partner.collect { board.updatePartner(it) } }
            }
        }
        try {
            playback.state.collect { binding.value = BoardPanelBinding(it, playback::send) }
        } finally {
            binding.value = null
        }
    }
    return binding
}

internal fun NowPlaying.lyricsKey() = lyricsRequest?.let { pkg to it }

@Composable
internal fun boardLyrics(now: NowPlaying?, source: NowPlaying?, lyrics: LyricsState): LyricsState {
    // 取得元が先に切り替わっても、前の歌詞を新しい曲に付け替えない。
    val origin = remember(lyrics) { source?.lyricsKey() }
    return if (origin != null && origin == source?.lyricsKey() && origin == now?.lyricsKey()) lyrics
        else LyricsState.Off
}

@Composable
internal fun BoundMusicBoard(
    state: PanelState,
    actions: PanelActions,
    elapsedRealtime: () -> Long,
    layout: BoardLayout = BoardLayout(),
    onEdit: (Boolean) -> Unit = {},
    playback: State<BoardPanelBinding?>,
    homeAppInfo: ((String) -> AppInfo)? = null,
) {
    val binding = playback.value ?: return
    val now = binding.now
    val position = rememberPanelPlaybackPosition(now, elapsedRealtime)
    if (homeAppInfo != null && now != null) {
        // 初期表示後に再生アプリが変わっても、親で再生位置まで購読しない。
        val catalog = AppGraph.appCatalogState
        LaunchedEffect(catalog, now.pkg) { catalog.request(setOf(now.pkg)) }
    }
    val forecast = if (homeAppInfo != null) state.weather else if (layout.needsWeatherFor(now == null)) {
        val weather = AppGraph.weather
        VisibleUiEffect(weather) { weather.whileVisible() }
        weather.state.collectAsStateWithLifecycle().value
    } else WeatherState()
    val lyrics = if (state.lyricsEnabled) {
        val source by MediaWatcher.nowPlaying.collectAsStateWithLifecycle()
        val result by AppGraph.lyrics.state.collectAsStateWithLifecycle()
        boardLyrics(now, source, result)
    } else LyricsState.Off

    // BoardPlayer は onSeek の変更でドラッグを破棄する。位置・アート更新では維持し、
    // 確定時にこのコールバックのキー、押下時のキー、最新の送信用キーを照合する。
    val key = binding.playback.key
    val currentBinding by rememberUpdatedState(binding)
    var pressedKey by remember { mutableStateOf<BoardPlaybackKey?>(null) }
    val onSeek = remember(key) {
        { positionMs: Long ->
            if (key === pressedKey) currentBinding.seek(key, positionMs)
        }
    }
    MusicBoard(
        state.copy(now = now, position = { position.longValue }, weather = forecast, lyrics = lyrics),
        actions.copy(onMediaAction = binding::onAction, onSeek = onSeek),
        video = binding.playback.kind == BoardKind.Video,
        capabilities = binding.controls,
        itemKey = binding.playback.displayItemKey,
        layout = layout,
        onEdit = onEdit,
        homeAppInfo = homeAppInfo,
        modifier = Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressedKey = currentBinding.playback.key
                // 同じボタンの押下中に操作先だけが変わっても、新しい宛先のクリックにしない。
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (currentBinding.playback.key !== pressedKey) event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        },
    )
}
