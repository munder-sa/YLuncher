package com.gt8d.launcher.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.ui.gesture.BoardSwipeGuard
import com.gt8d.launcher.ui.theme.Dims
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class BoardDraft(
    val layout: BoardLayout,
    val rightSlot: Boolean,
    val canEditLower: Boolean = false,
    val lowerSlot: Boolean = false,
)

internal fun restoreBoardDraft(index: Int, setId: String?, values: List<Any?>): BoardDraft? {
    val legacy = values.size == 7
    val hasLowerWide = values.size == 13
    if (!legacy && values.size != 11 && !hasLowerWide) return null
    if (values[0] != index || values[1] != setId) return null
    fun widget(at: Int) = BoardWidget.entries.firstOrNull { it.name == values[at] }
    val layout = BoardLayout(
        wide = values[2] as? Boolean ?: return null,
        left = widget(3) ?: return null,
        right = widget(4) ?: return null,
        single = widget(5) ?: return null,
        lowerLeft = if (legacy) BoardWidget.Empty else widget(7) ?: return null,
        lowerRight = if (legacy) BoardWidget.Empty else widget(8) ?: return null,
        lowerWide = if (!hasLowerWide) false else values[11] as? Boolean ?: return null,
        lowerSingle = if (!hasLowerWide) BoardWidget.Empty else widget(12) ?: return null,
    )
    return BoardDraft(
        layout = layout,
        rightSlot = values[6] as? Boolean ?: return null,
        canEditLower = if (legacy) false else values[9] as? Boolean ?: return null,
        lowerSlot = if (legacy) false else values[10] as? Boolean ?: return null,
    )
}

@Composable
internal fun rememberBoardDraft(index: Int, setId: String?): MutableState<BoardDraft?> {
    // inputs は表示中の切替に効く。再生成時にも保存元のセットを照合する。
    val saver = listSaver<BoardDraft?, Any?>(
        save = { draft ->
            if (draft == null) emptyList() else with(draft.layout) {
                listOf(index, setId, wide, left.name, right.name, single.name, draft.rightSlot,
                    lowerLeft.name, lowerRight.name, draft.canEditLower, draft.lowerSlot,
                    lowerWide, lowerSingle.name)
            }
        },
        restore = { restoreBoardDraft(index, setId, it) },
    )
    return rememberSaveable(index, setId, stateSaver = saver) { mutableStateOf<BoardDraft?>(null) }
}

private val EditorError = Color(0xFFFF846B)
private val EditorCaption = Color(0xFFC4C3CD)

private val BoardWidget.title: String get() = when (this) {
    BoardWidget.Weather -> "天気"
    BoardWidget.Calendar -> "カレンダー"
    BoardWidget.Rain -> "降雨予報"
    BoardWidget.Forecast -> "天気＋降雨"
    BoardWidget.Empty -> "空き"
}

@Composable
internal fun BoardEditor(
    draft: BoardDraft,
    saved: BoardLayout,
    onChange: (BoardDraft) -> Unit,
    onClose: () -> Unit,
    onSave: suspend (BoardLayout) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val swipeGuard = remember { BoardSwipeGuard() }
    DisposableEffect(swipeGuard) { onDispose { swipeGuard.endSave() } }
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val layout = draft.layout
    val right = draft.rightSlot
    val showLower = draft.canEditLower && !layout.wide
    val showLowerWide = showLower && layout.lowerWide
    // 上段単独の横長では下段の選択を記憶するだけで、操作対象は必ず single にする。
    val lower = showLower && draft.lowerSlot
    val activeRow = if (lower) layout.lowerRow else layout

    fun change(next: BoardDraft) {
        if (saving) return
        if (next.layout != layout) failed = false
        onChange(next)
    }

    fun finish() {
        if (saving) return
        // 上段のみの編集（旧7項目の下書きを含む）では非表示の配置も保存済みのままにする。
        val result = if (draft.canEditLower) layout else layout.copy(
            lowerLeft = saved.lowerLeft, lowerRight = saved.lowerRight,
            lowerWide = saved.lowerWide, lowerSingle = saved.lowerSingle,
        )
        if (result == saved) {
            onClose()
            return
        }
        // 再描画を待たずに連打と戻るを止める。
        saving = true
        swipeGuard.blockForSave()
        failed = false
        scope.launch {
            try {
                onSave(result)
            } catch (e: CancellationException) {
                saving = false
                throw e
            } catch (e: Exception) {
                saving = false
                failed = true
                return@launch
            } finally {
                swipeGuard.endSave()
            }
            onClose()
        }
    }

    BackHandler { if (!saving) onClose() }
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().then(swipeGuard.modifier)
            .background(Color.Black).padding(BoardGap).testTag("board_editor"),
        verticalArrangement = Arrangement.spacedBy(BoardGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(if (showLower) 4.dp else BoardGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("ウィジェット編集", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center)
            EditorRow(Modifier.selectableGroup()) {
                EditorButton("2枠", !saving, selected = !layout.wide && !showLowerWide) {
                    val lowerWide = if (draft.canEditLower) false else layout.lowerWide
                    change(draft.copy(layout = layout.copy(wide = false, lowerWide = lowerWide)))
                }
                if (draft.canEditLower) {
                    EditorButton("下段横長", !saving, selected = showLowerWide, weight = 1.5f) {
                        change(draft.copy(layout = layout.copy(wide = false, lowerWide = true), lowerSlot = true))
                    }
                }
                EditorButton("横長", !saving, selected = layout.wide) {
                    change(draft.copy(layout = layout.copy(wide = true)))
                }
            }
            if (layout.wide) {
                EditorRow(Modifier.selectableGroup()) {
                    EditorButton(layout.single.title, enabled = false, selected = true,
                        slot = "横長枠", tag = "board_slot_single") {}
                }
            } else {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BoardGap)) {
                    SlotRow(
                        row = layout, enabled = !saving, selectedRight = if (lower) null else right,
                        label = if (showLower) "上段" else "",
                        onSelect = { change(draft.copy(rightSlot = it, lowerSlot = false)) },
                        onSwap = { change(draft.copy(layout = layout.swapped())) },
                    )
                    if (showLowerWide) {
                        EditorRow {
                            EditorButton(layout.lowerSingle.title, !saving, selected = lower,
                                slot = "下段", tag = "board_slot_lower_single") {
                                change(draft.copy(lowerSlot = true))
                            }
                        }
                    } else if (showLower) {
                        SlotRow(
                            row = layout.lowerRow, enabled = !saving, selectedRight = if (lower) right else null,
                            label = "下段", lower = true,
                            onSelect = { change(draft.copy(rightSlot = it, lowerSlot = true)) },
                            onSwap = { change(draft.copy(layout = layout.withLowerRow(layout.lowerRow.swapped()))) },
                        )
                    }
                }
            }
            val (slot, target) = when {
                activeRow.wide -> "横長" to activeRow.single
                right -> "右" to activeRow.right
                else -> "左" to activeRow.left
            }
            if (showLower) {
                val hint = when {
                    showLowerWide && lower -> "下段は待機時のみ表示。外すと下段は非表示"
                    showLowerWide -> "下段は待機時のみ表示。上段で重複すると入れ替え"
                    else -> "下段は待機時のみ表示。同じ段で重複すると入れ替え"
                }
                Text(hint, color = EditorCaption, fontSize = 16.sp, textAlign = TextAlign.Center)
            } else {
                Text("${slot}枠に置くもの", color = Color.White, fontSize = Dims.BodyText)
            }
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BoardGap)) {
                for (pair in BoardWidget.entries.chunked(2)) {
                    EditorRow {
                        for (widget in pair) {
                            EditorButton(
                                if (widget == BoardWidget.Empty) "外す" else widget.title,
                                enabled = !saving && widget != target, selected = widget == target,
                                tag = "board_pick_${widget.name.lowercase()}",
                            ) {
                                val next = when {
                                    !lower -> layout.place(right, widget)
                                    showLowerWide -> layout.copy(lowerSingle = widget)
                                    else -> layout.withLowerRow(activeRow.place(right, widget))
                                }
                                change(draft.copy(layout = next))
                            }
                        }
                    }
                }
            }
            if (!layout.wide && !showLower) {
                Text("反対側と同じものを選ぶと入れ替わります", color = EditorCaption,
                    fontSize = 16.sp, textAlign = TextAlign.Center)
            }
            if (failed) {
                // エラーが折り返しても操作行の高さを保ち、末尾のメッセージを表示する。
                Text("配置を保存できませんでした", color = EditorError,
                    fontSize = Dims.BodyText, textAlign = TextAlign.Center)
                LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            }
        }
        EditorRow {
            EditorButton("取消", !saving) { if (!saving) onClose() }
            val label = when {
                saving -> "保存中"
                failed -> "再試行"
                else -> "完了"
            }
            EditorButton(label, !saving, primary = true) { finish() }
        }
    }
}

@Composable
private fun SlotRow(
    row: BoardLayout,
    enabled: Boolean,
    selectedRight: Boolean?,
    label: String,
    lower: Boolean = false,
    onSelect: (Boolean) -> Unit,
    onSwap: () -> Unit,
) {
    EditorRow {
        EditorButton(row.left.title, enabled, selectedRight == false, "${label}左",
            tag = if (lower) "board_slot_lower_left" else "board_slot_left") {
            onSelect(false)
        }
        Box(
            Modifier.width(Dims.MinTouch).fillMaxHeight().clip(BoardShape).background(BoardTile)
                .clickable(enabled = enabled, role = Role.Button, onClick = onSwap),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.SwapHoriz, if (lower) "下段の左右を入れ替え" else "左右を入れ替え",
                Modifier.size(36.dp), tint = Color.White)
        }
        EditorButton(row.right.title, enabled, selectedRight == true, "${label}右",
            tag = if (lower) "board_slot_lower_right" else "board_slot_right") {
            onSelect(true)
        }
    }
}

@Composable
private fun EditorRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Dims.MinTouch).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BoardGap),
        content = content,
    )
}

@Composable
private fun RowScope.EditorButton(
    label: String,
    enabled: Boolean,
    selected: Boolean? = null,
    slot: String? = null,
    tag: String? = null,
    primary: Boolean = false,
    weight: Float = 1f,
    onClick: () -> Unit,
) {
    val background = when {
        primary -> Color.White
        selected == true -> BoardSelectionBackground
        else -> BoardTile
    }
    val action = if (selected == null) Modifier.clickable(enabled, role = Role.Button, onClick = onClick)
        else Modifier.selectable(selected, enabled, role = Role.RadioButton, onClick = onClick)
    Column(
        Modifier.weight(weight).fillMaxHeight()
            .clip(BoardShape).background(background)
            .then(if (selected == true) Modifier.border(3.dp, Color.White, BoardShape) else Modifier)
            .then(action).then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = BoardGap, vertical = if (slot == null) BoardGap else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (slot != null) {
            Text(if (selected == true) "$slot・選択中" else slot,
                color = if (selected == true) Color.White else EditorCaption,
                fontSize = 16.sp, textAlign = TextAlign.Center)
        }
        Text(label, color = if (primary) Color.Black else Color.White,
            fontSize = Dims.BodyText, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}
