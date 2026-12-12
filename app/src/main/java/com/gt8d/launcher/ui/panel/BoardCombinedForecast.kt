package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.weather.HourlyTemperature
import com.gt8d.launcher.weather.RainOutlook
import com.gt8d.launcher.weather.WeatherState
import java.time.LocalDateTime

@Composable
internal fun BoardCombinedForecast(
    time: LocalDateTime, weather: WeatherState, tile: BoardTileSize, modifier: Modifier,
) {
    // 親の IntrinsicSize.Min の内側では再度 BoxWithConstraints を使わず、配分済みの幅で計算する。
    val slot = if (tile.wide) tile.width else (tile.width - BoardGap) / 2
    val width = slot - 16.dp
    val gap = when {
        tile.small -> 2.dp
        tile.large -> 12.dp
        else -> 6.dp
    }
    val vertical = if (tile.small) 4.dp else 8.dp
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 24)
    fun measure(text: String, style: TextStyle): DpSize {
        val size = measurer.measure(text, style, maxLines = 1).size
        return with(density) { DpSize(size.width.toDp(), size.height.toDp()) }
    }
    fun fit(text: String, preferred: Int, extra: Int, style: TextStyle): TextStyle {
        for (size in preferred downTo 7) {
            val candidate = style.copy(fontSize = size.sp, lineHeight = (size + extra).sp)
            if (measure(text, candidate).width <= width - 2.dp) return candidate
        }
        return style.copy(fontSize = 6.sp, lineHeight = (6 + extra).sp)
    }

    // 横並びでは余白を両端に等分し、後ろの段落には行の残り幅を渡す。
    fun firstWidth(first: Dp, second: Dp) = first + (width - first - BoardGap - second) / 2

    // 出典は横に並ばなければ2行に分け、長い方も必ず1行で読めるサイズにする。
    val credit = fit(YAHOO_CREDIT, 9, 2, TextStyle(color = Palette.Muted))
    val yahoo = measure(YAHOO_CREDIT, credit)
    val meteo = measure(WEATHER_CREDIT, credit)
    val stack = yahoo.width + meteo.width + BoardGap > width - 2.dp
    val creditsHeight = if (stack) yahoo.height + meteo.height else maxOf(yahoo.height, meteo.height)

    val current = weather.current
    val hours = listOf(HourlyTemperature(time, current.temperatureC, current.icon)) + boardHours(time, current.hourly)
    val labels = hours.mapIndexed { index, hour -> if (index == 0) "今" else "${hour.time.hour}時" }
    val rain = validOutlook(weather.rain)
    val values = rain.nextMmH
    val bars = values != null && values.any { it > 0.0 }
    val summary = rainSummary(rain)
    val titleSize = when {
        tile.small -> 14
        tile.large && tile.wide -> 24
        else -> 18
    }
    val title = fit(summary, titleSize, 4, TextStyle(color = Color.White, fontWeight = FontWeight.Bold))
    val heading = measure(summary, title)
    val captionSize = if (tile.small) 11 else if (tile.large) 15 else 13
    val caption = TextStyle(color = BoardCaption, fontSize = captionSize.sp, lineHeight = (captionSize + 4).sp,
        textAlign = TextAlign.Center)

    // 出典・区切り・丸め誤差を引いてから、アイコンと棒を確保。任意の行は全列が入る場合だけ出す。
    val room = tile.height - vertical * 2 - creditsHeight - gap * 3 - 5.dp
    val icon = minOf(width / 5 - 2.dp, room * .46f, 76.dp).coerceAtLeast(0.dp)
    val minRain = if (bars) 24.dp else 0.dp
    var remaining = room - icon
    fun reserveRow(texts: List<String>): Boolean {
        val sizes = texts.map { measure(it, caption) }
        val height = sizes.maxOf { it.height }
        if (remaining - height < minRain || sizes.any { it.width > width / texts.size - 2.dp }) return false
        remaining -= height
        return true
    }
    val showTitle = !bars || rain is RainOutlook.None || remaining >= heading.height + minRain
    if (showTitle) remaining -= heading.height
    val showHours = reserveRow(labels)
    val unitWidth = if (bars && showTitle) {
        measure(RAIN_UNIT, caption).width.takeIf { heading.width + BoardGap + it <= width - 2.dp }
    } else null
    val ticks = List(6, ::rainTick)
    val showTicks = bars && reserveRow(ticks)
    val amounts = values.orEmpty().map { it.toString() }
    val showAmounts = unitWidth != null && showTicks && reserveRow(amounts)
    val graphHeight = (remaining - 1.dp).coerceIn(1.dp, 124.dp)

    Column(
        modifier.height(tile.height).padding(horizontal = 8.dp, vertical = vertical),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        ) {
            ForecastHours(hours, labels, icon, if (showHours) caption else null)
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(Palette.Divider))
            Column(
                Modifier.fillMaxWidth().testTag("board_forecast_graph").semantics {
                    contentDescription = if (showTitle) rainDescription(values) else "$summary、${rainDescription(values)}"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showTitle) {
                    val tag = Modifier.testTag("board_forecast_summary")
                    if (unitWidth != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoardGap),
                        ) {
                            ForecastText(summary, title, tag.width(firstWidth(heading.width, unitWidth)), TextAlign.End)
                            ForecastText(RAIN_UNIT, caption, textAlign = TextAlign.Start)
                        }
                    } else {
                        ForecastText(summary, title, tag)
                    }
                }
                if (showAmounts) ForecastLabels(amounts, caption)
                if (bars) BoardRainBars(values, graphHeight, "board_forecast_bar")
                if (showTicks) ForecastLabels(ticks, caption)
            }
        }
        if (stack) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ForecastText(WEATHER_CREDIT, credit)
                ForecastText(YAHOO_CREDIT, credit)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(BoardGap)) {
                ForecastText(WEATHER_CREDIT, credit, Modifier.width(firstWidth(meteo.width, yahoo.width)), TextAlign.End)
                ForecastText(YAHOO_CREDIT, credit, textAlign = TextAlign.Start)
            }
        }
    }
}

@Composable
private fun ForecastHours(hours: List<HourlyTemperature>, labels: List<String>, icon: Dp, caption: TextStyle?) {
    val time = hours.first().time
    Row(Modifier.fillMaxWidth().testTag("board_forecast_hours")) {
        hours.forEachIndexed { index, hour ->
            val now = index == 0
            val whenLabel = if (now) "今（${time.hour}時${time.minute}分）" else boardDay(time, hour.time) + labels[index]
            val degrees = boardDegrees(hour.temperatureC) ?: "不明"
            Column(
                Modifier.weight(1f).testTag("board_forecast_hour_$index").semantics(mergeDescendants = true) {
                    contentDescription = "$whenLabel、${weatherName(hour.icon)}、気温$degrees"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val frame = Modifier.size(icon).testTag("board_forecast_icon_$index")
                val symbol = if (now) frame.background(Palette.Control, CircleShape).padding(icon * .06f)
                    else frame.padding(icon * .1f)
                BoardWeatherIcon(hour.icon, symbol)
                if (caption != null) ForecastText(labels[index], caption)
            }
        }
    }
}

@Composable
private fun ForecastLabels(texts: List<String>, style: TextStyle) {
    Row(Modifier.fillMaxWidth()) {
        texts.forEach { ForecastText(it, style, Modifier.weight(1f)) }
    }
}

@Composable
private fun ForecastText(
    text: String, style: TextStyle, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Center,
) {
    Text(text, modifier.fillMaxWidth(), style = style, textAlign = textAlign, maxLines = 1)
}
