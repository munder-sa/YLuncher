package com.gt8d.launcher.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gt8d.launcher.boot.BootPhase
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.sets.Opening
import com.gt8d.launcher.ui.gesture.BoardSwipeGuard
import com.gt8d.launcher.ui.theme.Dims
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal data class BoardQuickSource(
    val config: () -> LauncherConfig?,
    val playback: State<BoardPanelBinding?>?,
    val displayMode: BoardDisplayMode?,
    val phase: StateFlow<BootPhase>,
    val opening: StateFlow<Opening?>,
    val save: suspend (BoardQuickUpdate) -> Unit,
    val available: () -> Boolean = { true },
    val editing: () -> Boolean = { false },
) {
    fun allowed(boot: BootPhase = phase.value, launch: Opening? = opening.value): Boolean {
        val current = config() ?: return false
        return canOpenBoardQuickActions(current, available(), boot, launch != null, editing())
    }
}

internal class BoardQuickLayer(
    val source: BoardQuickSource,
    val boardVisible: Boolean,
    val leftDock: Boolean,
    val progress: State<Float>,
    val open: Boolean,
    val blocking: Boolean,
    val toggle: () -> Unit,
    val dismiss: () -> Unit,
    val select: (BoardQuickActions.() -> BoardQuickUpdate?) -> Unit,
    val settings: () -> Unit,
)

internal val LocalBoardQuick = compositionLocalOf<BoardQuickLayer?> { null }

/** 編集・一覧・設定中は呼び出しごと外れ、タブ移動や回転ではメニューだけを破棄する。 */
@Composable
internal fun BoardQuickHost(
    source: BoardQuickSource?,
    tab: BoardTab,
    leftDock: Boolean,
    reduceMotion: Boolean,
    onSettings: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (source == null) {
        content()
        return
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val guard = remember { BoardSwipeGuard() }
    val current by rememberUpdatedState(source)
    val boardVisible = tab == BoardTab.Board
    val layer = key(lifecycle, tab, leftDock, LocalConfiguration.current.orientation) {
        var ticket by remember { mutableStateOf<Any?>(null) }
        val shown = ticket
        val open = shown != null
        val immediate = boardMotionReduced(reduceMotion)
        val progress = rememberQuickProgress(open, immediate)
        val fading by remember(progress) { derivedStateOf { progress.value > 0f } }
        val blocking = open || (!immediate && fading)
        fun allowed() = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && current.allowed()
        fun dismiss() {
            if (ticket === shown) ticket = null
        }
        fun take(): Boolean {
            if (shown == null || ticket !== shown) return false
            ticket = null
            return allowed()
        }
        if (open) {
            LaunchedEffect(shown, source.phase, source.opening) {
                current.phase.combine(current.opening) { boot, launch -> current.allowed(boot, launch) }
                    .first { !it }
                dismiss()
            }
            DisposableEffect(shown) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) dismiss()
                }
                lifecycle.addObserver(observer)
                onDispose {
                    lifecycle.removeObserver(observer)
                    dismiss()
                }
            }
        }
        if (blocking) DisposableEffect(guard) {
            focus.clearFocus(force = true)
            guard.blockForSave()
            onDispose { guard.endSave() }
        }
        BoardQuickLayer(source, boardVisible, leftDock, progress, open, blocking,
            toggle = {
                if (ticket != null) ticket = null
                else if (allowed()) ticket = Any()
            },
            dismiss = ::dismiss,
            select = { action ->
                if (take()) {
                    val latest = current
                    val config = latest.config()
                    if (config != null) {
                        val update = BoardQuickActions(config, latest.playback?.value?.playback,
                            latest.displayMode, boardVisible).action()
                        if (update != null) scope.launch {
                            try {
                                latest.save(update)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                DiagLog.d("Panel", "quick setting save failed")
                            }
                        }
                    }
                }
            },
            settings = { if (take()) onSettings() },
        )
    }
    CompositionLocalProvider(LocalBoardQuick provides layer) {
        // 項目と通信表示が消費しなかったタップだけ、外周や枠の隙間も含めてここで受ける。
        val outside = if (!layer.blocking) Modifier else Modifier.pointerInput(layer.open) {
            detectTapGestures { layer.dismiss() }
        }
        Box(Modifier.fillMaxSize().then(guard.modifier).then(outside)) { content() }
        if (layer.open) BackHandler(onBack = layer.dismiss)
    }
}

// 閉じ始めても背面には通さず、読み上げ・フォーカス対象は増やさない。
private fun BoardQuickLayer.shield() = Modifier.clearAndSetSemantics {}
    .focusProperties { canFocus = false }
    .clickable(interactionSource = null, indication = null, onClick = dismiss)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private val HiddenBackground = Modifier.clearAndSetSemantics {}
    .focusProperties { enter = { FocusRequester.Cancel } }.focusGroup()

/** 本文以外の領域。既存の weight や余白は外枠に残し、ボタンより前でタップを受ける。 */
@Composable
internal fun BoardQuickBackground(modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
    val layer = LocalBoardQuick.current
    if (layer == null) {
        content(modifier)
        return
    }
    Box(modifier.then(if (layer.blocking) HiddenBackground else Modifier), propagateMinConstraints = true) {
        content(Modifier)
        if (layer.blocking) Spacer(Modifier.matchParentSize().then(layer.shield()))
    }
}

internal val QuickPlayerTop = HorizontalAlignmentLine(::minOf)
internal val QuickHeaderBottom = HorizontalAlignmentLine(::maxOf)
internal val QuickControlsTop = HorizontalAlignmentLine(::minOf)

internal fun Modifier.quickLine(line: HorizontalAlignmentLine, bottom: Boolean = false) =
    layout { measurable, constraints ->
        val child = measurable.measure(constraints)
        layout(child.width, child.height, mapOf(line to if (bottom) child.height else 0)) {
            child.place(0, 0)
        }
    }

@Composable
internal fun BoardQuickBody(content: @Composable () -> Unit) {
    val layer = LocalBoardQuick.current
    if (layer == null) {
        content()
        return
    }
    val listVisible = !layer.boardVisible
    Layout(modifier = Modifier.fillMaxSize().clipToBounds(), content = {
        Box(if (layer.blocking) HiddenBackground else Modifier) {
            // 閉じている間はホストの更新でプレイヤーの文字を再構成しない。
            CompositionLocalProvider(LocalBoardQuick provides layer.takeIf { it.blocking }, content = content)
        }
        if (layer.blocking) {
            Spacer(layer.shield())
            Spacer(Modifier.background(BoardBackground).testTag("board_quick_page"))
            if (listVisible) Spacer(Modifier.background(BoardBackground))
            QuickMenu(layer)
        }
    }) { children, constraints ->
        val body = children.first().measure(constraints)
        val shield = children.getOrNull(1)?.measure(constraints)
        val popup = children.getOrNull(if (listVisible) 4 else 3)
            ?: return@Layout layout(body.width, body.height) { body.place(0, 0) }
        // 本文の座標だけで表示範囲を決め、メニューの余白はその範囲に合わせる。
        val top = body[QuickPlayerTop]
        val header = body[QuickHeaderBottom].takeUnless { it == AlignmentLine.Unspecified } ?: 0
        val controls = body[QuickControlsTop].takeUnless { it == AlignmentLine.Unspecified } ?: body.height
        val bottom = minOf(controls, body.height)
        val available = bottom - header
        val fullPage = (top != AlignmentLine.Unspecified && top < 0) || available < Dims.MinTouch.roundToPx() ||
            body.width < 260.dp.roundToPx() || body.height < 200.dp.roundToPx()
        val menu = popup.measure(constraints.copy(minHeight = 0, maxHeight = if (fullPage) body.height else available))
        val gap = if (header == 0) 10.dp else 28.dp
        val y = if (fullPage) (body.height - menu.height) / 2
            else header + minOf(gap.roundToPx(), (available - menu.height) / 2)
        val cover = when {
            fullPage -> children[2].measure(constraints)
            // 一覧は上の余白とメニューの角の裏まで隠し、下の行は元の位置に残す。
            listVisible -> children[3].measure(Constraints.fixed(body.width, y + menu.height))
            else -> null
        }
        layout(body.width, body.height) {
            body.place(0, 0)
            shield?.place(0, 0)
            cover?.place(0, 0)
            menu.place(0, y)
        }
    }
}

@Composable
private fun QuickMenu(layer: BoardQuickLayer) {
    val source = layer.source
    val config = source.config() ?: return
    val shown = BoardQuickActions(config, source.playback?.value?.playback, source.displayMode, layer.boardVisible)
    BoardQuickSettings(
        visible = layer.open, leftDock = layer.leftDock, reduceMotion = shown.reduceMotion,
        lyrics = shown.lyrics, artworkColor = shown.artworkColor,
        onLyrics = { layer.select { shown.onLyrics(this) } },
        onArtworkColor = { layer.select { shown.onArtworkColor(this) } },
        onReduceMotion = { layer.select { shown.onReduceMotion(this) } },
        onSettings = layer.settings, displayItemKey = shown.displayItemKey, hostProgress = layer.progress,
    )
}
