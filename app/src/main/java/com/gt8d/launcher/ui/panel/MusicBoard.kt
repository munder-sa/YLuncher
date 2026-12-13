package com.gt8d.launcher.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.ui.lifecycle.rememberMinuteTime
import com.gt8d.launcher.ui.theme.Dims

internal data class BoardControls(
    val play: Boolean,
    val pause: Boolean,
    val previous: Boolean,
    val next: Boolean,
    val seek: Boolean,
)

internal val BoardBackground = Color(0xFF09090E)
internal val BoardTile = Color(0xFF20202B)
internal val BoardShape = RoundedCornerShape(16.dp)
internal val BoardGap = 8.dp
internal val AppInfo.boardLabel: String get() = label.ifBlank { pkg }

@Composable
internal fun MusicBoard(
    state: PanelState,
    actions: PanelActions,
    video: Boolean,
    capabilities: BoardControls,
    itemKey: Any?,
    modifier: Modifier = Modifier,
    layout: BoardLayout = BoardLayout(),
    onEdit: (rightSlot: Boolean) -> Unit = {},
    homeAppInfo: ((String) -> AppInfo)? = null,
) {
    val now = state.now
    val music = now != null && !video

    // 左ドックのために親が RTL でも、前後・シーク・日付の並びは変えない。
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val frame = modifier.fillMaxSize().background(BoardBackground).testTag("music_board")
        // ホームは左側に時計と天気がある。右側は再生専用で、戻る操作も親に任せる。
        if (homeAppInfo != null) {
            BoxWithConstraints(frame, contentAlignment = Alignment.Center) {
                if (now == null) {
                    val app = state.idleApp?.takeIf { it.installed }
                    if (app != null) {
                        BoardIdleApp(app, actions.onLaunch)
                    } else {
                        Text("再生中のメディアはありません", Modifier.padding(horizontal = 16.dp),
                            color = BoardCaption, fontSize = Dims.BodyText, textAlign = TextAlign.Center)
                    }
                } else {
                    val height = maxHeight
                    key(itemKey, video) {
                        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            BoardPlayer(
                                now, state.position, actions, capabilities, video = video, height = height,
                                expanded = !video, lyrics = state.lyrics, lyricsEnabled = state.lyricsEnabled,
                                homeApp = homeAppInfo(now.pkg),
                            )
                        }
                    }
                }
            }
            return@CompositionLocalProvider
        }

        var expanded by remember(itemKey, music) { mutableStateOf(false) }
        BackHandler(enabled = expanded) { expanded = false }
        val time by rememberMinuteTime()
        BoxWithConstraints(frame) {
            val height = maxHeight
            // 小さなウィンドウや大きな文字でも操作領域は縮めない。
            val scroll = key(itemKey, music, expanded) { rememberScrollState() }
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll),
                verticalArrangement = if (music) Arrangement.spacedBy(BoardGap) else Arrangement.SpaceBetween,
            ) {
                if (music) {
                    val playerHeight = if (expanded) height else maxOf(336.dp, height * .68f)
                    key(itemKey) {
                        BoardPlayer(
                            now = requireNotNull(now), position = state.position, actions = actions,
                            controls = capabilities, video = false, height = playerHeight, time = time,
                            expanded = expanded, onExpand = { expanded = !expanded },
                            lyrics = state.lyrics, lyricsEnabled = state.lyricsEnabled,
                            onEdit = { onEdit(false) },
                        )
                    }
                    if (!expanded) {
                        BoardWidgets(time.toLocalDate(), state.weather, idle = false,
                            height = maxOf(116.dp, height - playerHeight - BoardGap),
                            layout = layout, onAdd = onEdit, time = time)
                    }
                } else {
                    val idle = now == null
                    val app = if (idle) state.idleApp?.takeIf { it.installed } else null
                    val bottom = when {
                        now != null -> {
                            val metadata = if (now.hasFavorite) Dims.MinTouch else 48.dp
                            val seek = if (capabilities.seek && (now.durationMs ?: 0L) > 0L) Dims.MinTouch else BoardGap
                            maxOf(height * .35f, metadata + seek + Dims.MinTouch + 8.dp)
                        }
                        app != null -> Dims.MinTouch
                        else -> 0.dp
                    }
                    val headerHeight = Dims.MinTouch
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BoardClock(time, headerHeight, Modifier.weight(1f))
                        BoardEditButton { onEdit(false) }
                    }
                    val available = height - headerHeight - bottom - BoardGap * 2
                    val hasWeather = if (layout.wide) layout.single == BoardWidget.Weather
                        else layout.left == BoardWidget.Weather || layout.right == BoardWidget.Weather
                    val tileHeight = when {
                        layout.wide && layout.single == BoardWidget.Calendar ->
                            216.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
                        idle && hasWeather -> available.coerceIn(116.dp, 216.dp)
                        else -> available.coerceIn(116.dp, 176.dp)
                    }
                    // 文字が折り返す場合はカードの実測高を優先し、余白だけを上下に等分する。
                    Box(Modifier.padding(vertical = BoardGap)) {
                        CompositionLocalProvider(LocalVideoBoard provides !idle) {
                            BoardWidgets(time.toLocalDate(), state.weather, idle, height = tileHeight,
                                layout = layout, onAdd = onEdit, time = time)
                        }
                    }
                    if (now != null) {
                        key(itemKey) {
                            BoardPlayer(now, state.position, actions, capabilities, video = true,
                                height = bottom, time = time)
                        }
                    } else if (app != null) {
                        BoardIdleApp(app, actions.onLaunch)
                    } else {
                        // 下端行がなくても SpaceBetween で時計より下の中央に置く。
                        Spacer(Modifier.height(0.dp))
                    }
                }
            }
        }
    }
}
