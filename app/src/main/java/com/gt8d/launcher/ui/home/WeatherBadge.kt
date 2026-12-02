package com.gt8d.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.weather.RainOutlook
import com.gt8d.launcher.weather.WeatherIcon
import com.gt8d.launcher.weather.WeatherIcon.*
import com.gt8d.launcher.weather.WeatherState
import kotlin.math.roundToInt

@Composable
internal fun WeatherBadge(state: WeatherState, modifier: Modifier = Modifier, home: Boolean = false) {
    val (icon, temperature, humidity) = state.current
    val condition = remember(icon) { icon?.let(::weatherSymbol) }
    val degrees = temperature?.roundToInt()?.let { "${it}℃" }
    val percent = humidity?.let { "${it}%" }
    val (forecast, symbol) = when (val rain = state.rain) {
        is RainOutlook.StartsIn -> "${rain.minutes}分後に雨がふります" to Umbrella
        is RainOutlook.StopsIn -> "あと${rain.minutes}分で雨がやみます" to FoldedUmbrella
        is RainOutlook.AllHour -> "1時間以上ふり続けます" to Umbrella
        is RainOutlook.None -> "雨の予報なし" to Dry
        RainOutlook.Unknown -> null to null
    }
    // 時計を置いた後の残り幅で、実際の文字列を切らずに置けるか判定する。
    Layout(modifier = modifier, content = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (home) {
                Spacer(Modifier.size(1.dp, 64.dp).background(Color(0xFF51515B)))
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.heightIn(min = 64.dp).testTag("weather_badge"),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        if (condition == null) BadgeText(null, 22.sp, "天気不明")
                        else Image(condition.second, condition.first, Modifier.fillMaxSize())
                    }
                    BadgeText(degrees, 22.sp, "気温${degrees ?: "不明"}")
                    Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (percent != null) Image(Drop, null, Modifier.size(18.dp))
                        BadgeText(percent, 18.sp, "湿度${percent ?: "不明"}")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (symbol != null) Image(symbol, null, Modifier.size(18.dp))
                    BadgeText(forecast, 18.sp, forecast ?: "雨予報不明")
                }
                Text("Web Services by Yahoo! JAPAN", Modifier.width(IntrinsicSize.Max), color = Palette.Muted,
                    fontSize = 5.sp, lineHeight = 5.sp, maxLines = 1, softWrap = false,
                    style = LocalTextStyle.current.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                    ))
            }
        }
    }) { measurables, constraints ->
        val badge = measurables.single().measure(Constraints())
        if (badge.width <= constraints.maxWidth && badge.height <= constraints.maxHeight) {
            layout(badge.width, badge.height) { badge.placeRelative(0, 0) }
        } else {
            layout(constraints.minWidth, constraints.minHeight) {}
        }
    }
}

@Composable
private fun BadgeText(value: String?, size: TextUnit, description: String) {
    Text(value ?: "-", Modifier.width(IntrinsicSize.Max).semantics { contentDescription = description },
        color = Color.White, fontSize = size, lineHeight = size, maxLines = 1, softWrap = false)
}

private val Gold = Color(0xFFFFCD62)
private val Moon = Color(0xFFFFE8A8)
private val Cloud = Color(0xFFDCE4EE)
private val Grey = Color(0xFF8B95A8)
private val Rain = Color(0xFF92C7EB)
private val Water = Color(0xFF8ED4FC)
private val Green = Color(0xFFB6D8BD)
private const val CloudShape = "M6 16a4.5 4.5 0 0 1-.4-9 6.5 6.5 0 0 1 12.1-.4A4.8 4.8 0 1 1 18 16Z"

private fun vector(name: String, draw: ImageVector.Builder.() -> Unit) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(draw).build()

private fun ImageVector.Builder.shape(path: String, color: Color) {
    addPath(pathData = addPathNodes(path), fill = SolidColor(color))
}

private fun ImageVector.Builder.line(path: String, color: Color, width: Float = 2f) {
    addPath(pathData = addPathNodes(path), stroke = SolidColor(color), strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
}

private val Drop = vector("しずく") {
    shape("M12 2C10 6 4.5 12 4.5 15.5a7.5 7.5 0 0 0 15 0C19.5 12 14 6 12 2Z", Water)
}
private const val Handle = "M12 14v5a2.5 2.5 0 0 0 5 0"
private val Umbrella = vector("開いた傘") {
    shape("M2 13a10 10 0 0 1 20 0q-2.5-2-5 0-2.5-2-5 0-2.5-2-5 0-2.5-2-5 0Z", Water)
    line("M12 2v2 M12 12v3 $Handle", Water)
}
private val FoldedUmbrella = vector("閉じた傘") {
    group(rotate = 20f, pivotX = 12f, pivotY = 12f) {
        shape("M12 2l5 13q-5 2-10 0Z", Water)
        line(Handle, Water)
    }
}
private val Dry = vector("雨なし") {
    line("M12 3a9 9 0 1 1 0 18a9 9 0 0 1 0-18Z M7 12l3.5 3.5L17 9", Green)
}

private fun weatherSymbol(icon: WeatherIcon): Pair<String, ImageVector> {
    val name = when (icon) {
        CLEAR_DAY, CLEAR_NIGHT -> "晴れ"
        MAINLY_CLEAR_DAY, MAINLY_CLEAR_NIGHT -> "おおむね晴れ"
        PARTLY_CLOUDY_DAY, PARTLY_CLOUDY_NIGHT -> "晴れ時々曇り"
        OVERCAST -> "曇り"
        FOG -> "霧"
        FREEZING_FOG -> "着氷性の霧"
        DRIZZLE -> "霧雨"
        FREEZING_DRIZZLE -> "着氷性の霧雨"
        RAIN -> "雨"
        FREEZING_RAIN -> "着氷性の雨"
        SNOW -> "雪"
        SNOW_GRAINS -> "霧雪"
        RAIN_SHOWERS -> "にわか雨"
        SNOW_SHOWERS -> "にわか雪"
        THUNDERSTORM -> "雷雨"
        THUNDERSTORM_WITH_HAIL -> "ひょうを伴う雷雨"
    }
    return name to vector(name) {
        when (icon) {
            CLEAR_DAY, MAINLY_CLEAR_DAY, PARTLY_CLOUDY_DAY -> {
                shape("M12 7a5 5 0 1 1 0 10a5 5 0 0 1 0-10Z", Gold)
                line("M12 2v3m0 14v3M2 12h3m14 0h3M5 5l2 2m10 10 2 2M5 19l2-2M17 7l2-2", Gold)
            }
            CLEAR_NIGHT, MAINLY_CLEAR_NIGHT, PARTLY_CLOUDY_NIGHT ->
                shape("M18 3A10 10 0 1 0 21 18A10 10 0 0 1 18 3Z", Moon)
            OVERCAST -> {
                group(translationX = 4f, scaleX = .82f, scaleY = .82f) { shape(CloudShape, Grey) }
                group(translationY = 5f, scaleX = .88f, scaleY = .88f) { shape(CloudShape, Cloud) }
            }
            RAIN_SHOWERS, SNOW_SHOWERS -> {
                group(scaleX = .56f, scaleY = .7f) { shape(CloudShape, Grey) }
                group(translationX = 10f, translationY = 5f, scaleX = .6f, scaleY = .7f) {
                    shape(CloudShape, Cloud)
                }
            }
            RAIN, FREEZING_RAIN, DRIZZLE, FREEZING_DRIZZLE -> shape(CloudShape, Rain)
            else -> shape(CloudShape, Grey)
        }
        when (icon) {
            MAINLY_CLEAR_DAY, MAINLY_CLEAR_NIGHT, PARTLY_CLOUDY_DAY, PARTLY_CLOUDY_NIGHT -> {
                val scale = if (icon == MAINLY_CLEAR_DAY || icon == MAINLY_CLEAR_NIGHT) .48f else .76f
                group(translationX = 24f * (1f - scale), translationY = 23f - 16f * scale,
                    scaleX = scale, scaleY = scale) { shape(CloudShape, Cloud) }
            }
            FOG, FREEZING_FOG -> line("M3 18h15m-12 4h15", Cloud)
            DRIZZLE, FREEZING_DRIZZLE -> line("M5 19h.1m5 2h.1m3-3h.1", Water)
            RAIN, FREEZING_RAIN, RAIN_SHOWERS -> line("M7 18l-2 4m8-4-2 4m8-4-2 4", Rain)
            SNOW, SNOW_SHOWERS -> {
                for (x in listOf(6f, 16f)) group(translationX = x, translationY = 20f) {
                    line("M0 -3v6m-2.6-4.5 5.2 3m-5.2 0 5.2-3", Color.White, 1.4f)
                }
            }
            SNOW_GRAINS -> line("M5 19h.1m6 3h.1m6-3h.1", Color.White, 2.5f)
            THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> {
                shape("M12 12h5l-4 5h3l-8 7 2-6H7Z", Gold)
                if (icon == THUNDERSTORM_WITH_HAIL) line("M4 19h.1m15 2h.1", Color.White, 3f)
            }
            else -> Unit
        }
        if (icon == FREEZING_FOG || icon == FREEZING_RAIN || icon == FREEZING_DRIZZLE) {
            shape("M20 15l3.5 4-3.5 4-3.5-4Z", Color.White)
        }
    }
}
