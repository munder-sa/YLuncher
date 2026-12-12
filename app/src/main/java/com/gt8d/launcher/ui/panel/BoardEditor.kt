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
import com.gt8d.launcher.ui.theme.Dims
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class BoardDraft(val layout: BoardLayout, val rightSlot: Boolean)

@Composable
internal fun rememberBoardDraft(index: Int, setId: String?): MutableState<BoardDraft?> {
    // inputs は表示中の切替に効く。再生成時にも保存元のセットを照合する。
    val saver = listSaver<BoardDraft?, Any?>(
        save = { draft ->
            if (draft == null) emptyList() else with(draft.layout) {
                listOf(index, setId, wide, left.name, right.name, single.name, draft.rightSlot)
            }
        },
        restore = { values ->
            if (values.size != 7 || values[0] != index || values[1] != setId) null else BoardDraft(
                BoardLayout(
                    wide = values[2] as Boolean,
                    left = BoardWidget.valueOf(values[3] as String),
                    right = BoardWidget.valueOf(values[4] as String),
                    single = BoardWidget.valueOf(values[5] as String),
                ),
                rightSlot = values[6] as Boolean,
            )
        },
    )
    return rememberSaveable(index, setId, stateSaver = saver) { mutableStateOf<BoardDraft?>(null) }
}

private val EditorAccent = Color(0xFFFF846B)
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
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val layout = draft.layout
    val right = draft.rightSlot

    fun change(next: BoardDraft) {
        if (saving) return
        if (next.layout != layout) failed = false
        onChange(next)
    }

    fun finish() {
        if (saving) return
        if (layout == saved) {
            onClose()
            return
        }
        // 再描画を待たずに連打と戻るを止める。
        saving = true
        failed = false
        scope.launch {
            try {
                onSave(layout)
            } catch (e: CancellationException) {
                saving = false
                throw e
            } catch (e: Exception) {
                saving = false
                failed = true
                return@launch
            }
            onClose()
        }
    }

    BackHandler { if (!saving) onClose() }
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().background(Color.Black).padding(BoardGap).testTag("board_editor"),
        verticalArrangement = Arrangement.spacedBy(BoardGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(BoardGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("ウィジェット編集", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center)
            EditorRow(Modifier.selectableGroup()) {
                EditorButton("2枠", !saving, selected = !layout.wide) {
                    change(draft.copy(layout = layout.copy(wide = false)))
                }
                EditorButton("横長", !saving, selected = layout.wide) {
                    change(draft.copy(layout = layout.copy(wide = true)))
                }
            }
            EditorRow(Modifier.selectableGroup()) {
                if (layout.wide) {
                    EditorButton(layout.single.title, enabled = false, selected = true,
                        slot = "横長枠", tag = "board_slot_single") {}
                } else {
                    EditorButton(layout.left.title, !saving, !right, "左", "board_slot_left") {
                        change(draft.copy(rightSlot = false))
                    }
                    Box(
                        Modifier.width(Dims.MinTouch).fillMaxHeight().clip(BoardShape).background(BoardTile)
                            .clickable(enabled = !saving, role = Role.Button) {
                                change(draft.copy(layout = layout.swapped()))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.SwapHoriz, "左右を入れ替え", Modifier.size(36.dp), tint = Color.White)
                    }
                    EditorButton(layout.right.title, !saving, right, "右", "board_slot_right") {
                        change(draft.copy(rightSlot = true))
                    }
                }
            }
            val (slot, target) = when {
                layout.wide -> "横長" to layout.single
                right -> "右" to layout.right
                else -> "左" to layout.left
            }
            Text("${slot}枠に置くもの", color = Color.White, fontSize = Dims.BodyText)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BoardGap)) {
                for (pair in BoardWidget.entries.chunked(2)) {
                    EditorRow {
                        for (widget in pair) {
                            EditorButton(
                                if (widget == BoardWidget.Empty) "外す" else widget.title,
                                enabled = !saving && widget != target, selected = widget == target,
                                tag = "board_pick_${widget.name.lowercase()}",
                            ) { change(draft.copy(layout = layout.place(right, widget))) }
                        }
                    }
                }
            }
            if (!layout.wide) {
                Text("反対側と同じものを選ぶと入れ替わります", color = EditorCaption,
                    fontSize = 16.sp, textAlign = TextAlign.Center)
            }
            if (failed) {
                // エラーが折り返しても操作行の高さを保ち、末尾のメッセージを表示する。
                Text("配置を保存できませんでした", color = EditorAccent,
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
    onClick: () -> Unit,
) {
    val background = when {
        primary -> EditorAccent
        selected == true -> Color(0xFF352523)
        else -> BoardTile
    }
    val action = if (selected == null) Modifier.clickable(enabled, role = Role.Button, onClick = onClick)
        else Modifier.selectable(selected, enabled, role = Role.RadioButton, onClick = onClick)
    Column(
        Modifier.weight(1f).fillMaxHeight()
            .clip(BoardShape).background(background)
            .then(if (selected == true) Modifier.border(3.dp, EditorAccent, BoardShape) else Modifier)
            .then(action).then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(BoardGap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (slot != null) {
            Text(if (selected == true) "$slot・選択中" else slot,
                color = if (selected == true) EditorAccent else EditorCaption,
                fontSize = 16.sp, textAlign = TextAlign.Center)
        }
        Text(label, color = if (primary) Color.Black else Color.White,
            fontSize = Dims.BodyText, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}
