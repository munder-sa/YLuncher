package com.gt8d.launcher.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.ui.layout.OneLineText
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
    val homeApp = now?.let { homeAppInfo?.invoke(it.pkg) }
    val music = now != null && !video
    var expanded by remember(itemKey, music) { mutableStateOf(false) }
    BackHandler(enabled = expanded) { expanded = false }
    val time by rememberMinuteTime()

    // 左ドックのために親が RTL でも、前後・シーク・日付の並びは変えない。
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.fillMaxSize().background(BoardBackground).testTag("music_board")) {
            val height = maxHeight
            // 小さなウィンドウや大きな文字でも操作領域は縮めない。
            val scroll = key(itemKey, music, expanded) { rememberScrollState() }
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(BoardGap),
            ) {
                if (music) {
                    val playerHeight = if (expanded) height else maxOf(336.dp, height * .68f)
                    key(itemKey) {
                        BoardPlayer(
                            now = requireNotNull(now), position = state.position, actions = actions,
                            controls = capabilities, video = false, height = playerHeight, time = time,
                            expanded = expanded, onExpand = { expanded = !expanded },
                            lyrics = state.lyrics, lyricsEnabled = state.lyricsEnabled,
                            onEdit = { onEdit(false) }, homeApp = homeApp,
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
                            // ホームでは動画名と配信元の2行分と、お気に入りの操作領域を確保する。
                            val metadata = when {
                                homeApp != null -> maxOf(Dims.MinTouch, 56.dp * LocalDensity.current.fontScale)
                                now.hasFavorite -> Dims.MinTouch
                                else -> 48.dp
                            }
                            val seek = if (capabilities.seek && (now.durationMs ?: 0L) > 0L) Dims.MinTouch else BoardGap
                            maxOf(height * .35f, metadata + seek + Dims.MinTouch + 8.dp)
                        }
                        app != null -> Dims.MinTouch
                        else -> 0.dp
                    }
                    val available = height - bottom - BoardGap * (if (bottom > 0.dp) 2 else 1)
                    val headerHeight = if (homeAppInfo != null) Dims.MinTouch else maxOf(72.dp, available * .4f)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (homeAppInfo == null) {
                            BoardClock(time, headerHeight, Modifier.weight(1f))
                        } else {
                            OneLineText(
                                homeApp?.boardLabel ?: "ウィジェット",
                                Modifier.weight(1f).padding(start = 16.dp).testTag("board_heading"),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        BoardEditButton { onEdit(false) }
                    }
                    BoardWidgets(time.toLocalDate(), state.weather, idle,
                        height = maxOf(if (idle) 216.dp else 116.dp, available - headerHeight),
                        layout = layout, onAdd = onEdit, time = time)
                    if (now != null) {
                        key(itemKey) {
                            BoardPlayer(now, state.position, actions, capabilities, video = true,
                                height = bottom, time = time, homeApp = homeApp)
                        }
                    } else if (app != null) {
                        BoardIdleApp(app, actions.onLaunch)
                    }
                }
            }
        }
    }
}
