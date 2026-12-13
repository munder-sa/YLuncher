package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.ui.layout.FitClock
import com.gt8d.launcher.ui.layout.MarqueeText
import com.gt8d.launcher.ui.layout.OneLineText
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.weather.WeatherIcon
import com.gt8d.launcher.weather.WeatherIcon.*
import com.gt8d.launcher.weather.WeatherState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val BoardTimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.JAPAN)
internal val BoardCaption = Color(0xFFC4C3CD)
internal const val WEATHER_CREDIT = "Open-Meteo"

@Composable
internal fun BoardClock(time: LocalDateTime, height: Dp, modifier: Modifier = Modifier, compact: Boolean = false) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(height).testTag("board_clock"),
        contentAlignment = if (compact) Alignment.CenterStart else Alignment.Center,
    ) {
        val text = time.format(BoardTimeFormat)
        if (compact) {
            val limit = with(LocalDensity.current) { minOf(height, maxWidth / 2.4f).toSp().value }
            FitClock(text, height, maxSp = minOf(40f, limit), minSp = 16f)
        } else {
            FitClock(text, height, minSp = 16f)
        }
    }
}

internal class BoardTileSize(val width: Dp, val height: Dp, val idle: Boolean, val wide: Boolean, val scale: Float) {
    val room = height / scale
    val small = room < 160.dp
    val large = idle && room >= 260.dp
    val verticalPadding = if (small) 4.dp else 8.dp
}

private fun BoardLayout.visibleSlots() = if (wide) listOf(single) else listOf(left, right)

@Composable
internal fun BoardWidgets(
    date: LocalDate,
    weather: WeatherState,
    idle: Boolean,
    height: Dp,
    layout: BoardLayout = BoardLayout(),
    onAdd: (rightSlot: Boolean) -> Unit = {},
    time: LocalDateTime = date.atStartOfDay(),
    lowerRow: BoardLayout? = null,
    lowerExit: State<Float>? = null,
) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val upperSlots = layout.visibleSlots()
    val lowerSlots = lowerRow?.visibleSlots()
    val showWeatherCredit = BoardWidget.Forecast !in upperSlots && BoardWidget.Forecast !in lowerSlots.orEmpty()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        @Composable
        fun WidgetRow(slots: List<BoardWidget>, width: Dp, add: ((Boolean) -> Unit)?, modifier: Modifier) {
            val size = BoardTileSize(width, height, idle, slots.size == 1, scale)
            Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BoardGap)) {
                slots.forEachIndexed { index, widget ->
                    val right = index == 1
                    val tile = Modifier.weight(1f).fillMaxHeight().background(BoardTile, BoardShape)
                    val padding = Modifier.padding(horizontal = 8.dp, vertical = size.verticalPadding)
                    when (widget) {
                        BoardWidget.Empty -> Box(
                            tile.testTag(if (right) "board_add_right" else "board_add_left")
                                .sizeIn(minWidth = Dims.MinTouch, minHeight = Dims.MinTouch)
                                .clip(BoardShape).clickable(enabled = add != null, role = Role.Button) { add?.invoke(right) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("＋ 追加", color = Color.White, fontSize = Dims.BodyText, textAlign = TextAlign.Center)
                        }
                        BoardWidget.Weather -> BoardWeather(
                            weather, size, showWeatherCredit, tile.testTag("board_weather").then(padding),
                        )
                        BoardWidget.Calendar -> BoardCalendar(date, size, tile.testTag("board_date").then(padding))
                        BoardWidget.Rain -> Box(tile.testTag("board_rain_tile").then(padding), Alignment.Center) {
                            BoardRain(weather.rain, size)
                        }
                        BoardWidget.Forecast -> BoardCombinedForecast(
                            time, weather, size, tile.testTag("board_forecast"),
                        )
                    }
                }
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxWidth
            val minimum = Modifier.heightIn(min = height)
            if (lowerSlots == null) {
                WidgetRow(upperSlots, width, onAdd, minimum.height(IntrinsicSize.Min))
            } else {
                // 折り返しで高くなる場合も、必要な高さが大きい方に両段を揃える。
                Column(Modifier.height(IntrinsicSize.Min), verticalArrangement = Arrangement.spacedBy(BoardGap)) {
                    val row = minimum.weight(1f)
                    WidgetRow(upperSlots, width, onAdd, row)
                    // 固定した枠の内側で下段だけを動かし、進捗は描画時にだけ読む。
                    val lower = if (lowerExit == null) row else row.clipToBounds().graphicsLayer {
                        val progress = lowerExit.value
                        translationY = this.size.height * progress
                        alpha = 1f - progress
                    }
                    WidgetRow(lowerSlots, width, if (lowerExit == null) LocalEditLowerSlot.current else null,
                        lower.testTag("board_lower_row"))
                }
            }
        }
    }
}

@Composable
internal fun BoardNumber(value: String, size: Int, modifier: Modifier = Modifier) {
    Text(value, modifier.fillMaxWidth(), color = Color.White, fontWeight = FontWeight.ExtraBold,
        fontSize = size.sp, lineHeight = size.sp, textAlign = TextAlign.Center)
}

@Composable
private fun BoardWeather(state: WeatherState, tile: BoardTileSize, showCredit: Boolean, modifier: Modifier) {
    val (icon, temperature, humidity) = state.current
    val degrees = boardDegrees(temperature)
    val percent = humidity?.let { "$it%" }
    val preferred = when {
        tile.height < 160.dp -> 26
        tile.height < 200.dp -> 30
        tile.height < 260.dp -> 36
        else -> 44
    }
    // 親の IntrinsicSize に対応するため、行に配分された幅と高さから2行共通のサイズを決める。
    val density = LocalDensity.current
    val slot = if (tile.wide) tile.width else (tile.width - BoardGap) / 2
    val width = slot - 16.dp
    val gap = if (tile.small) 4.dp else BoardGap
    // 出典の行高と余白を上下に確保し、出典の有無によらず2行の中心を枠の中心に置く。
    val creditRoom = if (showCredit) with(density) { 11.sp.toDp() + 4.dp } else 0.dp
    val rowHeight = (tile.height - gap) / 2 - tile.verticalPadding - creditRoom
    val iconSize = minOf((preferred + 2).dp, width / 4, rowHeight).coerceAtLeast(0.dp)
    val textWidth = width - iconSize - BoardGap - 2.dp
    val measurer = rememberTextMeasurer()
    val base = LocalTextStyle.current.copy(color = Color.White, fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Start)
    fun style(size: Int) = base.copy(fontSize = size.sp, lineHeight = (size + 2).sp)
    fun fits(value: String?, candidate: TextStyle): Boolean {
        val size = measurer.measure(value ?: "—", candidate, maxLines = 1).size
        return with(density) { size.width.toDp() <= textWidth && size.height.toDp() <= rowHeight }
    }
    val size = (preferred downTo 9).firstOrNull {
        val candidate = style(it)
        fits(degrees, candidate) && fits(percent, candidate)
    } ?: 8
    val readingStyle = style(size)

    @Composable
    fun Reading(label: String, value: String?, symbol: @Composable () -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BoardGap)) {
            symbol()
            Text(value ?: "—", Modifier.width(IntrinsicSize.Max)
                .semantics { contentDescription = "$label${value ?: "不明"}" },
                style = readingStyle, maxLines = 1)
        }
    }

    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(gap)) {
            Reading("気温", degrees) {
                BoardWeatherIcon(icon, Modifier.size(iconSize).testTag("board_weather_icon")
                    .semantics { contentDescription = weatherName(icon) })
            }
            Reading("湿度", percent) {
                Icon(Icons.Default.WaterDrop, null, Modifier.size(iconSize).testTag("board_humidity_icon"),
                    tint = Color(0xFF92C7EB))
            }
        }
        if (showCredit) BoardCredit(WEATHER_CREDIT)
    }
}

@Composable
internal fun BoardWeatherIcon(icon: WeatherIcon?, modifier: Modifier) {
    val (symbol, tint) = when (icon) {
        CLEAR_DAY, MAINLY_CLEAR_DAY -> Icons.Default.WbSunny to Color(0xFFFFCD62)
        CLEAR_NIGHT, MAINLY_CLEAR_NIGHT, PARTLY_CLOUDY_NIGHT -> Icons.Default.NightsStay to Color(0xFFFFE8A8)
        PARTLY_CLOUDY_DAY, OVERCAST -> Icons.Default.Cloud to Color(0xFFDCE4EE)
        FOG, FREEZING_FOG -> Icons.Default.Air to BoardCaption
        DRIZZLE, FREEZING_DRIZZLE, RAIN, FREEZING_RAIN, RAIN_SHOWERS -> Icons.Default.Umbrella to Color(0xFF92C7EB)
        SNOW, SNOW_GRAINS, SNOW_SHOWERS -> Icons.Default.AcUnit to Color.White
        THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> Icons.Default.FlashOn to Color(0xFFFFCD62)
        null -> Icons.Default.HelpOutline to Palette.Muted
    }
    Icon(symbol, null, modifier, tint = tint)
}

internal fun boardDegrees(value: Double?): String? =
    value?.takeIf { it.isFinite() }?.roundToInt()?.let { "${it}℃" }

@Composable
internal fun BoardCredit(text: String) {
    Text(text, Modifier.fillMaxWidth(), color = Palette.Muted, fontSize = 9.sp,
        lineHeight = 11.sp, textAlign = TextAlign.Center)
}

internal fun weatherName(icon: WeatherIcon?): String = when (icon) {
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
internal fun BoardIdleApp(app: AppInfo, onLaunch: ((String) -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BoardGap)) {
        app.icon?.let { Image(it, null, Modifier.size(40.dp)) }
        MarqueeText(app.label, Modifier.weight(1f), color = BoardCaption)
        TextButton(
            onClick = { onLaunch?.invoke(app.pkg) },
            enabled = onLaunch != null,
            modifier = Modifier.sizeIn(minWidth = Dims.MinTouch, minHeight = Dims.MinTouch)
                .semantics { contentDescription = "${app.label}を開く" }.testTag("board_idle_open"),
        ) { OneLineText("開く") }
    }
}
