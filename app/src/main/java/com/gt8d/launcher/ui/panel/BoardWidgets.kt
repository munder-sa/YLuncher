package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.ui.layout.FitClock
import com.gt8d.launcher.ui.layout.MarqueeText
import com.gt8d.launcher.ui.layout.OneLineText
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.weather.RainOutlook
import com.gt8d.launcher.weather.WeatherIcon
import com.gt8d.launcher.weather.WeatherIcon.*
import com.gt8d.launcher.weather.WeatherState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val BoardTimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.JAPAN)
private val WeekdayFormat = DateTimeFormatter.ofPattern("EEEE", Locale.JAPAN)
private val WeekdayColor = Color(0xFFFF846B)
private val CaptionColor = Color(0xFFC4C3CD)

@Composable
internal fun BoardClock(time: LocalDateTime, height: Dp, modifier: Modifier = Modifier, compact: Boolean = false) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(height).testTag("board_clock"),
        contentAlignment = if (compact) Alignment.CenterStart else Alignment.Center,
    ) {
        // FitClock の実測は枠に収まりそうな大きさから始める。
        val limit = with(LocalDensity.current) { minOf(height, maxWidth / 2.4f).toSp().value }
        FitClock(time.format(BoardTimeFormat), height, maxSp = minOf(if (compact) 40f else 164f, limit),
            minSp = 16f)
    }
}

@Composable
internal fun BoardWidgets(date: LocalDate, weather: WeatherState, idle: Boolean, height: Dp) {
    // 大きな文字で天気が複数行になったら、日付も同じだけ伸ばす。
    Row(
        Modifier.fillMaxWidth().heightIn(min = height).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BoardGap),
    ) {
        val tile = Modifier.weight(1f).fillMaxHeight().background(BoardTile, BoardShape)
        val large = idle && height >= 260.dp
        val small = !idle && height < 144.dp
        Column(
            tile.testTag("board_weather").padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (large) 6.dp else 2.dp, Alignment.CenterVertically),
        ) {
            BoardWeather(weather, idle, large, small)
        }
        Column(
            tile.testTag("board_date").padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (idle) 8.dp else 2.dp, Alignment.CenterVertically),
        ) {
            val caption = if (idle) 26.sp else 20.sp
            Text("${date.monthValue}月", Modifier.fillMaxWidth(), color = Color.White, fontSize = caption,
                lineHeight = caption, textAlign = TextAlign.Center)
            BoardNumber(date.dayOfMonth.toString(), when {
                large -> 88
                idle -> 72
                small -> 40
                else -> 56
            })
            Text(date.format(WeekdayFormat), Modifier.fillMaxWidth(), color = WeekdayColor, fontSize = caption,
                lineHeight = caption, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BoardNumber(value: String, size: Int, modifier: Modifier = Modifier) {
    Text(value, modifier.fillMaxWidth(), color = Color.White, fontWeight = FontWeight.ExtraBold,
        fontSize = size.sp, lineHeight = size.sp, textAlign = TextAlign.Center)
}

@Composable
private fun BoardWeather(state: WeatherState, idle: Boolean, large: Boolean, small: Boolean) {
    val (icon, temperature, humidity) = state.current
    val degrees = temperature?.takeIf { it.isFinite() }?.roundToInt()?.let { "${it}℃" }
    val symbolSize = when {
        large -> 56.dp
        small -> 32.dp
        else -> 44.dp
    }
    val condition = weatherName(icon)
    val (symbol, tint) = when (icon) {
        CLEAR_DAY, MAINLY_CLEAR_DAY -> Icons.Default.WbSunny to Color(0xFFFFCD62)
        CLEAR_NIGHT, MAINLY_CLEAR_NIGHT, PARTLY_CLOUDY_NIGHT -> Icons.Default.NightsStay to Color(0xFFFFE8A8)
        PARTLY_CLOUDY_DAY, OVERCAST -> Icons.Default.Cloud to Color(0xFFDCE4EE)
        FOG, FREEZING_FOG -> Icons.Default.Air to CaptionColor
        DRIZZLE, FREEZING_DRIZZLE, RAIN, FREEZING_RAIN, RAIN_SHOWERS -> Icons.Default.Umbrella to Color(0xFF92C7EB)
        SNOW, SNOW_GRAINS, SNOW_SHOWERS -> Icons.Default.AcUnit to Color.White
        THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> Icons.Default.FlashOn to Color(0xFFFFCD62)
        null -> Icons.Default.HelpOutline to Palette.Muted
    }
    Icon(symbol, null, Modifier.size(symbolSize), tint = tint)
    BoardNumber(degrees ?: "—", when {
        large -> 52
        small -> 32
        else -> 44
    }, Modifier.semantics { contentDescription = "気温${degrees ?: "不明"}" })
    Text(condition, Modifier.fillMaxWidth(), color = CaptionColor, fontSize = 20.sp, lineHeight = 22.sp,
        textAlign = TextAlign.Center)
    if (idle) {
        val percent = humidity?.let { "$it%" }
        Text("湿度 ${percent ?: "—"}", Modifier.fillMaxWidth().semantics { contentDescription = "湿度${percent ?: "不明"}" },
            color = Color.White, fontSize = 18.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
        val forecast = when (val rain = state.rain) {
            is RainOutlook.StartsIn -> "${rain.minutes}分後に雨"
            is RainOutlook.StopsIn -> "あと${rain.minutes}分でやむ"
            is RainOutlook.AllHour -> "1時間以上雨"
            is RainOutlook.None -> "雨の予報なし"
            RainOutlook.Unknown -> "雨予報不明"
        }
        Text(forecast, Modifier.fillMaxWidth().testTag("board_rain"), color = CaptionColor,
            fontSize = 18.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
        Text("Web Services by Yahoo! JAPAN", Modifier.fillMaxWidth(), color = Palette.Muted, fontSize = 9.sp,
            lineHeight = 11.sp, textAlign = TextAlign.Center)
    }
}

private fun weatherName(icon: WeatherIcon?): String = when (icon) {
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
    null -> "天気不明"
}

@Composable
internal fun BoardIdleApp(app: AppInfo, onLaunch: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BoardGap)) {
        app.icon?.let { Image(it, null, Modifier.size(40.dp)) }
        MarqueeText(app.label, Modifier.weight(1f), color = CaptionColor)
        TextButton(
            onClick = { onLaunch(app.pkg) },
            modifier = Modifier.sizeIn(minWidth = Dims.MinTouch, minHeight = Dims.MinTouch)
                .semantics { contentDescription = "${app.label}を開く" }.testTag("board_idle_open"),
        ) { OneLineText("開く") }
    }
}
