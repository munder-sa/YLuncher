package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val WeekdayFormat = DateTimeFormatter.ofPattern("EEEE", Locale.JAPAN)
private val WeekdayColor = Color(0xFFFF846B)

// BoardTileSize の idle は動画・音楽ともに false。音楽枠の日付サイズは維持する。
internal val LocalVideoBoard = staticCompositionLocalOf { false }

@Composable
internal fun BoardCalendar(date: LocalDate, tile: BoardTileSize, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(if (tile.wide) .32f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (tile.idle && !tile.small) 8.dp else 2.dp),
        ) {
            val caption = if (tile.small) 18.sp else 20.sp
            Text("${date.monthValue}月", Modifier.fillMaxWidth(), color = Color.White, fontSize = caption,
                lineHeight = caption, textAlign = TextAlign.Center)
            BoardNumber(date.dayOfMonth.toString(), when {
                tile.small -> 40
                tile.wide -> if (tile.large) 72 else 52
                tile.idle || LocalVideoBoard.current -> 52
                else -> 56
            })
            Text(date.format(WeekdayFormat), Modifier.fillMaxWidth(), color = WeekdayColor, fontSize = caption,
                lineHeight = caption, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        if (tile.wide) CalendarGrid(date, tile.room, tile.width, Modifier.weight(.68f))
    }
}

@Composable
private fun CalendarGrid(date: LocalDate, room: Dp, width: Dp, modifier: Modifier) {
    val first = date.withDayOfMonth(1)
    val offset = first.dayOfWeek.value % 7
    val weeks = (offset + date.lengthOfMonth() + 6) / 7
    // 低い音楽枠では月によって表示が切り替わらないよう、見出しと最大6週分を基準にする。
    val monthly = room >= 16.dp + 26.dp * 7
    val start = if (monthly) first.minusDays(offset.toLong())
        else date.minusDays(date.dayOfWeek.value % 7L)
    val rows = if (monthly) weeks else 1
    val cellWidth = (width - 16.dp).coerceAtLeast(0.dp) * .68f / 7
    val size = with(LocalDensity.current) {
        val preferred = if (monthly && room < 252.dp) 16f else 19f
        (cellWidth / 1.5f).toSp().value.coerceIn(12f, preferred).sp
    }
    Column(
        modifier.testTag(if (monthly) "board_month" else "board_week"),
        verticalArrangement = Arrangement.spacedBy(if (monthly && room < 252.dp) 2.dp else 6.dp),
    ) {
        Row {
            "日月火水木金土".forEachIndexed { index, label ->
                Text(label.toString(), Modifier.weight(1f), color = if (index == 0) WeekdayColor else BoardCaption,
                    fontSize = size, lineHeight = size, textAlign = TextAlign.Center)
            }
        }
        repeat(rows) { week ->
            Row {
                repeat(7) { column ->
                    val day = start.plusDays(week * 7L + column)
                    if (monthly && day.month != date.month) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val today = day == date
                        val cell = Modifier.weight(1f).testTag("board_day_$day").semantics {
                            selected = today
                            contentDescription = (if (today) "今日、" else "") +
                                "${day.monthValue}月${day.dayOfMonth}日${day.format(WeekdayFormat)}"
                        }
                        Text(
                            day.dayOfMonth.toString(),
                            if (today) cell.background(WeekdayColor, RoundedCornerShape(50)) else cell,
                            color = when {
                                today -> BoardBackground
                                day.month != date.month -> BoardCaption
                                column == 0 -> WeekdayColor
                                else -> Color.White
                            },
                            fontWeight = if (today) FontWeight.Bold else FontWeight.Normal,
                            fontSize = size, lineHeight = size * 1.2f, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
