package com.gt8d.launcher.ui.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.ui.theme.LauncherTheme
import com.gt8d.launcher.weather.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w600dp-h400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class WeatherBadgeTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Test fun mockScenesKeepEachAvailableValueAndSpeakTheCondition() {
        var state by mutableStateOf(WeatherState())
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            controller.get().setContent { LauncherTheme { WeatherBadge(state) } }
            controller.visible()
            fun scene(icon: WeatherIcon?, name: String?, temp: Double?, humidity: Int?,
                      rain: RainOutlook, forecast: String?, expectedTemp: String?) {
                rule.runOnIdle {
                    state = WeatherState(CurrentWeather(icon, temp, humidity), rain)
                    Snapshot.sendApplyNotifications()
                }
                rule.onNodeWithTag("weather_badge").assertIsDisplayed().assertHeightIsEqualTo(64.dp)
                rule.onNodeWithContentDescription(name ?: "天気不明").assertIsDisplayed()
                if (name != null) rule.onNodeWithText(name).assertDoesNotExist()
                if (expectedTemp != null) rule.onNodeWithText(expectedTemp).assertIsDisplayed()
                if (humidity != null) rule.onNodeWithText("${humidity}%").assertIsDisplayed()
                if (forecast != null) rule.onNodeWithText(forecast).assertIsDisplayed()
                else rule.onNodeWithContentDescription("雨予報不明").assertTextEquals("-")
                rule.onAllNodesWithText("-").assertCountEquals(listOf(icon, expectedTemp, humidity, forecast).count { it == null })
            }
            val dry = RainOutlook.None(List(6) { 0.0 })
            scene(WeatherIcon.CLEAR_DAY, "晴れ", 16.0, 48, dry, "雨の予報なし", "16℃")
            scene(WeatherIcon.OVERCAST, "曇り", 14.0, 76,
                RainOutlook.StartsIn(20, listOf(0.0, .1, .8, 1.2, .4, 0.0)), "20分後から雨", "14℃")
            scene(WeatherIcon.RAIN, "雨", 12.0, 91,
                RainOutlook.StopsIn(20, listOf(.6, 0.0, 0.0, 0.0, 0.0, 0.0)), "あと20分で止む", "12℃")
            scene(WeatherIcon.CLEAR_DAY, "晴れ", 16.0, 48, RainOutlook.Unknown, null, "16℃")
            scene(null, null, null, null, RainOutlook.Unknown, null, null)
            scene(null, null, -1.6, null, RainOutlook.AllHour(List(6) { .5 }), "60分先まで雨", "-2℃")
        } finally { controller.pause().stop().destroy() }
    }
}
