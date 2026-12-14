package com.gt8d.launcher.ui.panel

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.ui.theme.Dims
import kotlin.math.roundToInt

private val PanelGap = 7.dp
internal val BoardSelectionBackground = Color(0xFF353535)
internal val LocalEditLowerSlot = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
internal fun EditableBoardPanel(
    state: PanelState,
    actions: PanelActions,
    tab: BoardTab,
    onSelect: (BoardTab) -> Unit,
    // 編集画面の既存の呼び出しとの互換用。アプリタブではページを使わない。
    iconPage: MutableIntState? = null,
    layout: BoardLayout,
    onSave: suspend (BoardLayout) -> Unit,
    apps: @Composable () -> Unit = {},
    canEditLower: () -> Boolean = { state.now == null },
    quick: BoardQuickSource? = null,
    board: @Composable (onEdit: (Boolean) -> Unit) -> Unit,
) {
    val index = state.currentSetIndex
    val draft = rememberBoardDraft(index, state.sets.getOrNull(index - 1)?.id)
    EditableBoard(draft, layout, onSave, canEditLower) { edit ->
        BoardPanelContent(state, actions, tab, onSelect, apps,
            quick = quick?.copy(editing = { draft.value != null })) { board(edit) }
    }
}

@Composable
internal fun EditableBoard(
    draftState: MutableState<BoardDraft?>,
    layout: BoardLayout,
    onSave: suspend (BoardLayout) -> Unit,
    canEditLower: () -> Boolean = { false },
    content: @Composable (onEdit: (Boolean) -> Unit) -> Unit,
) {
    var draft by draftState
    val current = draft
    if (current == null) {
        fun open(right: Boolean, lower: Boolean) {
            if (draft != null || (lower && layout.wide)) return
            // 再生状態は入口でだけ評価し、編集中は下書きの対象を変えない。
            val idle = canEditLower()
            if (lower && !idle) return
            draft = BoardDraft(layout, rightSlot = !layout.wide && right, canEditLower = idle, lowerSlot = lower)
        }
        CompositionLocalProvider(LocalEditLowerSlot provides { right -> open(right, lower = true) }) {
            content { right -> open(right, lower = false) }
        }
    } else {
        // 分割ではドック・タブを含む全体、ホームでは右側だけを置き換える。
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoardEditor(current, layout, onChange = { draft = it }, onClose = { draft = null }, onSave = onSave)
        }
    }
}

@Composable
internal fun BoardPanelContent(
    state: PanelState,
    actions: PanelActions,
    tab: BoardTab,
    onSelect: (BoardTab) -> Unit,
    apps: @Composable () -> Unit,
    quick: BoardQuickSource? = null,
    board: @Composable () -> Unit,
) {
    val direction = if (state.placement == PanelPlacement.Left) LayoutDirection.Rtl else LayoutDirection.Ltr
    BoardQuickHost(quick, tab, direction == LayoutDirection.Rtl, state.boardReduceMotion, actions.onAppListLongPress) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Row(
                Modifier.fillMaxSize().background(BoardBackground).padding(PanelGap),
                horizontalArrangement = Arrangement.spacedBy(PanelGap),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(PanelGap)) {
                        if (state.needsPermission) {
                            BoardQuickBackground {
                                PermissionBanner(state.missingPermissions, actions.onOpenPermissions)
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            BoardQuickBody {
                                when (tab) {
                                    BoardTab.Board -> board()
                                    BoardTab.Apps -> apps()
                                    BoardTab.Sets -> PanelSetCards(
                                        state.sets, state.setAppInfo, state.currentSetIndex,
                                        actions.onOpenSet, actions.onNewSet, Modifier.fillMaxSize(),
                                        selectedBackground = BoardSelectionBackground,
                                    )
                                }
                            }
                        }
                        BoardQuickBackground { BoardTabs(tab, state.boardReduceMotion, onSelect) }
                    }
                    BoardDock(state, actions, showHome = true)
                }
            }
        }
    }
}

@Composable
internal fun boardMotionReduced(reduceMotion: Boolean): Boolean {
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    return reduceMotion || scale?.scaleFactor == 0f
}

private val TabPadding = 10.5.dp
private val TabBackgroundHeight = 56.dp
private val TabSlide = tween<Float>(140, easing = CubicBezierEasing(.2f, 0f, .1f, 1f))
private val BoardTab.inset get() = when (this) {
    BoardTab.Board -> 6.5.dp
    BoardTab.Apps -> 0.dp
    BoardTab.Sets -> (-6.5).dp
}

@Composable
private fun BoardTabs(tab: BoardTab, reduceMotion: Boolean, onSelect: (BoardTab) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val width = constraints.maxWidth
        val density = LocalDensity.current
        // Row の等分で生じる ±1px は先頭のタブに入る。余白も図柄と同じく左右別に丸める。
        val third = (width / 3f).roundToInt()
        val start = when (tab) {
            BoardTab.Board -> 0
            BoardTab.Apps -> width - 2 * third
            BoardTab.Sets -> width - third
        }
        val slot = if (tab == BoardTab.Board) width - 2 * third else third
        val left = with(density) { (TabPadding + tab.inset).roundToPx() }
        val right = with(density) { (TabPadding - tab.inset).roundToPx() }
        val target = start + left
        val position = if (boardMotionReduced(reduceMotion)) null else key(width, density.density) {
            animateFloatAsState(target.toFloat(), TabSlide, label = "boardTab")
        }
        Box(Modifier.offset { IntOffset(position?.value?.roundToInt() ?: target, 0) }
            .width(with(density) { (slot - left - right).coerceAtLeast(0).toDp() })
            .height(TabBackgroundHeight).background(BoardSelectionBackground, RoundedCornerShape(50)))
        BoardTabButtons(tab, onSelect)
    }
}

@Composable
private fun BoardTabButtons(tab: BoardTab, onSelect: (BoardTab) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup().testTag("board_tabs")) {
        for (entry in BoardTab.entries) {
            val selected = tab == entry
            // 両端の図柄と背景だけを内側に寄せ、押せる範囲は全幅の3等分を保つ。
            Box(
                Modifier.weight(1f).height(Dims.MinTouch)
                    .selectable(selected, role = Role.Tab) { if (!selected) onSelect(entry) }
                    .semantics { contentDescription = entry.label }
                    .testTag("board_tab_${entry.name.lowercase()}")
                    .padding(start = TabPadding + entry.inset, end = TabPadding - entry.inset),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.fillMaxWidth().height(TabBackgroundHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    BoardTabIcon(entry, tint = if (selected) Color.White else Color(0xFFD6D5DD))
                }
            }
        }
    }
}
