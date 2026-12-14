package com.gt8d.launcher.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import com.gt8d.launcher.weather.WeatherState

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

private class IdleGrid(val weather: WeatherState, val app: AppInfo?) {
    val exit = Animatable(0f)
}

@Composable
private fun exitingGrid(layout: BoardLayout, idle: Boolean, weather: WeatherState, app: AppInfo?): IdleGrid? {
    if (!layout.hasLowerRow) return null
    var lastGrid by remember(layout) { mutableStateOf<IdleGrid?>(null) }
    if (idle) {
        // 下段だけで使う天気は再生開始時に購読が終わる。直前に表示した内容で退場する。
        val grid = remember(weather, app) { IdleGrid(weather, app) }
        SideEffect { lastGrid = grid }
        return null
    }
    val grid = lastGrid ?: return null
    // 曲替わりでは続行し、待機に戻ったらこの効果ごと破棄する。
    LaunchedEffect(grid) {
        grid.exit.animateTo(1f, tween(140))
        lastGrid = null
    }
    return grid
}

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
    lyricsDeferred: Boolean = false,
    displayMode: BoardDisplayMode? = null,
    widgetWeather: @Composable () -> WeatherState = { state.weather },
) {
    // 左ドックのために親が RTL でも、前後・シーク・日付の並びは変えない。
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val frame = modifier.fillMaxSize().background(BoardBackground).testTag("music_board")
        // ホームは左側に時計と天気がある。右側は再生専用で、戻る操作も親に任せる。
        if (homeAppInfo != null) {
            val now = state.now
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
                                lyricsDeferred = lyricsDeferred,
                                homeApp = homeAppInfo(now.pkg),
                            )
                        }
                    }
                }
            }
            return@CompositionLocalProvider
        }

        // 表示対象が確定した画面だけで判定する。別アプリ・動画・待機では初回から通常表示。
        val mode = displayMode ?: remember { BoardDisplayMode() }
        val musicPackage = if (video) null else state.now?.pkg
        val expanded = musicPackage != null && mode.expandedPackage == musicPackage
        if (!expanded && mode.expandedPackage != null) {
            SideEffect { mode.collapse() }
        }
        BackHandler(enabled = expanded) { mode.collapse() }
        // 退場中も購読の要否は再生状態で決め、下段には待機中の値を残す。
        val idle = state.now == null
        val weather = if (!expanded && layout.needsWeatherFor(idle)) widgetWeather() else state.weather
        val exiting = exitingGrid(layout, idle, weather, state.idleApp)
        val now = if (exiting == null) state.now else null
        val music = now != null && !video
        val time by rememberMinuteTime()
        BoxWithConstraints(frame) {
            val height = maxHeight
            // 退場中は待機時のスクロール位置を保ち、再生画面で先頭に戻す。
            val scrollKey = if (now == null) null else itemKey
            val scroll = key(scrollKey, now == null, music, expanded) { rememberScrollState() }
            // 待機と動画の横長カレンダーは文字拡大時も月表示を保つ。
            val monthHeight = if (!music && layout.wide && layout.single == BoardWidget.Calendar) {
                216.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            } else null
            // 小さなウィンドウや大きな文字でも操作領域は縮めない。
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = exiting == null),
                verticalArrangement = if (now == null) Arrangement.SpaceBetween else Arrangement.spacedBy(BoardGap),
            ) {
                if (now != null) {
                    val playerHeight = when {
                        expanded -> height
                        monthHeight != null -> maxOf(304.dp, height - monthHeight - BoardGap)
                        else -> maxOf(336.dp, height * .68f)
                    }
                    key(itemKey, video) {
                        BoardPlayer(
                            now = now, position = state.position, actions = actions,
                            controls = capabilities, video = video, height = playerHeight, time = time,
                            expanded = expanded, onExpand = { mode.toggle(now.pkg) },
                            lyrics = state.lyrics, lyricsEnabled = state.lyricsEnabled,
                            lyricsDeferred = lyricsDeferred,
                            onEdit = { onEdit(false) },
                        )
                    }
                    if (!expanded) {
                        CompositionLocalProvider(LocalVideoBoard provides video) {
                            BoardWidgets(time.toLocalDate(), weather, idle = false,
                                height = monthHeight ?: maxOf(116.dp, height - playerHeight - BoardGap),
                                layout = layout, onAdd = onEdit, time = time)
                        }
                    }
                } else {
                    val app = (if (exiting != null) exiting.app else state.idleApp)?.takeIf { it.installed }
                    val bottom = if (app != null) Dims.MinTouch else 0.dp
                    // 通常音楽の BoardPlayer と同じ時計幅にする。拡大ボタンの場所は空けておく。
                    val headerTop = 8.dp
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, top = headerTop, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BoardClock(time, Dims.MinTouch, Modifier.weight(1f), compact = true)
                        BoardEditButton { onEdit(false) }
                        Spacer(Modifier.width(Dims.MinTouch))
                    }
                    val available = height - headerTop - Dims.MinTouch - bottom - BoardGap * 2
                    val lower = if (layout.hasLowerRow) layout.lowerRow else null
                    val hasWeather = if (layout.wide) layout.single == BoardWidget.Weather
                        else layout.left == BoardWidget.Weather || layout.right == BoardWidget.Weather
                    val tileHeight = when {
                        lower != null -> ((available - BoardGap) / 2).coerceIn(116.dp, 176.dp)
                        monthHeight != null -> monthHeight
                        hasWeather -> available.coerceIn(116.dp, 216.dp)
                        else -> available.coerceIn(116.dp, 176.dp)
                    }
                    // 文字が折り返す場合はカードの実測高を優先し、余白だけを上下に等分する。
                    Box(Modifier.padding(vertical = BoardGap)) {
                        BoardWidgets(time.toLocalDate(), exiting?.weather ?: weather, idle = true, height = tileHeight,
                            layout = layout, onAdd = onEdit, time = time, lowerRow = lower,
                            lowerExit = exiting?.exit?.asState())
                    }
                    if (app != null) {
                        BoardIdleApp(app, if (exiting == null) actions.onLaunch else null)
                    } else {
                        // 下端行がなくても SpaceBetween で時計より下の中央に置く。
                        Spacer(Modifier.height(0.dp))
                    }
                }
            }
        }
    }
}
