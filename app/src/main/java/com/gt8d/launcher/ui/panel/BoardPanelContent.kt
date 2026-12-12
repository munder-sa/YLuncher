package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.MAX_PANEL_APPS
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.ui.layout.OneLineText
import com.gt8d.launcher.ui.layout.PanelLayout
import com.gt8d.launcher.ui.theme.Dims

private val PanelGap = 7.dp

@Composable
internal fun EditableBoardPanel(
    state: PanelState,
    actions: PanelActions,
    tab: BoardTab,
    onSelect: (BoardTab) -> Unit,
    iconPage: MutableIntState,
    layout: BoardLayout,
    onSave: suspend (BoardLayout) -> Unit,
    board: @Composable (onEdit: (Boolean) -> Unit) -> Unit,
) {
    val index = state.currentSetIndex
    val draft = rememberBoardDraft(index, state.sets.getOrNull(index - 1)?.id)
    EditableBoard(draft, layout, onSave) { edit ->
        BoardPanelContent(state, actions, tab, onSelect, iconPage) { board(edit) }
    }
}

@Composable
internal fun EditableBoard(
    draftState: MutableState<BoardDraft?>,
    layout: BoardLayout,
    onSave: suspend (BoardLayout) -> Unit,
    content: @Composable (onEdit: (Boolean) -> Unit) -> Unit,
) {
    var draft by draftState
    val current = draft
    if (current == null) {
        content { right -> draft = BoardDraft(layout, !layout.wide && right) }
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
    iconPage: MutableIntState,
    board: @Composable () -> Unit,
) {
    val direction = if (state.placement == PanelPlacement.Left) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Row(
            Modifier.fillMaxSize().background(BoardBackground).padding(PanelGap),
            horizontalArrangement = Arrangement.spacedBy(PanelGap),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(PanelGap)) {
                    if (state.needsPermission) {
                        PermissionBanner(state.missingPermissions, actions.onOpenPermissions)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            BoardTab.Board -> board()
                            BoardTab.Apps -> BoardApps(state, actions, iconPage)
                            BoardTab.Sets -> PanelSetCards(
                                state.sets, state.setAppInfo, state.currentSetIndex,
                                actions.onOpenSet, actions.onNewSet, Modifier.fillMaxSize(),
                            )
                        }
                    }
                    BoardTabs(tab, onSelect)
                }
                Dock(
                    state.dockStatus, state.dockApps, state.showCar, showHome = true,
                    actions.onHome, actions.onCar, actions.onAppList, actions.onAppListLongPress,
                    actions.onLaunch, state.settingsApp, actions.onSettings,
                )
            }
        }
    }
}

@Composable
private fun BoardApps(state: PanelState, actions: PanelActions, page: MutableIntState) {
    BoxWithConstraints(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        val columns = PanelLayout.columns(maxWidth.value)
        val width = PanelLayout.CELL_DP * columns + PanelLayout.GAP_DP * (columns - 1)
        IconGrid(
            apps = state.panelApps.take(MAX_PANEL_APPS), columns = columns,
            onLaunch = actions.onLaunch, onAdd = actions.onAdd,
            modifier = Modifier.width(width.dp).testTag("icon_grid"),
            page = page.intValue, onPageSettled = { page.intValue = it },
        )
    }
}

@Composable
private fun BoardTabs(tab: BoardTab, onSelect: (BoardTab) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup().testTag("board_tabs")) {
        for (entry in BoardTab.entries) {
            val selected = tab == entry
            val color = if (selected) Color.White else Color(0xFFBFBEC9)
            val (icon, label) = when (entry) {
                BoardTab.Board -> Icons.Default.Window to "ボード"
                BoardTab.Apps -> Icons.Default.GridView to "アプリ"
                BoardTab.Sets -> Icons.Default.Tune to "セット"
            }
            Box(
                Modifier.weight(1f).heightIn(min = Dims.MinTouch).clip(BoardShape)
                    .selectable(selected, role = Role.Tab) { if (!selected) onSelect(entry) }
                    .testTag("board_tab_${entry.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier.padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(PanelGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, Modifier.size(24.dp), tint = color)
                    OneLineText(label, color = color, fontSize = 18.sp,
                        fontWeight = if (selected) FontWeight.Bold else null)
                }
                if (selected) {
                    Spacer(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                        .width(90.dp).height(4.dp).background(Color(0xFFFF846B), RoundedCornerShape(50)))
                }
            }
        }
    }
}
