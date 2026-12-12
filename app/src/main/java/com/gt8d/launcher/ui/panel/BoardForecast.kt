package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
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
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.weather.HourlyTemperature
import com.gt8d.launcher.weather.RainOutlook
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

internal const val YAHOO_CREDIT = "Web Services by Yahoo! JAPAN"
internal const val RAIN_UNIT = "mm/h"

internal fun boardHours(time: LocalDateTime, hourly: List<HourlyTemperature>): List<HourlyTemperature> {
    // 直近の正時も「今」なら含めない。欠測で後ろの時刻が前に詰まらないようにする。
    val first = time.truncatedTo(ChronoUnit.HOURS).plusHours(3L - time.hour % 3)
    return List(4) { index ->
        val target = first.plusHours(3L * index)
        hourly.firstOrNull { it.time == target } ?: HourlyTemperature(target, null)
    }
}

internal fun boardDay(time: LocalDateTime, target: LocalDateTime) =
    if (target.toLocalDate() == time.toLocalDate()) "今日" else "明日"

@Composable
internal fun BoardHourly(
    time: LocalDateTime, hourly: List<HourlyTemperature>, tile: BoardTileSize, modifier: Modifier,
) {
    val hours = boardHours(time, hourly)
    val columns = if (tile.narrow) 2 else 4
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BoardGap)) {
        repeat(4 / columns) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(columns) { column ->
                    val index = row * columns + column
                    val target = hours[index].time
                    val degrees = boardDegrees(hours[index].temperatureC)
                    val day = boardDay(time, target)
                    val hour = "${target.hour}時"
                    Column(
                        Modifier.weight(1f).testTag("board_hour_$index").semantics(mergeDescendants = true) {
                            contentDescription = "$day$hour、気温${degrees ?: "不明"}"
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (tile.narrow) 0.dp else 4.dp),
                    ) {
                        if (tile.narrow) {
                            Text("$day $hour", color = BoardCaption, fontSize = 14.sp, lineHeight = 18.sp)
                        } else {
                            Text(day, color = BoardCaption, fontSize = 13.sp, lineHeight = 16.sp)
                            Text(hour, color = BoardCaption, fontSize = 16.sp, lineHeight = 18.sp)
                        }
                        BoardNumber(degrees ?: "—", if (tile.large) 20 else 18)
                    }
                }
            }
        }
    }
}

internal fun validOutlook(rain: RainOutlook): RainOutlook {
    val minutes = when (rain) {
        is RainOutlook.StartsIn -> rain.minutes
        is RainOutlook.StopsIn -> rain.minutes
        else -> null
    }
    if (minutes != null && (minutes !in 10..60 || minutes % 10 != 0)) return RainOutlook.Unknown
    val values = rain.nextMmH ?: return RainOutlook.Unknown
    if (values.size != 6 || values.any { !it.isFinite() || it < 0.0 }) return RainOutlook.Unknown
    return rain
}

internal fun rainSummary(rain: RainOutlook): String = when (rain) {
    is RainOutlook.StartsIn -> "${rain.minutes}分後に雨"
    is RainOutlook.StopsIn -> "あと${rain.minutes}分でやむ"
    is RainOutlook.AllHour -> "1時間以上雨"
    is RainOutlook.None -> "雨の予報なし"
    RainOutlook.Unknown -> "雨予報不明"
}

internal fun rainDescription(values: List<Double>?): String =
    values?.mapIndexed { index, amount -> "${(index + 1) * 10}分後 $amount $RAIN_UNIT" }
        ?.joinToString("、") ?: "降雨強度のデータなし"

internal fun rainTick(index: Int) = "+${(index + 1) * 10}分"

@Composable
internal fun BoardRainSummary(outlook: RainOutlook) {
    Text(rainSummary(validOutlook(outlook)), Modifier.fillMaxWidth().testTag("board_rain"), color = BoardCaption,
        fontSize = 18.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
    BoardCredit(YAHOO_CREDIT)
}

@Composable
internal fun BoardRain(outlook: RainOutlook, tile: BoardTileSize) {
    val rain = validOutlook(outlook)
    val wide = tile.wide
    val small = tile.small
    val values = rain.nextMmH
    val peak = values?.maxOrNull()
    // 出典・要約・目盛を配置する高さを先に確保する。
    val reserved = when {
        wide && !small -> 116.dp
        wide -> 98.dp
        small -> 76.dp
        else -> 96.dp
    }
    val graphHeight = (tile.height - reserved * tile.scale).coerceIn(18.dp, 124.dp)
    val title = when {
        wide && !small -> 26.sp
        wide -> 20.sp
        small -> 17.sp
        else -> 20.sp
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (small) 1.dp else 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Text(rainSummary(rain), Modifier.weight(1f, fill = false).testTag("board_rain"),
                color = Color.White, fontSize = title, lineHeight = title,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (wide) Text(RAIN_UNIT, color = BoardCaption, fontSize = 14.sp, lineHeight = 16.sp)
        }
        if (!wide && peak != null) {
            Text("最大 $peak $RAIN_UNIT", color = BoardCaption, fontSize = 14.sp, lineHeight = 16.sp)
        }
        Column(Modifier.fillMaxWidth().testTag("board_rain_graph").semantics {
            contentDescription = rainDescription(values)
        }) {
            if (wide) RainLabels { index -> values?.get(index)?.toString() ?: "—" }
            if (values == null) {
                if (!wide) Text("—", Modifier.fillMaxWidth(), color = BoardCaption, textAlign = TextAlign.Center)
            } else {
                BoardRainBars(values, graphHeight, "board_rain_bar")
            }
            if (wide) RainLabels(::rainTick)
        }
        BoardCredit(YAHOO_CREDIT)
    }
}

@Composable
internal fun BoardRainBars(values: List<Double>, graphHeight: Dp, tagPrefix: String) {
    // 6本で共通の線形目盛。0は基線だけにし、正の値だけを描く。
    val ceiling = maxOf(1.0, values.maxOrNull() ?: 0.0)
    val pixel = with(LocalDensity.current) { 1.toDp() }
    Row(Modifier.fillMaxWidth().height(graphHeight)) {
        values.forEachIndexed { index, amount ->
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                if (amount > 0.0) {
                    val bar = graphHeight * (amount / ceiling).toFloat()
                    Spacer(Modifier.fillMaxWidth(.64f).height(maxOf(pixel, bar))
                        .background(Color(0xFF92C7EB)).testTag("${tagPrefix}_${(index + 1) * 10}"))
                }
            }
        }
    }
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Palette.Divider))
}

@Composable
private fun RainLabels(label: (Int) -> String) {
    Row(Modifier.fillMaxWidth()) {
        repeat(6) { index ->
            Text(label(index), Modifier.weight(1f), color = BoardCaption, fontSize = 13.sp,
                lineHeight = 16.sp, textAlign = TextAlign.Center)
        }
    }
}
