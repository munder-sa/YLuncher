package com.gt8d.launcher.ui.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.ui.home.LyricsIcon
import com.gt8d.launcher.ui.theme.Dims

private val QuickEase = CubicBezierEasing(.2f, 0f, .1f, 1f)
private val QuickPadding = 10.dp
private val QuickGap = 4.dp
private val QuickIcon = 24.dp
private val QuickInset = 6.dp
private val QuickText = 16.sp

private class QuickAction(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean?,
    val onClick: () -> Unit,
)

// 背面の入力を戻す時点も、表示と同じアニメーションから決める。
@Composable
internal fun rememberQuickProgress(visible: Boolean, immediate: Boolean): State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible, immediate) {
        val target = if (visible) 1f else 0f
        if (immediate) progress.snapTo(target)
        else if (progress.value != target) {
            progress.animateTo(target, tween(if (visible) 160 else 120, easing = QuickEase))
        }
    }
    return progress.asState()
}

/** 親は閉じるときも呼び出しを保ち、visible だけを切り替える。 */
@Composable
internal fun BoardQuickSettings(
    visible: Boolean,
    leftDock: Boolean,
    reduceMotion: Boolean,
    lyrics: Boolean?,
    artworkColor: Boolean?,
    onLyrics: () -> Unit,
    onArtworkColor: () -> Unit,
    onReduceMotion: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    displayItemKey: Any? = null,
    hostProgress: State<Float>? = null,
) {
    val immediate = boardMotionReduced(reduceMotion)
    val progress = hostProgress ?: rememberQuickProgress(visible, immediate)
    val hasOpacity by remember(progress) { derivedStateOf { progress.value > 0f } }
    // ホスト内では遮蔽とメニューを親が一緒に取り外す。
    if (hostProgress == null && !visible && (immediate || !hasOpacity)) return
    val interactive = visible && (immediate || hasOpacity)
    val actions = buildList {
        if (artworkColor != null) {
            if (lyrics != null) add(QuickAction("歌詞", LyricsIcon, lyrics, onLyrics))
            add(QuickAction("曲の色", Icons.Default.Palette, artworkColor, onArtworkColor))
        } else {
            add(QuickAction("動きを減らす", Icons.Default.SlowMotionVideo, reduceMotion, onReduceMotion))
        }
        add(QuickAction("設定", Icons.Default.Settings, null, onSettings))
    }

    // 入退場で動かさない外枠が、角や余白、項目間、退場中のタップも受け止める。
    Box(modifier.fillMaxWidth().clipToBounds().pointerInput(Unit) { detectTapGestures {} }) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().graphicsLayer {
                    val fraction = if (immediate) 1f else progress.value
                    alpha = fraction
                    translationX = (1f - fraction) * (if (leftDock) -12.dp.toPx() else 12.dp.toPx())
                }.testTag("board_quick_settings")
                    .then(if (interactive) Modifier else Modifier.clearAndSetSemantics {})
                    .clip(RoundedCornerShape(20.dp)).background(Color(0xFC14131A)),
            ) {
                val inner = maxWidth - QuickPadding * 2
                val gaps = QuickGap * (actions.size - 1)
                val vertical = inner < Dims.MinTouch * actions.size + gaps
                val itemWidth = if (vertical) inner else (inner - gaps) / actions.size
                // 横に図柄と全角3文字を置けない幅だけ、図柄を文字の上へ移す。
                val textWidth = with(LocalDensity.current) { QuickText.toDp() * 3 }
                val stacked = itemWidth < QuickInset * 2 + QuickIcon + QuickGap + textWidth
                // 操作領域を優先し、上下の余白だけを実際に余るピクセル数に収める。
                val verticalPadding = with(LocalDensity.current) {
                    val free = (constraints.maxHeight - Dims.MinTouch.roundToPx()).coerceAtLeast(0)
                    minOf(QuickPadding, (free / 2).toDp())
                }
                val scroll = Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), enabled = interactive)
                    .then(if (inner < Dims.MinTouch) {
                        Modifier.horizontalScroll(rememberScrollState(), enabled = interactive)
                            .width(Dims.MinTouch + QuickPadding * 2)
                    } else Modifier)
                    .padding(horizontal = QuickPadding, vertical = verticalPadding)
                if (vertical) {
                    Column(scroll, verticalArrangement = Arrangement.spacedBy(QuickGap)) {
                        for (action in actions) key(action.label, displayItemKey) {
                            QuickButton(action, interactive, stacked, Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Row(scroll.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(QuickGap)) {
                        for (action in actions) key(action.label, displayItemKey) {
                            QuickButton(action, interactive, stacked, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickButton(action: QuickAction, interactive: Boolean, stacked: Boolean, modifier: Modifier) {
    val selected = action.selected == true
    val tint = if (selected) BoardBackground else Color.White
    val input = if (!interactive) Modifier else Modifier
        .clickable(role = Role.Button, onClick = action.onClick)
        .semantics { action.selected?.let { this.selected = it } }
    // 操作範囲は角まで含む矩形のまま、背景だけを丸くする。
    val button = modifier.heightIn(min = Dims.MinTouch).then(input)
        .background(if (selected) Color.White else Color(0xFF2A2931), RoundedCornerShape(36.dp))
        .padding(QuickInset)
    val content: @Composable () -> Unit = {
        Icon(action.icon, null, Modifier.size(QuickIcon), tint = tint)
        // 行の高さを測るときも描画時も、段落幅をラベルの実幅に揃える。収まらなければ親の幅で折り返す。
        Text(action.label, modifier = Modifier.width(IntrinsicSize.Max),
            color = tint, fontSize = QuickText, lineHeight = 20.sp, letterSpacing = 0.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
    if (stacked) {
        Column(button, horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) { content() }
    } else {
        Row(button, verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QuickGap, Alignment.CenterHorizontally)) { content() }
    }
}
