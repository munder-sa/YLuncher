package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricLine
import com.gt8d.launcher.media.lyrics.LyricsIdentity
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.ui.home.LocalLyricsDetailSemantics
import com.gt8d.launcher.ui.layout.ClockLayoutObserver
import com.gt8d.launcher.ui.layout.LocalClockLayoutObserver
import com.gt8d.launcher.ui.layout.textLayout
import com.gt8d.launcher.ui.theme.LauncherTheme
import com.gt8d.launcher.weather.CurrentWeather
import com.gt8d.launcher.weather.DailyWeather
import com.gt8d.launcher.weather.RainOutlook
import com.gt8d.launcher.weather.WeatherIcon
import com.gt8d.launcher.weather.WeatherState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode
import java.time.LocalDate

abstract class BoardComposeTest {
    @get:Rule val rule = createEmptyComposeRule()
    protected lateinit var controller: ActivityController<ComponentActivity>

    protected fun host(content: @Composable () -> Unit) {
        controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        controller.get().setContent { LauncherTheme { content() } }
        controller.visible()
        // 手動で起動した Activity の初回レイアウトで生じた変更を、最初のノード取得前に反映する。
        Snapshot.sendApplyNotifications()
        rule.mainClock.advanceTimeByFrame()
    }

    protected fun node(tag: String) = rule.onNodeWithTag(tag)
    protected fun bounds(tag: String) = node(tag).fetchSemanticsNode().boundsInRoot
    protected val inLowerRow = hasAnyAncestor(hasTestTag("board_lower_row"))

    // 中心は変更前の等間隔配置での外枠からの距離。丸めの許容幅は密度にかかわらず1px。
    protected fun checkTransport(
        width: Dp, height: Dp, sideCenter: Dp, label: String,
        previous: Boolean = true, next: Boolean = true,
    ) = with(rule.density) {
        val frame = bounds("music_board")
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        val play = node("board_play").assertIsDisplayed().assertHasClickAction().assert(button)
            .assertContentDescriptionEquals(label).fetchSemanticsNode().boundsInRoot
        assertEquals(width.toPx(), play.width, 1f)
        assertEquals(height.toPx(), play.height, 1f)
        assertEquals(frame.center.x, play.center.x, 1f)
        val icon = rule.onNodeWithContentDescription(label, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertEquals(height.toPx() * .65f, icon.width, 1f)
        assertEquals(height.toPx() * .65f, icon.height, 1f)
        assertEquals(play.center.x, icon.center.x, 1f)
        assertEquals(play.center.y, icon.center.y, 1f)

        fun side(tag: String, name: String, present: Boolean, center: Float) {
            if (!present) {
                node(tag).assertDoesNotExist()
                rule.onNodeWithContentDescription(name, useUnmergedTree = true).assertDoesNotExist()
                return
            }
            val rect = node(tag).assertIsDisplayed().assertHasClickAction().assert(button)
                .assertContentDescriptionEquals(name).fetchSemanticsNode().boundsInRoot
            assertEquals(72.dp.toPx(), rect.width, 1f)
            assertEquals(72.dp.toPx(), rect.height, 1f)
            assertEquals(center, rect.center.x, 1f)
            assertEquals(play.center.y, rect.center.y, 1f)
            assertTrue(rect.right < play.left || rect.left > play.right)
        }
        side("board_prev", "前へ", previous, frame.left + sideCenter.toPx())
        side("board_next", "次へ", next, frame.right - sideCenter.toPx())
    }

    protected fun SemanticsNodeInteraction.checkInside(frame: DpRect): DpRect {
        val rect = assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("$rect / $frame", rect.left >= frame.left && rect.right <= frame.right)
        assertTrue("$rect / $frame", rect.top >= frame.top && rect.bottom <= frame.bottom)
        return rect
    }

    protected fun SemanticsNodeInteraction.checkTextInside(label: String, frame: DpRect): DpRect {
        val rect = assertTextEquals(label).checkInside(frame)
        val result = textLayout()
        assertEquals(label, 1, result.lineCount)
        assertFalse(label, result.hasVisualOverflow)
        return rect
    }

    protected fun checkWeatherTile(
        iconName: String, degrees: String?, humidity: String?, showCredit: Boolean, lower: Boolean = false,
    ) {
        // 上下段に同じ天気を置けるので、アイコン・数値・出典を同じ枠に限定する。
        val tile = hasTestTag("board_weather") and (if (lower) inLowerRow else !inLowerRow)
        val frame = rule.onNode(tile).assertIsDisplayed().getUnclippedBoundsInRoot()
        val inside = hasAnyAncestor(tile)
        fun child(matcher: SemanticsMatcher) = rule.onNode(inside and matcher)
        fun reading(name: String, value: String?): DpRect {
            val description = name + (value ?: "不明")
            return child(hasContentDescription(description)).assertContentDescriptionEquals(description)
                .checkTextInside(value ?: "—", frame)
        }
        val icon = child(hasTestTag("board_weather_icon")).assertContentDescriptionEquals(iconName).checkInside(frame)
        val drop = child(hasTestTag("board_humidity_icon"))
            .assert(!SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)).checkInside(frame)
        val temperature = reading("気温", degrees)
        val percent = reading("湿度", humidity)
        assertEquals(icon.left, drop.left)
        assertEquals(icon.right, drop.right)
        assertEquals(temperature.left, percent.left)
        assertTrue(icon.right <= temperature.left)
        assertTrue(maxOf(icon.bottom, temperature.bottom) <= minOf(drop.top, percent.top))
        with(rule.density) {
            fun centerY(rect: DpRect) = ((rect.top + rect.bottom) / 2).toPx()
            assertEquals(centerY(icon), centerY(temperature), 1f)
            assertEquals(centerY(drop), centerY(percent), 1f)
            val right = maxOf(temperature.right, percent.right)
            assertEquals(((frame.left + frame.right) / 2).toPx(), ((icon.left + right) / 2).toPx(), 1f)
            if (!showCredit) {
                val top = minOf(icon.top, temperature.top)
                val bottom = maxOf(drop.bottom, percent.bottom)
                assertEquals(centerY(frame), ((top + bottom) / 2).toPx(), 1f)
            }
        }
        // 数値と必要な出典以外に天気名、湿度ラベル、降雨要約などの文字を出さない。
        rule.onAllNodes(inside and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .assertCountEquals(if (showCredit) 3 else 2)
        child(hasTestTag("board_rain")).assertDoesNotExist()
        child(hasText(YAHOO_CREDIT)).assertDoesNotExist()
        val credit = child(hasText(WEATHER_CREDIT))
        if (showCredit) {
            val rect = credit.checkTextInside(WEATHER_CREDIT, frame)
            assertTrue(maxOf(drop.bottom, percent.bottom) <= rect.top)
        } else {
            credit.assertDoesNotExist()
        }
    }

    @After fun cleanup() {
        if (::controller.isInitialized) controller.pause().stop().destroy()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class MusicBoardTest : BoardComposeTest() {
    private val song = NowPlaying(
        Defaults.PKG_APPLE_MUSIC, "曲名", "歌手", null, 120_000L, playing = true,
        hasFavorite = true, metaTitle = "曲名",
    )
    private val position = mutableLongStateOf(30_000L)
    private var state by mutableStateOf(PanelState(
        now = song, idleApp = null, position = { position.longValue },
        panelApps = emptyList(), dockApps = emptyList(), dockStatus = DockStatus(false, false),
        showCar = false, needsPermission = false,
    ))
    private var video by mutableStateOf(false)
    private var layout by mutableStateOf(BoardLayout())
    private var itemKey by mutableStateOf(Any())
    private var controls by mutableStateOf(BoardControls(
        play = true, pause = true, previous = true, next = true, seek = true,
    ))
    private val media = mutableListOf<MediaAction>()
    private val seeks = mutableListOf<Long>()
    private val launches = mutableListOf<String>()
    private var actions by mutableStateOf(PanelActions(
        onMediaAction = { media += it }, onSeek = { seeks += it }, onLaunch = { launches += it },
        onAdd = {}, onHome = {}, onCar = {}, onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {},
        onToggleLyrics = { state = state.copy(lyricsEnabled = !state.lyricsEnabled) },
    ))
    private var clockMeasures = 0
    private val observer = ClockLayoutObserver { _, _ -> clockMeasures++ }

    private fun board(width: Int = 405, height: Int = 545, direction: LayoutDirection = LayoutDirection.Ltr) {
        host {
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalClockLayoutObserver provides observer,
                LocalLyricsDetailSemantics provides true,
            ) {
                MusicBoard(state, actions, video, controls, itemKey, Modifier.size(width.dp, height.dp),
                    layout = layout)
            }
        }
    }

    // Robolectric でテストから直接変更した状態も、次の idle 判定までに Compose に通知する。
    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    private fun touch(tag: String) = node(tag).assertIsDisplayed()
        .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)

    private fun checkCenteredTile(tag: String, height: Dp, bottom: Dp) {
        val top = node("board_clock").getUnclippedBoundsInRoot().bottom
        val tile = node(tag).assertIsDisplayed().assertHeightIsEqualTo(height).getUnclippedBoundsInRoot()
        with(rule.density) {
            // 余白が奇数ピクセルなら上側に1px多く配分する。
            val space = bottom.roundToPx() - top.roundToPx() - height.roundToPx()
            val above = tile.top.roundToPx() - top.roundToPx()
            val below = bottom.roundToPx() - tile.bottom.roundToPx()
            assertEquals((space + 1) / 2, above)
            assertEquals(space / 2, below)
            assertTrue(above >= 8.dp.roundToPx())
            assertTrue(below >= 8.dp.roundToPx())
        }
    }

    private fun checkCompactDate() {
        val labels = node("board_date").onChildren()
        labels.assertCountEquals(3)
        for ((index, size) in listOf(20.sp, 52.sp, 20.sp).withIndex()) {
            assertEquals(size, labels[index].assertIsDisplayed().textLayout().layoutInput.style.fontSize)
        }
    }

    private data class PlaybackBounds(val player: DpRect, val weather: DpRect, val date: DpRect)

    private fun checkPlayerAndTiles(playerTag: String, frame: DpRect): PlaybackBounds {
        val player = node(playerTag).checkInside(frame)
        val weather = node("board_weather").checkInside(frame)
        val date = node("board_date").checkInside(frame)
        assertEquals(frame.top, player.top)
        assertEquals(frame.left, player.left)
        assertEquals(frame.right, player.right)
        assertEquals(player.bottom + 8.dp, weather.top)
        assertEquals(weather.top, date.top)
        assertEquals(player.left, weather.left)
        assertEquals(weather.right + 8.dp, date.left)
        assertEquals(player.right, date.right)
        assertEquals(frame.bottom, weather.bottom)
        assertEquals(frame.bottom, date.bottom)
        return PlaybackBounds(player, weather, date)
    }

    @Test fun idleAndVideoKeepOneTouchRowAboveWidgets() {
        state = state.copy(now = null)
        board()
        val frame = node("music_board").getUnclippedBoundsInRoot()
        fun checkHeaderAndDate() {
            val clock = node("board_clock").assertIsDisplayed().assertHeightIsEqualTo(72.dp)
                .getUnclippedBoundsInRoot()
            val edit = touch("board_edit").assertHeightIsEqualTo(72.dp).getUnclippedBoundsInRoot()
            assertEquals(frame.top + 8.dp, clock.top)
            assertEquals(frame.left + 16.dp, clock.left)
            assertEquals(frame.right - 16.dp - 144.dp, clock.right)
            assertEquals(clock.top, edit.top)
            assertTrue(clock.right <= edit.left)
            assertTrue(bounds("board_weather").right < bounds("board_date").left)
            checkCompactDate()
        }
        checkHeaderAndDate()
        for (tag in listOf("board_weather", "board_date")) {
            checkCenteredTile(tag, 216.dp, frame.bottom)
        }
        update {
            video = true
            state = state.copy(now = song)
        }
        checkHeaderAndDate()
        val player = checkPlayerAndTiles("board_video", frame).player
        node("board_video").assertHeightIsEqualTo(545.dp * .68f)
        for (tag in listOf("board_clock", "board_edit")) {
            rule.onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag("board_video"))).checkInside(player)
        }
    }

    private fun gridBoard(
        width: Int = 390,
        height: Int = 550,
        direction: LayoutDirection = LayoutDirection.Ltr,
        scale: () -> Float = { 1f },
        onEdit: (Boolean) -> Unit = {},
        onEditLower: (Boolean) -> Unit = {},
    ) {
        host {
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalDensity provides Density(LocalDensity.current.density, scale()),
                LocalEditLowerSlot provides onEditLower,
            ) {
                MusicBoard(state, actions, video, controls, itemKey, Modifier.size(width.dp, height.dp),
                    layout = layout, onEdit = onEdit)
            }
        }
    }

    private fun checkClockAcrossPlayback(width: Int, direction: LayoutDirection, scale: Float) {
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast)
        gridBoard(width = width, direction = direction, scale = { scale })
        node("board_music").assertIsDisplayed()
        val frame = node("music_board").getUnclippedBoundsInRoot()
        val slot = node("board_clock").assertHeightIsEqualTo(72.dp)
            .assertWidthIsEqualTo(width.dp - 32.dp - 144.dp).getUnclippedBoundsInRoot()
        val edit = touch("board_edit").getUnclippedBoundsInRoot()
        val text = node("clock").assertIsDisplayed().getUnclippedBoundsInRoot()
        val font = node("clock").textLayout().layoutInput.style.fontSize
        assertEquals(frame.left + 16.dp, text.left)
        assertEquals(frame.top + 8.dp, slot.top)
        assertEquals(slot.right, edit.left)
        assertEquals(slot.top, edit.top)
        assertEquals(frame.right - 16.dp - 72.dp, edit.right)
        fun checkPosition() {
            assertEquals(slot, node("board_clock").assertIsDisplayed().getUnclippedBoundsInRoot())
            assertEquals(edit, touch("board_edit").getUnclippedBoundsInRoot())
            assertEquals(text, node("clock").assertIsDisplayed().getUnclippedBoundsInRoot())
            val result = node("clock").textLayout()
            assertEquals(font, result.layoutInput.style.fontSize)
            assertEquals(1, result.lineCount)
            assertFalse(result.hasVisualOverflow)
        }
        update { state = state.copy(now = null) }
        node("board_expand").assertDoesNotExist()
        checkPosition()
        update {
            video = true
            state = state.copy(now = song)
        }
        node("board_video").assertIsDisplayed()
        node("board_expand").assertDoesNotExist()
        checkPosition()
        update { video = false }
        touch("board_expand")
        checkPosition()
    }

    @Test fun narrowClockAndEditStayAtMusicCoordinatesWithLargeText() {
        checkClockAcrossPlayback(320, LayoutDirection.Rtl, 1.3f)
    }

    @Test fun clockAndEditStayAtMusicCoordinatesOnStandardBoard() {
        checkClockAcrossPlayback(405, LayoutDirection.Ltr, 1f)
    }

    @Test fun idleGridCentersEqualRowsBetweenClockAndOpenWithoutScrolling() {
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true),
            weather = WeatherState(CurrentWeather(WeatherIcon.THUNDERSTORM_WITH_HAIL, -12.0, 100),
                RainOutlook.StopsIn(60, List(5) { 1.0 } + 0.0)))
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast)
        gridBoard(direction = LayoutDirection.Rtl)
        val frame = node("music_board").getUnclippedBoundsInRoot()
        val clock = node("board_clock").assertIsDisplayed().getUnclippedBoundsInRoot()
        val open = touch("board_idle_open").assertHeightIsEqualTo(72.dp).getUnclippedBoundsInRoot()
        assertEquals(frame.top + 8.dp, clock.top)
        assertEquals(frame.bottom, open.bottom)
        fun tile(tag: String) = node(tag).assertIsDisplayed().assertHeightIsEqualTo(176.dp)
            .assertWidthIsEqualTo(191.dp).getUnclippedBoundsInRoot()
        val weather = tile("board_weather")
        val date = tile("board_date")
        val forecast = tile("board_forecast")
        val add = tile("board_add_right")
        val lower = node("board_lower_row").assertWidthIsEqualTo(390.dp)
            .assertHeightIsEqualTo(176.dp).getUnclippedBoundsInRoot()
        assertEquals(weather.top, date.top)
        assertEquals(weather.right + 8.dp, date.left)
        assertEquals(weather.bottom + 8.dp, lower.top)
        assertEquals(lower.top, forecast.top)
        assertEquals(lower.top, add.top)
        assertEquals(weather.left, forecast.left)
        assertEquals(date.left, add.left)
        assertEquals(19.dp, weather.top - clock.bottom)
        assertEquals(19.dp, open.top - lower.bottom)
        checkWeatherTile("ひょうを伴う雷雨", "-12℃", "100%", showCredit = false)
        checkLowerForecast("あと60分でやむ")
        touch("board_idle_open").performClick()
        assertEquals(listOf("music"), launches)

        update { state = state.copy(now = song) }
        node("board_music").assertIsDisplayed()
        node("board_lower_row").assertDoesNotExist()
        node("board_forecast").assertDoesNotExist()
        checkWeatherTile("ひょうを伴う雷雨", "-12℃", "100%", showCredit = true)
        rule.onNodeWithText(YAHOO_CREDIT).assertDoesNotExist()
    }

    private fun checkLowerForecast(summary: String, wide: Boolean = false) {
        val tile = inLowerRow and hasTestTag("board_forecast")
        val frame = rule.onNode(tile).assertIsDisplayed().getUnclippedBoundsInRoot()
        val inside = hasAnyAncestor(tile)
        rule.onNode(inside and hasTestTag("board_forecast_summary")).checkTextInside(summary, frame)
        val meteo = rule.onNode(inside and hasText(WEATHER_CREDIT)).checkTextInside(WEATHER_CREDIT, frame)
        val yahoo = rule.onNode(inside and hasText(YAHOO_CREDIT)).checkTextInside(YAHOO_CREDIT, frame)
        if (wide) {
            assertEquals(meteo.top, yahoo.top)
            assertTrue(meteo.right < yahoo.left)
            for (m in 10..60 step 10) {
                rule.onNode(inside and hasTestTag("board_forecast_bar_$m")).checkInside(frame)
                val tick = "+${m}分"
                rule.onNode(inside and hasText(tick)).checkTextInside(tick, frame)
            }
        }
    }

    private fun checkWideLowerTile(tag: String) {
        val frame = node("music_board").getUnclippedBoundsInRoot()
        val clock = node("board_clock").assertIsDisplayed().assertHeightIsEqualTo(72.dp).getUnclippedBoundsInRoot()
        val open = touch("board_idle_open").assertHeightIsEqualTo(72.dp).getUnclippedBoundsInRoot()
        fun upper(name: String) = rule.onNode(hasTestTag(name) and !inLowerRow).assertIsDisplayed()
            .assertWidthIsEqualTo(191.dp).assertHeightIsEqualTo(176.dp).getUnclippedBoundsInRoot()
        val left = upper("board_weather")
        val right = upper("board_date")
        val lower = node("board_lower_row").assertIsDisplayed().assertWidthIsEqualTo(390.dp)
            .assertHeightIsEqualTo(176.dp).getUnclippedBoundsInRoot()
        assertEquals(frame.top + 8.dp, clock.top)
        assertEquals(clock.bottom + 19.dp, left.top)
        assertEquals(left.top, right.top)
        assertEquals(frame.left, left.left)
        assertEquals(left.right + 8.dp, right.left)
        assertEquals(frame.right, right.right)
        assertEquals(left.bottom + 8.dp, lower.top)
        assertEquals(left.left, lower.left)
        assertEquals(right.right, lower.right)
        assertEquals(lower.bottom + 19.dp, open.top)
        assertEquals(frame.bottom, open.bottom)
        node("board_lower_row").onChildren().assertCountEquals(1)
        assertEquals(lower, rule.onNode(inLowerRow and hasTestTag(tag)).assertIsDisplayed().getUnclippedBoundsInRoot())
    }

    @Test fun wideLowerCalendarAndRainFillTheRowWithoutShowingSavedSplitTiles() {
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true),
            weather = WeatherState(rain = RainOutlook.AllHour(List(6) { it + 1.0 })))
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast, lowerRight = BoardWidget.Weather,
            lowerWide = true, lowerSingle = BoardWidget.Calendar)
        gridBoard(direction = LayoutDirection.Rtl)
        checkWideLowerTile("board_date")
        rule.onNode(inLowerRow and hasTestTag("board_week")).assertIsDisplayed()
        rule.onNode(inLowerRow and isSelected()).assertIsDisplayed()
        node("board_month").assertDoesNotExist()
        node("board_forecast").assertDoesNotExist()
        rule.onNode(inLowerRow and hasTestTag("board_weather")).assertDoesNotExist()

        update { layout = layout.copy(lowerSingle = BoardWidget.Rain) }
        checkWideLowerTile("board_rain_tile")
        rule.onNode(inLowerRow and hasText("mm/h")).assertIsDisplayed()
        for (i in 1..6) {
            val bar = node("board_rain_bar_${i * 10}").assertIsDisplayed().getUnclippedBoundsInRoot()
            val amount = rule.onNode(inLowerRow and hasText("$i.0")).assertIsDisplayed().getUnclippedBoundsInRoot()
            val tick = rule.onNode(inLowerRow and hasText("+${i * 10}分")).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(amount.bottom <= bar.top && bar.bottom <= tick.top)
        }
        update { layout = layout.copy(lowerWide = false) }
        node("board_rain_tile").assertDoesNotExist()
        node("board_forecast").assertWidthIsEqualTo(191.dp)
        rule.onNode(inLowerRow and hasTestTag("board_weather")).assertWidthIsEqualTo(191.dp)
    }

    @Test fun wideLowerForecastShowsOneDailyIconAndRainWhileWeatherShowsCurrentConditions() {
        val today = LocalDate.now()
        // 初回描画までに日付をまたいでも、先頭の昨日や現況とは別の予報を選ぶ。
        val daily = listOf(
            DailyWeather(today.minusDays(1), WeatherIcon.RAIN),
            DailyWeather(today, WeatherIcon.SNOW),
            DailyWeather(today.plusDays(1), WeatherIcon.SNOW),
        )
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true),
            weather = WeatherState(CurrentWeather(WeatherIcon.CLEAR_DAY, 23.0, 50, daily),
                RainOutlook.AllHour(List(6) { 1.0 })))
        layout = BoardLayout(lowerWide = true, lowerSingle = BoardWidget.Forecast)
        gridBoard()
        checkWideLowerTile("board_forecast")
        checkWeatherTile("晴れ", "23℃", "50%", showCredit = false)
        rule.onAllNodes(inLowerRow and hasContentDescription("今日の天気", substring = true)).assertCountEquals(1)
        node("board_forecast_icon").assertIsDisplayed().assertContentDescriptionEquals("今日の天気、雪")
        checkLowerForecast("1時間以上雨", wide = true)
        rule.onNode(inLowerRow and hasText("23℃")).assertDoesNotExist()
        update { layout = layout.copy(lowerSingle = BoardWidget.Weather) }
        checkWideLowerTile("board_weather")
        node("board_forecast_icon").assertDoesNotExist()
        checkWeatherTile("晴れ", "23℃", "50%", showCredit = true)
        checkWeatherTile("晴れ", "23℃", "50%", showCredit = true, lower = true)
        rule.onNode(inLowerRow and hasTestTag("board_rain")).assertDoesNotExist()
    }

    @Test fun narrowWideLowerRainKeepsTicksAndOpenReachableWithLargeTextAndMissingData() {
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true))
        layout = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Empty,
            lowerWide = true, lowerSingle = BoardWidget.Rain)
        gridBoard(width = 320, height = 116, scale = { 1.3f })
        val rain = node("board_rain_tile").assertWidthIsEqualTo(320.dp)
            .assertHeightIsAtLeast(116.dp).getUnclippedBoundsInRoot()
        val date = node("board_date").assertWidthIsEqualTo(156.dp)
            .assertHeightIsEqualTo(rain.height).getUnclippedBoundsInRoot()
        assertEquals(date.bottom + 8.dp, rain.top)
        assertEquals(rain.bottom + 8.dp, node("board_idle_open").getUnclippedBoundsInRoot().top)
        node("board_rain_graph").assertContentDescriptionEquals("降雨強度のデータなし")
        node("board_rain").performScrollTo().assertIsDisplayed().assertTextEquals("雨予報不明")
        for (m in 10..60 step 10) {
            val tick = rule.onNodeWithText("+${m}分").performScrollTo().assertIsDisplayed()
            assertFalse(tick.textLayout().hasVisualOverflow)
        }
        rule.onNodeWithText(YAHOO_CREDIT).performScrollTo().assertIsDisplayed()
        node("board_idle_open").performScrollTo()
        touch("board_idle_open").performClick()
        assertEquals(listOf("music"), launches)
    }

    @Test fun lowerWideEmptyHidesSavedSlotsAndWideRainSlidesOutForMusicAndVideo() {
        state = state.copy(now = null)
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast, lowerRight = BoardWidget.Calendar,
            lowerWide = true, lowerSingle = BoardWidget.Empty)
        gridBoard()
        node("board_lower_row").assertDoesNotExist()
        node("board_forecast").assertDoesNotExist()
        node("board_weather").assertHeightIsEqualTo(216.dp)
        update { layout = layout.copy(lowerSingle = BoardWidget.Rain) }
        val lower = bounds("board_lower_row")
        assertEquals(lower, bounds("board_rain_tile"))
        rule.mainClock.autoAdvance = false
        try {
            for (isVideo in listOf(false, true)) {
                val player = if (isVideo) "board_video" else "board_music"
                update {
                    video = isVideo
                    itemKey = Any()
                    state = state.copy(now = song)
                }
                rule.mainClock.advanceTimeBy(80)
                val moving = bounds("board_lower_row")
                assertTrue(moving.top > lower.top && moving.top < lower.bottom)
                assertEquals(lower.bottom, moving.bottom, 1f)
                node(player).assertDoesNotExist()
                rule.mainClock.advanceTimeBy(128)
                node(player).assertIsDisplayed()
                node("board_lower_row").assertDoesNotExist()
                node("board_rain_tile").assertDoesNotExist()
                update { state = state.copy(now = null) }
                rule.mainClock.advanceTimeByFrame()
                node(player).assertDoesNotExist()
                assertEquals(lower, bounds("board_rain_tile"))
                rule.onNode(inLowerRow and hasText("+60分")).assertIsDisplayed()
            }
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun lowerRowSlidesWithinItsSlotBeforeShowingLatestPlaybackAndReturnsImmediately() {
        val idle = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true),
            weather = WeatherState(CurrentWeather(WeatherIcon.CLEAR_DAY, 23.0, 50)))
        state = idle
        layout = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Empty,
            lowerRight = BoardWidget.Weather)
        val edits = mutableListOf<Boolean>()
        gridBoard(onEditLower = { edits += it })
        val clock = bounds("board_clock")
        val upper = bounds("board_date")
        val lower = bounds("board_lower_row")
        val open = bounds("board_idle_open")
        rule.mainClock.autoAdvance = false
        try {
            update {
                itemKey = Any()
                state = state.copy(now = song.copy(playing = false), idleApp = null, weather = WeatherState())
            }
            rule.mainClock.advanceTimeBy(80)
            val moving = bounds("board_lower_row")
            assertTrue(moving.top > lower.top && moving.top < lower.bottom)
            assertEquals(lower.bottom, moving.bottom, 1f)
            assertEquals(clock, bounds("board_clock"))
            assertEquals(upper, bounds("board_date"))
            assertEquals(open, bounds("board_idle_open"))
            rule.onNodeWithText("23℃").assertExists()
            node("board_music").assertDoesNotExist()
            node("board_add_left").assertIsNotEnabled().performTouchInput { click(center) }
            node("board_idle_open").assertIsNotEnabled().performTouchInput { click(center) }
            assertTrue(edits.isEmpty())
            assertTrue(launches.isEmpty())

            update {
                itemKey = Any()
                state = state.copy(now = song.copy(title = "次の曲"))
            }
            rule.mainClock.advanceTimeBy(128)
            node("board_lower_row").assertDoesNotExist()
            node("board_idle_open").assertDoesNotExist()
            node("board_music").assertIsDisplayed()
            node("board_title").assertTextEquals("次の曲")
            assertEquals(clock, bounds("board_clock"))

            update { state = idle }
            rule.mainClock.advanceTimeByFrame()
            node("board_music").assertDoesNotExist()
            assertEquals(lower, bounds("board_lower_row"))
            node("board_add_left").assertIsEnabled()
            node("board_idle_open").assertIsEnabled()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun scrolledLowerRowReturnsImmediatelyWhenVideoDisappearsDuringExit() {
        state = state.copy(now = null)
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast)
        gridBoard(height = 240)
        node("board_lower_row").performScrollTo().assertIsDisplayed()
        val lower = bounds("board_lower_row")
        rule.mainClock.autoAdvance = false
        try {
            update {
                itemKey = Any()
                video = true
                state = state.copy(now = song)
            }
            rule.mainClock.advanceTimeBy(80)
            assertTrue(bounds("board_lower_row").top > lower.top)
            assertEquals(lower.bottom, bounds("board_lower_row").bottom, 1f)
            node("board_video").assertDoesNotExist()
            update { state = state.copy(now = null) }
            rule.mainClock.advanceTimeByFrame()
            assertEquals(lower, bounds("board_lower_row"))
            rule.mainClock.advanceTimeBy(192)
            assertEquals(lower, bounds("board_lower_row"))
            node("board_video").assertDoesNotExist()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun initialPlaybackAndSwitchToVideoDoNotWaitForLowerRow() {
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast)
        rule.mainClock.autoAdvance = false
        try {
            gridBoard()
            node("board_music").assertIsDisplayed()
            node("board_lower_row").assertDoesNotExist()
            update { video = true }
            rule.mainClock.advanceTimeByFrame()
            node("board_video").assertIsDisplayed()
            node("board_lower_row").assertDoesNotExist()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun lowerWeatherAndAddReturnAfterMusicPauseAndVideo() {
        state = state.copy(now = null)
        val saved = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Empty,
            lowerRight = BoardWidget.Weather)
        layout = saved
        val upperEdits = mutableListOf<Boolean>()
        val lowerEdits = mutableListOf<Boolean>()
        gridBoard(onEdit = { upperEdits += it }, onEditLower = { lowerEdits += it })
        fun checkLower() {
            assertEquals(saved, layout)
            assertFalse(layout.needsWeather)
            assertTrue(layout.needsWeatherFor(idle = true))
            node("board_lower_row").assertIsDisplayed()
            node("board_weather").assertIsDisplayed()
            rule.onNodeWithContentDescription("湿度不明").assertIsDisplayed()
            touch("board_add_left").performClick()
        }
        fun checkPlayback(player: String) {
            assertFalse(layout.needsWeatherFor(idle = false))
            node(player).assertIsDisplayed()
            node("board_date").assertIsDisplayed()
            node("board_lower_row").assertDoesNotExist()
            node("board_weather").assertDoesNotExist()
            node("board_add_left").assertDoesNotExist()
        }
        checkLower()
        touch("board_add_right").performClick()
        update { state = state.copy(now = song) }
        checkPlayback("board_music")
        update { state = state.copy(now = song.copy(playing = false)) }
        checkPlayback("board_music")
        touch("board_play").assertContentDescriptionEquals("再生")
        update { video = true }
        checkPlayback("board_video")
        update { state = state.copy(now = null) }
        checkLower()
        update { layout = saved.copy(lowerLeft = BoardWidget.Calendar, lowerRight = BoardWidget.Empty) }
        rule.onAllNodesWithTag("board_date").assertCountEquals(2)
        rule.onNode(hasTestTag("board_add_right") and hasAnyAncestor(hasTestTag("board_lower_row")))
            .assertHeightIsAtLeast(72.dp).assertWidthIsAtLeast(72.dp).performClick()
        assertEquals(listOf(true), upperEdits)
        assertEquals(listOf(false, false, true), lowerEdits)
        update { layout = saved.copy(wide = true, single = BoardWidget.Calendar) }
        assertFalse(layout.needsWeatherFor(idle = true))
        node("board_lower_row").assertDoesNotExist()
        node("board_weather").assertDoesNotExist()
        node("board_month").assertIsDisplayed()
        update { layout = BoardLayout() }
        node("board_lower_row").assertDoesNotExist()
        node("board_weather").assertHeightIsEqualTo(216.dp)
    }

    @Test fun bindingSubscribesOnlyWhileLowerWeatherIsVisible() {
        AppGraph.init(ApplicationProvider.getApplicationContext())
        val weather = AppGraph.weather
        val latest = weather.javaClass.getDeclaredField("latest").apply { isAccessible = true }
            .get(weather) as MutableStateFlow<*>
        fun binding(kind: BoardKind): BoardPanelBinding {
            val now = if (kind == BoardKind.None) null else song.copy(playing = false)
            return BoardPanelBinding(BoardPlaybackState(kind, now)) { _, _, _ -> false }
        }
        val playback = mutableStateOf<BoardPanelBinding?>(binding(BoardKind.None))
        layout = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Empty,
            lowerLeft = BoardWidget.Weather, single = BoardWidget.Calendar)
        host {
            CompositionLocalProvider(LocalEditLowerSlot provides {}) {
                BoundMusicBoard(state, actions, elapsedRealtime = { 0L }, layout = layout, playback = playback)
            }
        }
        fun checkSubscription(expected: Int) {
            rule.runOnIdle { assertEquals(expected, latest.subscriptionCount.value) }
        }
        checkSubscription(1)
        update { playback.value = binding(BoardKind.Music) }
        checkSubscription(0)
        update { playback.value = binding(BoardKind.Video) }
        checkSubscription(0)
        update { playback.value = binding(BoardKind.None) }
        checkSubscription(1)
        update { layout = layout.copy(wide = true) }
        checkSubscription(0)
        update { layout = layout.copy(single = BoardWidget.Forecast) }
        checkSubscription(1)
    }

    @Test fun expandedBindingKeepsWeatherStoppedAcrossTracksAndRestoresItOnBackAppSwitchAndIdle() {
        AppGraph.init(ApplicationProvider.getApplicationContext())
        val weather = AppGraph.weather
        fun field(name: String) = weather.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(weather)
        val subscriptions = (field("latest") as MutableStateFlow<*>).subscriptionCount
        val poller = field("poller") as Mutex
        val changes = mutableListOf<Int>()
        fun binding(now: NowPlaying?): BoardPanelBinding {
            val kind = if (now == null) BoardKind.None else BoardKind.Music
            return BoardPanelBinding(BoardPlaybackState(kind, now, displayItemKey = now?.title)) { _, _, _ -> false }
        }
        val playback = mutableStateOf<BoardPanelBinding?>(binding(song))
        host {
            // 最終的な購読数だけでは、曲送りの途中で一瞬だけ購読した場合を見逃す。
            LaunchedEffect(subscriptions) { subscriptions.collect { changes += it } }
            BoundMusicBoard(state, actions, elapsedRealtime = { 0L }, playback = playback)
        }
        fun checkWeather(visible: Boolean) {
            if (visible) node("board_weather").assertIsDisplayed() else node("board_weather").assertDoesNotExist()
            rule.runOnIdle { assertEquals(if (visible) 1 else 0, subscriptions.value) }
            // whileVisible は IO 上で取得ループを実行している間だけロックを保持する。
            rule.waitUntil(5000L) { poller.isLocked == visible }
        }
        fun expand() {
            touch("board_expand").performClick()
            checkExpandedMusic()
            checkWeather(false)
        }
        checkWeather(true)
        rule.runOnIdle { changes.clear() }
        update { playback.value = binding(song.copy(positionMs = 1000L)) }
        checkWeather(true)
        expand()
        update { playback.value = binding(song.copy(playing = false, positionMs = 2000L)) }
        checkExpandedMusic()
        val next = song.copy(title = "次の曲", metaTitle = "次の曲")
        update { playback.value = binding(next) }
        node("board_title").assertTextEquals(next.title)
        checkExpandedMusic()
        checkWeather(false)
        rule.runOnIdle { assertEquals(listOf(0), changes) }

        update { controller.get().onBackPressedDispatcher.onBackPressed() }
        checkNormalMusic()
        checkWeather(true)
        expand()
        update { playback.value = binding(song.copy(pkg = "other.music")) }
        checkNormalMusic()
        checkWeather(true)
        expand()
        update { playback.value = binding(null) }
        node("board_music").assertDoesNotExist()
        checkWeather(true)
    }

    @Test fun gridDividesRemainingHeightAfterHeaderOpenAndThreeGaps() {
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true))
        layout = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Empty,
            lowerLeft = BoardWidget.Forecast)
        gridBoard(width = 320, height = 480)
        val top = node("board_date").assertHeightIsEqualTo(152.dp).getUnclippedBoundsInRoot()
        val lower = node("board_lower_row").assertHeightIsEqualTo(152.dp).getUnclippedBoundsInRoot()
        assertEquals(node("board_clock").getUnclippedBoundsInRoot().bottom + 8.dp, top.top)
        assertEquals(top.bottom + 8.dp, lower.top)
        val open = touch("board_idle_open").getUnclippedBoundsInRoot()
        assertEquals(lower.bottom + 8.dp, open.top)
        assertEquals(node("music_board").getUnclippedBoundsInRoot().bottom, open.bottom)
    }

    @Test fun shortGridKeepsMinimumRowsAndScrollsToOpenWithLargeText() {
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true))
        layout = BoardLayout(left = BoardWidget.Forecast, right = BoardWidget.Empty,
            lowerRight = BoardWidget.Forecast)
        var scale by mutableStateOf(1f)
        gridBoard(width = 320, height = 116, scale = { scale })
        val upper = node("board_add_right").assertHeightIsEqualTo(116.dp).getUnclippedBoundsInRoot()
        val lower = node("board_lower_row").assertHeightIsEqualTo(116.dp).getUnclippedBoundsInRoot()
        assertEquals(node("board_clock").getUnclippedBoundsInRoot().bottom + 8.dp, upper.top)
        assertEquals(upper.bottom + 8.dp, lower.top)
        assertEquals(lower.bottom + 8.dp, node("board_idle_open").getUnclippedBoundsInRoot().top)
        update {
            scale = 1.3f
            layout = layout.copy(lowerRight = BoardWidget.Weather)
        }
        val tall = node("board_lower_row").assertHeightIsAtLeast(116.dp).getUnclippedBoundsInRoot()
        node("board_add_right").assertHeightIsEqualTo(tall.height)
        rule.onNodeWithContentDescription("湿度不明").performScrollTo().assertIsDisplayed()
        node("board_idle_open").performScrollTo()
        touch("board_idle_open").performClick()
        assertEquals(listOf("music"), launches)
        update {
            video = true
            state = state.copy(now = song)
        }
        node("board_lower_row").assertDoesNotExist()
        val clock = node("board_clock").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(node("music_board").getUnclippedBoundsInRoot().top + 8.dp, clock.top)
    }

    @Test fun homeIgnoresLowerRowEvenWhenIdle() {
        state = state.copy(now = null)
        layout = BoardLayout(lowerRight = BoardWidget.Rain)
        host {
            MusicBoard(state, actions, video, controls, itemKey, Modifier.size(390.dp, 550.dp),
                layout = layout, homeAppInfo = { AppInfo(it, "音楽", null, true) })
        }
        rule.onNodeWithText("再生中のメディアはありません").assertIsDisplayed()
        node("board_lower_row").assertDoesNotExist()
        node("board_rain_tile").assertDoesNotExist()
        node("board_clock").assertDoesNotExist()
    }

    @Test fun idleCalendarAndForecastStayCompactWithAndWithoutOpenRow() {
        state = state.copy(now = null)
        layout = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Forecast)
        board(width = 600, direction = LayoutDirection.Rtl)
        val frame = node("music_board").getUnclippedBoundsInRoot()
        node("board_idle_open").assertDoesNotExist()
        checkCenteredTile("board_date", 176.dp, frame.bottom)
        checkCenteredTile("board_forecast", 176.dp, frame.bottom)
        checkCompactDate()
        val date = node("board_date").assertWidthIsEqualTo(296.dp).getUnclippedBoundsInRoot()
        val forecast = node("board_forecast").assertWidthIsEqualTo(296.dp).getUnclippedBoundsInRoot()
        assertEquals(frame.left, date.left)
        assertEquals(date.right + 8.dp, forecast.left)
        assertEquals(frame.right, forecast.right)

        update { state = state.copy(idleApp = AppInfo("music", "音楽アプリ", null, true)) }
        val open = touch("board_idle_open").assertHeightIsEqualTo(72.dp).getUnclippedBoundsInRoot()
        assertEquals(frame.bottom, open.bottom)
        checkCenteredTile("board_date", 176.dp, open.top)
        checkCenteredTile("board_forecast", 176.dp, open.top)

        update { layout = BoardLayout(wide = true, single = BoardWidget.Forecast) }
        node("board_date").assertDoesNotExist()
        node("board_forecast").assertWidthIsEqualTo(600.dp)
        assertEquals(open, touch("board_idle_open").getUnclippedBoundsInRoot())
        checkCenteredTile("board_forecast", 176.dp, open.top)
        update { state = state.copy(idleApp = null) }
        node("board_idle_open").assertDoesNotExist()
        checkCenteredTile("board_forecast", 176.dp, frame.bottom)
    }

    @Test fun wideCalendarKeepsMonthWithLargeTextInIdleAndVideo() {
        state = state.copy(now = null)
        layout = BoardLayout(wide = true, single = BoardWidget.Calendar)
        host {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                MusicBoard(state, actions, video, controls, itemKey, Modifier.size(320.dp, 640.dp),
                    layout = layout)
            }
        }
        fun checkMonth() {
            node("board_date").assertHeightIsEqualTo(216.dp * 1.3f)
            node("board_month").assertIsDisplayed()
            node("board_week").assertDoesNotExist()
        }
        checkMonth()
        update {
            video = true
            state = state.copy(now = song)
        }
        checkMonth()
        node("board_video").performScrollTo().assertIsDisplayed()
    }

    @Test fun wideVideoTileKeepsGapAndOnlyCalendarReservesMonthHeight() {
        video = true
        layout = BoardLayout(wide = true, single = BoardWidget.Weather)
        var scale by mutableStateOf(1f)
        gridBoard(scale = { scale })
        val frame = node("music_board").getUnclippedBoundsInRoot()
        fun checkWideTile(tag: String, playerHeight: Dp, tileHeight: Dp, scroll: Boolean = false) {
            val player = node("board_video").assertHeightIsEqualTo(playerHeight).checkInside(frame)
            val tile = node(tag).assertHeightIsEqualTo(tileHeight).getUnclippedBoundsInRoot()
            assertEquals(frame.top, player.top)
            assertEquals(frame.left, player.left)
            assertEquals(frame.right, player.right)
            assertEquals(player.left, tile.left)
            assertEquals(player.right, tile.right)
            assertEquals(player.bottom + 8.dp, tile.top)
            if (scroll) {
                assertTrue(tile.bottom > frame.bottom)
                node(tag).performScrollTo()
            }
            assertEquals(frame.bottom, node(tag).checkInside(frame).bottom)
        }
        checkWideTile("board_weather", 374.dp, 168.dp)
        update { layout = layout.copy(single = BoardWidget.Calendar) }
        checkWideTile("board_date", 326.dp, 216.dp)
        node("board_month").assertIsDisplayed()
        node("board_week").assertDoesNotExist()

        update { scale = .85f }
        checkWideTile("board_date", 326.dp, 216.dp)
        update { scale = 1.3f }
        checkWideTile("board_date", 304.dp, 216.dp * 1.3f, scroll = true)
        node("board_month").checkInside(node("board_date").getUnclippedBoundsInRoot())
        node("board_week").assertDoesNotExist()
    }

    @Test fun shortIdleBoardScrollsPastMinimumForecastToOpenRow() {
        state = state.copy(now = null, idleApp = AppInfo("music", "音楽アプリ", null, true))
        layout = BoardLayout(wide = true, single = BoardWidget.Forecast)
        board(width = 320, height = 116)
        val clock = node("board_clock").assertHeightIsEqualTo(72.dp).getUnclippedBoundsInRoot()
        val tile = node("board_forecast").assertHeightIsEqualTo(116.dp).getUnclippedBoundsInRoot()
        assertEquals(clock.bottom + 8.dp, tile.top)
        assertEquals(tile.bottom + 8.dp, node("board_idle_open").getUnclippedBoundsInRoot().top)
        node("board_idle_open").performScrollTo()
        touch("board_idle_open").performClick()
        assertEquals(listOf("music"), launches)
    }

    @Test fun transportKeepsOriginalCentersInNormalExpandedAndVideoPlayers() {
        board(width = 405, direction = LayoutDirection.Rtl)
        checkTransport(132.dp, 72.dp, 91.25.dp, "一時停止")
        val previous = bounds("board_prev")
        val next = bounds("board_next")
        node("board_play").performTouchInput { click(Offset(width - 2f, centerY)) }
        touch("board_expand").performClick()
        checkTransport(144.5.dp, 92.dp, 86.25.dp, "一時停止")
        update {
            video = true
            state = state.copy(now = song.copy(playing = false))
            controls = controls.copy(next = false)
        }
        checkTransport(132.dp, 72.dp, 91.25.dp, "再生", next = false)
        assertEquals(previous, bounds("board_prev"))
        node("board_play").performTouchInput { click(Offset(2f, centerY)) }
        update { controls = controls.copy(previous = false, next = true, play = false) }
        assertEquals(next, bounds("board_next"))
        node("board_play").assertDoesNotExist()
        for (name in listOf("前へ", "再生", "一時停止")) {
            rule.onNodeWithContentDescription(name, useUnmergedTree = true).assertDoesNotExist()
        }
        assertEquals(listOf(MediaAction.Pause, MediaAction.Play), media)
    }

    @Test fun narrowExpandedTransportKeepsCircularButtonAndBothNeighbors() {
        board(width = 289)
        checkTransport(76.5.dp, 72.dp, 62.25.dp, "一時停止")
        touch("board_expand").performClick()
        checkTransport(92.dp, 92.dp, 57.25.dp, "一時停止")
        val play = bounds("board_play")
        assertEquals(play.height, play.width, 0f)
        update { controls = controls.copy(pause = false) }
        node("board_play").assertDoesNotExist()
        rule.onNodeWithContentDescription("一時停止", useUnmergedTree = true).assertDoesNotExist()
        val origin = bounds("board_music").topLeft
        node("board_music").performTouchInput { click(play.center - origin) }
        assertTrue(media.isEmpty())
    }

    @Test fun musicWithoutArtworkKeepsControlsAndBothTiles() {
        board()
        node("board_music").assertIsDisplayed().assertHasNoClickAction()
        node("board_art").assertDoesNotExist()
        node("board_video").assertDoesNotExist()
        node("board_clock").assertIsDisplayed()
        node("board_title").assertTextEquals("曲名")
        node("board_subtitle").assertTextEquals("歌手")
        node("board_weather").assertIsDisplayed()
        node("board_date").assertIsDisplayed()
        assertTrue(bounds("board_music").bottom < bounds("board_weather").top)
        assertTrue(bounds("board_weather").right < bounds("board_date").left)
        touch("board_expand")
        touch("board_seek")
        touch("board_favorite").performClick()
        touch("board_prev").performClick()
        touch("board_play").assertContentDescriptionEquals("一時停止").performClick()
        touch("board_next").performClick()
        update { state = state.copy(now = song.copy(playing = false)) }
        touch("board_play").assertContentDescriptionEquals("再生").performClick()
        assertEquals(listOf(MediaAction.Favorite, MediaAction.Prev, MediaAction.Pause,
            MediaAction.Next, MediaAction.Play), media)
        assertTrue(launches.isEmpty())
    }

    @Test
    fun longMetadataAndArtworkStayInsideMusicPlayerOnLeftPanel() {
        val title = "長い曲名".repeat(24)
        val artist = "長いアーティスト名".repeat(12)
        val art = Bitmap.createBitmap(32, 16, Bitmap.Config.ARGB_8888)
        state = state.copy(now = song.copy(title = title, artist = artist, artwork = art))
        board(direction = LayoutDirection.Rtl)
        node("board_art").assertIsDisplayed().assertHasNoClickAction()
        assertEquals(bounds("board_music"), bounds("board_art"))
        for ((tag, value) in listOf("board_title" to title, "board_subtitle" to artist)) {
            assertEquals(1, node(tag).assertTextEquals(value).textLayout().lineCount)
            assertTrue(bounds(tag).right <= bounds("board_favorite").left)
        }
        assertTrue(bounds("board_prev").right < bounds("board_play").left)
        assertTrue(bounds("board_play").right < bounds("board_next").left)
        assertTrue(bounds("board_weather").right < bounds("board_date").left)
    }

    @Test fun videoMatchesMusicBoundsWithAndWithoutSeekAndFavoriteEvenWhenPaused() {
        gridBoard()
        val frame = node("music_board").assertWidthIsEqualTo(390.dp).assertHeightIsEqualTo(550.dp)
            .getUnclippedBoundsInRoot()
        val music = checkPlayerAndTiles("board_music", frame)
        // 上段は 550dp の 68%。下段の高さは 550 - 374 - 8、各幅は (390 - 8) / 2。
        assertEquals(374.dp, music.player.height)
        for (tile in listOf(music.weather, music.date)) {
            assertEquals(191.dp, tile.right - tile.left)
            assertEquals(168.dp, tile.height)
        }
        fun transport() = listOf("board_prev", "board_play", "board_next").map {
            touch(it).checkInside(music.player)
        }
        val buttons = transport()
        val (prev, play, next) = buttons
        val musicSeek = touch("board_seek").checkInside(music.player)
        assertEquals(frame.left + 16.dp, musicSeek.left)
        assertEquals(frame.right - 16.dp, musicSeek.right)
        assertTrue(prev.left >= frame.left + 16.dp && next.right <= frame.right - 16.dp)
        assertTrue(prev.right < play.left && play.right < next.left)
        assertEquals(frame.left + frame.right, play.left + play.right)
        for (button in buttons) assertEquals(music.player.bottom - 8.dp, button.bottom)

        fun checkVideo() {
            assertEquals(music, checkPlayerAndTiles("board_video", frame))
            assertEquals(buttons, transport())
            node("board_music").assertDoesNotExist()
            node("board_expand").assertDoesNotExist()
            node("board_times").assertDoesNotExist()
            node("player_lyrics").assertDoesNotExist()
            node("player_lyrics_toggle").assertDoesNotExist()
        }
        update { video = true }
        checkVideo()
        val clock = node("board_clock").checkInside(music.player)
        val title = node("board_title").assertTextEquals("曲名").checkInside(music.player)
        val source = node("board_subtitle").assertTextEquals("Apple Music").checkInside(music.player)
        val seek = touch("board_seek").checkInside(music.player)
        assertEquals(musicSeek.left, seek.left)
        assertEquals(musicSeek.right, seek.right)
        assertTrue(clock.bottom <= title.top && title.bottom <= source.top)
        assertTrue(source.bottom <= seek.top && seek.bottom <= play.top)
        touch("board_favorite").performClick()

        update { controls = controls.copy(seek = false) }
        checkVideo()
        node("board_seek").assertDoesNotExist()
        touch("board_favorite")
        touch("board_play").assertContentDescriptionEquals("一時停止").performClick()

        update { state = state.copy(now = song.copy(playing = false, hasFavorite = false)) }
        checkVideo()
        node("board_seek").assertDoesNotExist()
        node("board_favorite").assertDoesNotExist()
        touch("board_play").assertContentDescriptionEquals("再生").performClick()
        assertEquals(listOf(MediaAction.Favorite, MediaAction.Pause, MediaAction.Play), media)
    }

    @Test fun videoIgnoresArtworkAndKeepsPlayCenteredWithEitherSideMissing() {
        video = true
        state = state.copy(now = song.copy(pkg = Defaults.PKG_UNEXT, title = "本編",
            hasFavorite = false, artwork = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)))
        controls = controls.copy(next = false)
        board(width = 700)
        node("board_video").assertIsDisplayed()
        node("board_art").assertDoesNotExist()
        node("board_expand").assertDoesNotExist()
        node("board_music").assertDoesNotExist()
        node("board_favorite").assertDoesNotExist()
        node("board_title").assertTextEquals("本編")
        node("board_subtitle").assertTextEquals("U-NEXT")
        assertTrue(bounds("board_clock").bottom < bounds("board_date").top)
        val frame = node("music_board").getUnclippedBoundsInRoot()
        val player = checkPlayerAndTiles("board_video", frame).player
        touch("board_seek")
        touch("board_prev")
        node("board_next").assertDoesNotExist()
        fun assertCentered() {
            assertEquals(player.bottom - 8.dp, touch("board_play").checkInside(player).bottom)
            assertEquals(bounds("board_video").center.x, bounds("board_play").center.x, 1f)
        }
        assertCentered()
        update { controls = controls.copy(previous = false, next = true) }
        node("board_prev").assertDoesNotExist()
        touch("board_next")
        assertCentered()
        update { controls = controls.copy(next = false) }
        assertCentered()
        node("board_prev").assertDoesNotExist()
        node("board_next").assertDoesNotExist()
    }

    @Test fun missingVideoTitleAndUnsupportedOperationsDoNotLeaveStaleTargets() {
        board()
        update {
            video = true
            state = state.copy(now = song.copy(pkg = "com.netflix.mediaclient", title = "", metaTitle = null,
                artist = null, hasFavorite = false))
            controls = controls.copy(previous = false, pause = false, seek = false)
        }
        node("board_title").assertTextEquals("Netflix")
        node("board_subtitle").assertDoesNotExist()
        node("board_prev").assertDoesNotExist()
        node("board_play").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        node("board_favorite").assertDoesNotExist()
        touch("board_next").performClick()
        assertEquals(listOf(MediaAction.Next), media)
        update {
            state = state.copy(now = song.copy(playing = false, durationMs = null))
            controls = controls.copy(play = false, pause = true, seek = true)
        }
        node("board_play").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        update { state = state.copy(now = song.copy(durationMs = 0L)) }
        node("board_seek").assertDoesNotExist()
    }

    private fun changeTrack(now: NowPlaying, lyrics: LyricsState = LyricsState.Off) = update {
        itemKey = Any()
        state = state.copy(now = now, lyrics = lyrics)
    }

    private fun checkNormalMusic() {
        node("board_expand").assertContentDescriptionEquals("音楽を拡大")
        node("board_weather").assertIsDisplayed()
        node("board_date").assertIsDisplayed()
        node("player_lyrics_toggle").assertDoesNotExist()
        node("player_lyrics").assertDoesNotExist()
    }

    private fun checkExpandedMusic() {
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_weather").assertDoesNotExist()
        node("board_date").assertDoesNotExist()
    }

    private fun frame(change: () -> Unit = {}) {
        update(change)
        rule.mainClock.advanceTimeByFrame()
    }

    @Test fun onlyBottomMovesAndTrackAndLyricsChangesDoNotRestartExpansion() {
        board()
        val normal = bounds("board_music")
        val full = bounds("music_board")
        val clock = bounds("board_clock")
        fun checkMoving(): Float {
            checkExpandedMusic()
            val card = bounds("board_music")
            assertEquals(normal.top, card.top, 0f)
            assertEquals(clock, bounds("board_clock"))
            assertTrue(card.bottom > normal.bottom && card.bottom < full.bottom)
            assertEquals(card.bottom - with(rule.density) { 8.dp.toPx() }, bounds("board_play").bottom, 1f)
            assertTrue(touch("board_seek").fetchSemanticsNode().boundsInRoot.bottom <= bounds("board_play").top)
            return card.bottom
        }
        rule.mainClock.autoAdvance = false
        try {
            node("board_expand").performClick()
            frame()
            checkExpandedMusic()
            assertEquals(normal, bounds("board_music"))
            rule.mainClock.advanceTimeBy(64)
            val first = checkMoving()
            frame {
                itemKey = Any()
                state = state.copy(now = song.copy(title = "次の曲", metaTitle = "次の曲"),
                    lyricsEnabled = true, lyrics = LyricsState.Plain("歌詞"))
            }
            node("player_lyrics").assertExists()
            assertTrue(checkMoving() > first)
            node("player_lyrics_toggle").performClick()
            frame()
            node("player_lyrics").assertDoesNotExist()
            checkMoving()
            rule.mainClock.advanceTimeBy(112)
            assertEquals(full, bounds("board_music"))
            frame { state = state.copy(now = song.copy(metaTitle = null)) }
            node("player_lyrics_toggle").assertDoesNotExist()
            assertEquals(clock, bounds("board_clock"))
            node("board_expand").performClick()
            frame()
            node("board_expand").assertContentDescriptionEquals("音楽を拡大")
            rule.mainClock.advanceTimeBy(64)
            val returning = bounds("board_music")
            assertTrue(returning.bottom > normal.bottom && returning.bottom < full.bottom)
            assertEquals(clock, bounds("board_clock"))
            rule.mainClock.advanceTimeBy(96)
            assertEquals(normal, bounds("board_music"))
            checkNormalMusic()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun backAndRetapRedirectTheMovingEdgeAndReductionFinishesImmediately() {
        board()
        val normal = bounds("board_music")
        val full = bounds("music_board")
        rule.mainClock.autoAdvance = false
        try {
            node("board_expand").performClick()
            rule.mainClock.advanceTimeBy(96)
            val rising = bounds("board_music").bottom
            assertTrue(rising > normal.bottom && rising < full.bottom)
            frame { controller.get().onBackPressedDispatcher.onBackPressed() }
            node("board_expand").assertContentDescriptionEquals("音楽を拡大")
            val turning = bounds("board_music").bottom
            assertTrue(turning >= rising && turning < full.bottom)
            rule.mainClock.advanceTimeBy(64)
            val falling = bounds("board_music").bottom
            assertTrue(falling < turning && falling > normal.bottom)
            node("board_expand").performClick()
            frame()
            checkExpandedMusic()
            val again = bounds("board_music").bottom
            assertTrue(again <= falling && again > normal.bottom)
            rule.mainClock.advanceTimeBy(48)
            assertTrue(bounds("board_music").bottom > again)
            frame { state = state.copy(boardReduceMotion = true) }
            assertEquals(full, bounds("board_music"))
            node("board_expand").performClick()
            frame()
            assertEquals(normal, bounds("board_music"))
            frame { state = state.copy(boardReduceMotion = false) }
            rule.mainClock.advanceTimeBy(208)
            assertEquals(normal, bounds("board_music"))
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun resizingRestoringAndChangingFontScaleSettleOnSelectedHeight() {
        var height by mutableStateOf(550.dp)
        var scale by mutableStateOf(1f)
        var visible by mutableStateOf(true)
        val mode = BoardDisplayMode()
        host {
            if (visible) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                    MusicBoard(state, actions, video, controls, itemKey, Modifier.size(320.dp, height),
                        displayMode = mode)
                }
            }
        }
        rule.mainClock.autoAdvance = false
        try {
            node("board_expand").performClick()
            rule.mainClock.advanceTimeBy(80)
            frame { height = 600.dp }
            node("board_music").assertHeightIsEqualTo(600.dp)
            node("board_expand").performClick()
            rule.mainClock.advanceTimeBy(80)
            frame { scale = 1.3f }
            node("board_music").assertHeightIsEqualTo(408.dp)
            val clock = bounds("board_clock")
            node("board_expand").performClick()
            rule.mainClock.advanceTimeBy(80)
            frame { visible = false }
            node("music_board").assertDoesNotExist()
            frame { visible = true }
            node("board_music").assertHeightIsEqualTo(600.dp)
            assertEquals(clock, bounds("board_clock"))
            frame { height = 240.dp }
            assertEquals(clock, bounds("board_clock"))
            // performScrollTo がスクロール完了を待つ間だけフレームを進める。
            rule.mainClock.autoAdvance = true
            node("board_play").performScrollTo()
            touch("board_play").assertHeightIsEqualTo(92.dp)
            node("board_expand").performScrollTo().assertIsDisplayed()
            rule.mainClock.autoAdvance = false
            node("board_expand").performClick()
            frame()
            assertEquals(clock, bounds("board_clock"))
        } finally {
            rule.mainClock.autoAdvance = true
        }
        node("board_date").performScrollTo().assertIsDisplayed()
    }

    @Test fun reducedMotionSkipsOrInterruptsLowerRowExitWithoutAnInputDelay() {
        state = state.copy(now = null)
        layout = BoardLayout(lowerLeft = BoardWidget.Forecast)
        gridBoard()
        rule.mainClock.autoAdvance = false
        try {
            frame { state = state.copy(now = song) }
            rule.mainClock.advanceTimeBy(48)
            node("board_lower_row").assertExists()
            frame { state = state.copy(boardReduceMotion = true) }
            node("board_lower_row").assertDoesNotExist()
            touch("board_play").performClick()
            frame { state = state.copy(now = null) }
            node("board_lower_row").assertIsDisplayed()
            frame { state = state.copy(now = song) }
            node("board_lower_row").assertDoesNotExist()
            touch("board_play").performClick()
            assertEquals(listOf(MediaAction.Pause, MediaAction.Pause), media)
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    private fun checkExpandedArtwork() {
        checkExpandedMusic()
        node("board_art").assertIsDisplayed()
        node("player_lyrics_toggle").assertIsOff()
        node("player_lyrics").assertDoesNotExist()
    }

    private fun checkNextPreviousAndAutoAdvance(checkMode: () -> Unit) {
        val first = requireNotNull(state.now)
        val second = first.copy(title = "次の曲", metaTitle = "次の曲")
        fun show(track: NowPlaying) {
            changeTrack(track)
            node("board_title").assertTextEquals(track.title)
            checkMode()
        }
        checkMode()
        touch("board_next").performClick()
        show(second)
        touch("board_prev").performClick()
        show(first)
        // 自動送りでは操作を挟まず、再生中の曲だけが変わる。
        show(second)
        assertEquals(listOf(MediaAction.Next, MediaAction.Prev), media)
    }

    @Test fun normalMusicKeepsWidgetsAcrossNextPreviousAndAutoAdvance() {
        state = state.copy(lyricsEnabled = true)
        board()
        checkNextPreviousAndAutoAdvance { checkNormalMusic() }
    }

    @Test fun expandedArtworkStaysExpandedAcrossNextPreviousAndAutoAdvance() {
        state = state.copy(now = song.copy(artwork = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)))
        board()
        touch("board_expand").performClick()
        checkNextPreviousAndAutoAdvance { checkExpandedArtwork() }
    }

    @Test fun expansionSurvivesItemChangeAndEndsOnRetapBackAndVideo() {
        board()
        node("board_expand").performClick()
        node("board_weather").assertDoesNotExist()
        node("board_date").assertDoesNotExist()
        assertEquals(bounds("music_board"), bounds("board_music"))
        node("board_expand").assertContentDescriptionEquals("ボードに戻る").performClick()
        node("board_date").assertIsDisplayed()
        node("board_expand").performClick()
        update { controller.get().onBackPressedDispatcher.onBackPressed() }
        node("board_date").assertIsDisplayed()
        node("board_expand").performClick()
        update { state = state.copy(now = song.copy(playing = false)) }
        node("board_date").assertDoesNotExist()
        update { itemKey = Any() }
        checkExpandedMusic()
        update { video = true }
        node("board_video").assertIsDisplayed()
        node("board_date").assertIsDisplayed()
        update { video = false }
        node("board_date").assertIsDisplayed()
    }

    @Test fun switchingMusicAppsOrGoingIdleClearsExpansionEvenOnReturn() {
        board()
        touch("board_expand").performClick()
        checkExpandedMusic()
        changeTrack(song.copy(pkg = "other.music"))
        checkNormalMusic()
        changeTrack(song)
        checkNormalMusic()

        touch("board_expand").performClick()
        checkExpandedMusic()
        update { state = state.copy(now = null) }
        node("board_music").assertDoesNotExist()
        node("board_expand").assertDoesNotExist()
        node("board_date").assertIsDisplayed()
        update { state = state.copy(now = song) }
        checkNormalMusic()
    }

    @Test fun seekUpdatesTimesWithoutMeasuringClockAndCommitsOnlyOnRelease() {
        board()
        rule.onNodeWithText("0:30").assertIsDisplayed()
        rule.onNodeWithText("-1:30").assertIsDisplayed()
        val before = rule.runOnIdle { clockMeasures }
        assertTrue(before > 0)
        update { position.longValue = 65_900L }
        rule.onNodeWithText("1:05").assertIsDisplayed()
        rule.onNodeWithText("-0:55").assertIsDisplayed()
        rule.runOnIdle { assertEquals(before, clockMeasures) }
        node("board_seek").performTouchInput { click(center) }
        assertTrue(seeks.isEmpty())
        // タップで一時的に変わった Slider の値が、次のドラッグ前に元の位置へ戻る。
        Snapshot.sendApplyNotifications()
        rule.onNodeWithText("1:05").assertIsDisplayed()
        rule.onNodeWithText("-0:55").assertIsDisplayed()
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.runOnIdle { assertTrue(seeks.isEmpty()) }
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf(120_000L), seeks) }
    }

    @Test fun switchingSessionsDuringDragDiscardsOldSeekEvenWithIdenticalMetadata() {
        board()
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.onNodeWithText("0:30").assertDoesNotExist()
        update { itemKey = Any() }
        rule.onNodeWithText("0:30").assertIsDisplayed()
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertTrue(seeks.isEmpty()) }
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(1f, centerY))
            up()
        }
        rule.runOnIdle { assertEquals(listOf(0L), seeks) }
    }

    @Test fun replacingSeekTargetDuringDragKeepsSameSongExpandedAndCancelsDrag() {
        board()
        node("board_expand").performClick()
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.onNodeWithText("0:30").assertDoesNotExist()
        val newSeeks = mutableListOf<Long>()
        update {
            state = state.copy(now = song.copy(playing = false))
            actions = actions.copy(onSeek = { newSeeks += it })
        }
        node("board_date").assertDoesNotExist()
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle {
            assertTrue(seeks.isEmpty())
            assertTrue(newSeeks.isEmpty())
        }
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(1f, centerY))
            up()
        }
        rule.runOnIdle { assertEquals(listOf(0L), newSeeks) }
    }

    @Test fun expandedLyricsFollowTrackAndToggleBackToArtwork() {
        state = state.copy(now = song.copy(playing = false, positionMs = 1500L),
            lyrics = LyricsState.Synced(listOf(LyricLine(0L, "一行目"), LyricLine(1000L, "二行目"))))
        board()
        node("player_lyrics_toggle").assertDoesNotExist()
        node("board_expand").performClick()
        touch("player_lyrics_toggle").assertIsOff().performClick()
        node("player_lyrics").assertIsDisplayed()
        node("player_lyrics_current").assertTextEquals("二行目")
        update { state = state.copy(now = song.copy(playing = false, positionMs = 500L)) }
        node("player_lyrics_current").assertTextEquals("一行目")
        node("player_lyrics_toggle").assertIsOn().performClick()
        node("player_lyrics").assertDoesNotExist()
        update { state = state.copy(lyrics = LyricsState.Offline, lyricsEnabled = true) }
        node("player_lyrics").assertDoesNotExist()
        node("player_lyrics_toggle").assertContentDescriptionEquals("オフライン。押すと歌詞表示をオフ")
            .performClick()
        node("player_lyrics_toggle").assertIsOff()
        update { state = state.copy(now = song.copy(metaTitle = null)) }
        node("player_lyrics_toggle").assertDoesNotExist()
    }

    private fun checkExpandedLyrics(text: String) {
        checkExpandedMusic()
        node("player_lyrics_toggle").assertIsOn().assertContentDescriptionEquals("ジャケットを表示")
        node("player_lyrics").assertIsDisplayed()
        rule.onNode(hasAnyAncestor(hasTestTag("player_lyrics")) and hasText(text)).assertIsDisplayed()
    }

    @Test fun localBindingDistinguishesWaitingFromConfirmedIdle() {
        AppGraph.init(ApplicationProvider.getApplicationContext())
        val active = BoardPanelBinding(BoardPlaybackState(BoardKind.Music, song)) { _, _, _ -> false }
        val playback = mutableStateOf<BoardPanelBinding?>(active)
        host {
            BoundMusicBoard(state, actions, elapsedRealtime = { 0L }, playback = playback,
                layout = BoardLayout(left = BoardWidget.Empty))
        }
        touch("board_expand").performClick()
        update { playback.value = null }
        node("music_board").assertDoesNotExist()
        update { playback.value = active }
        checkExpandedMusic()
        update { playback.value = BoardPanelBinding(BoardPlaybackState()) { _, _, _ -> false } }
        node("music_board").assertIsDisplayed()
        node("board_music").assertDoesNotExist()
        update { playback.value = active }
        node("board_expand").assertContentDescriptionEquals("音楽を拡大")
        node("board_date").assertIsDisplayed()
    }

    @Test fun restoredExpansionUsesOnlyCurrentLyricsAndNeverStartsHiddenWeather() {
        val mode = BoardDisplayMode().apply { expand(song.pkg) }
        var shown by mutableStateOf(true)
        state = state.copy(lyricsEnabled = true, lyrics = LyricsState.Plain("元の歌詞"))
        host {
            if (shown) {
                MusicBoard(state, actions, video, controls, itemKey, Modifier.size(405.dp, 545.dp),
                    displayMode = mode, widgetWeather = { error("拡大中の天気購読") })
            }
        }
        checkExpandedLyrics("元の歌詞")
        update { shown = false }
        node("music_board").assertDoesNotExist()
        changeTrack(song.copy(title = "次の曲", metaTitle = "次の曲"))
        update { shown = true }
        checkExpandedLyrics("歌詞を探しています…")
        rule.onNodeWithText("元の歌詞").assertDoesNotExist()
        update { state = state.copy(lyrics = LyricsState.Plain("次の歌詞")) }
        checkExpandedLyrics("次の歌詞")
        rule.onNodeWithText("元の歌詞").assertDoesNotExist()
    }

    @Test fun expandedLyricsShowLoadingDuringSameTitleTrackMatchAndRespectReturnToArtwork() {
        val first = song.copy(lyricsIdentity = LyricsIdentity("123"),
            artwork = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888))
        val second = first.copy(lyricsIdentity = LyricsIdentity("456"))
        val firstLyrics = LyricsState.Plain("前の歌詞")
        val secondLyrics = LyricsState.Plain("次の歌詞")
        state = state.copy(now = first, lyrics = firstLyrics)
        board()
        touch("board_expand").performClick()
        touch("player_lyrics_toggle").performClick()
        checkExpandedLyrics("前の歌詞")

        touch("board_next").performClick()
        // 取得元が一致する前の Off と、照合後の Loading を別々に描画する。
        changeTrack(second, LyricsState.Off)
        checkExpandedLyrics("歌詞を探しています…")
        rule.onNodeWithText("前の歌詞").assertDoesNotExist()
        update { state = state.copy(lyrics = LyricsState.Loading) }
        checkExpandedLyrics("歌詞を探しています…")
        rule.onNodeWithText("前の歌詞").assertDoesNotExist()
        update { state = state.copy(lyrics = secondLyrics) }
        checkExpandedLyrics("次の歌詞")
        rule.onNodeWithText("歌詞を探しています…").assertDoesNotExist()
        rule.onNodeWithText("前の歌詞").assertDoesNotExist()

        touch("board_prev").performClick()
        changeTrack(first, firstLyrics)
        checkExpandedLyrics("前の歌詞")
        rule.onNodeWithText("次の歌詞").assertDoesNotExist()
        // 自動送りでも歌詞を維持し、手動でジャケットに戻した後は次曲で再表示しない。
        changeTrack(second, secondLyrics)
        checkExpandedLyrics("次の歌詞")
        touch("player_lyrics_toggle").performClick()
        checkExpandedArtwork()
        changeTrack(first)
        checkExpandedArtwork()
        assertEquals(listOf(MediaAction.Next, MediaAction.Prev), media)
    }

    @Test fun unavailableAndIneligibleTracksKeepLyricsEnabledForNextSong() {
        val artwork = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val other = song.copy(title = "別の曲", metaTitle = "別の曲", artwork = artwork)
        val lyrics = LyricsState.Plain("歌詞のある曲")
        state = state.copy(lyricsEnabled = true, lyrics = lyrics)
        board()
        touch("board_expand").performClick()
        checkExpandedLyrics("歌詞のある曲")
        fun checkFallback() {
            checkExpandedMusic()
            node("board_art").assertIsDisplayed()
            node("player_lyrics").assertDoesNotExist()
            rule.onNodeWithText("歌詞のある曲").assertDoesNotExist()
        }
        for ((result, description) in listOf(
            LyricsState.Missing to "歌詞なし。押すと歌詞表示をオフ",
            LyricsState.Offline to "オフライン。押すと歌詞表示をオフ",
            LyricsState.Failed to "取得できません。押すと歌詞表示をオフ",
        )) {
            changeTrack(other, result)
            checkFallback()
            node("player_lyrics_toggle").assertIsOn().assertContentDescriptionEquals(description)
            changeTrack(song, lyrics)
            checkExpandedLyrics("歌詞のある曲")
        }
        changeTrack(other.copy(metaTitle = null), LyricsState.Off)
        checkFallback()
        node("player_lyrics_toggle").assertDoesNotExist()
        changeTrack(song, lyrics)
        checkExpandedLyrics("歌詞のある曲")
    }

    @Test fun shortNarrowRtlVideoScrollsToControlsAndTilesWithLargeText() {
        video = true
        layout = BoardLayout(right = BoardWidget.Empty)
        val edits = mutableListOf<Boolean>()
        gridBoard(width = 320, height = 200, direction = LayoutDirection.Rtl, scale = { 1.3f },
            onEdit = { edits += it })
        val frame = node("music_board").getUnclippedBoundsInRoot()
        val player = node("board_video").assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(336.dp)
            .getUnclippedBoundsInRoot()
        assertEquals(frame.top, player.top)
        assertTrue(node("board_play").getUnclippedBoundsInRoot().top > frame.bottom)
        assertEquals(player.bottom + 8.dp, node("board_weather").getUnclippedBoundsInRoot().top)
        touch("board_edit").performClick()
        node("board_favorite").performScrollTo()
        touch("board_favorite").checkInside(frame)
        touch("board_favorite").performClick()
        node("board_seek").performScrollTo()
        touch("board_seek").checkInside(frame)
        node("board_play").performScrollTo()
        val prev = touch("board_prev").checkInside(frame)
        val play = touch("board_play").checkInside(frame)
        val next = touch("board_next").checkInside(frame)
        assertTrue(prev.right < play.left && play.right < next.left)
        assertEquals(frame.left + frame.right, play.left + play.right)
        assertEquals(node("board_video").getUnclippedBoundsInRoot().bottom - 8.dp, play.bottom)
        touch("board_play").performClick()
        assertEquals(listOf(MediaAction.Favorite, MediaAction.Pause), media)

        node("board_add_right").performScrollTo()
        val weather = node("board_weather").assertHeightIsEqualTo(116.dp).checkInside(frame)
        val add = touch("board_add_right").assertHeightIsEqualTo(116.dp).checkInside(frame)
        assertEquals(frame.left, weather.left)
        assertEquals(weather.right + 8.dp, add.left)
        assertEquals(frame.right, add.right)
        assertEquals(weather.top, add.top)
        assertEquals(frame.bottom, add.bottom)
        touch("board_add_right").performClick()
        assertEquals(listOf(false, true), edits)
    }

    @Test fun shortBoardScrollsToTilesWithoutShrinkingTheControls() {
        board(height = 300)
        node("board_play").performScrollTo()
        touch("board_play").performClick()
        assertEquals(listOf(MediaAction.Pause), media)
        node("board_date").performScrollTo().assertIsDisplayed()
        node("board_weather").assertIsDisplayed()
        node("board_expand").performScrollTo().performClick()
        node("board_date").assertDoesNotExist()
        node("board_seek").performScrollTo()
        touch("board_seek")
    }

    @Test fun idleRemovesPlaybackAndOnlyInstalledAppCanBeOpened() {
        board()
        val app = AppInfo("music", "音楽アプリ", null, true)
        update {
            video = true
            state = state.copy(now = null, idleApp = app)
        }
        for (tag in listOf("board_music", "board_video", "board_play", "board_seek", "board_expand")) {
            node(tag).assertDoesNotExist()
        }
        node("board_clock").assertIsDisplayed()
        node("board_weather").assertIsDisplayed().assertHasNoClickAction()
        node("board_date").assertIsDisplayed().assertHasNoClickAction()
        rule.onNodeWithText(app.label).assertHasNoClickAction()
        touch("board_idle_open").performClick()
        assertEquals(listOf("music"), launches)
        update { state = state.copy(idleApp = app.copy(installed = false)) }
        node("board_idle_open").assertDoesNotExist()
        update { state = state.copy(idleApp = null) }
        node("board_idle_open").assertDoesNotExist()
        node("board_rain").assertDoesNotExist()
        checkWeatherTile("天気不明", null, null, showCredit = true)
    }
}
