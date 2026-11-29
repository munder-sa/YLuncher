package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.gt8d.launcher.ui.layout.PanelLayout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette

private val CellSize = PanelLayout.CELL_DP.dp
private val CellGap = PanelLayout.GAP_DP.dp
private val GridIconSize = 58.dp

private sealed interface GridCell {
    data class App(val info: AppInfo) : GridCell
    data class Add(val onClick: () -> Unit) : GridCell
}

@Composable
fun IconGrid(
    apps: List<AppInfo>,
    columns: Int? = null,
    onLaunch: (String) -> Unit,
    onAdd: (() -> Unit)?,
    modifier: Modifier = Modifier.testTag("icon_grid"),
    page: Int = 0,
    onPageSettled: (Int) -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val safeColumns = columns?.coerceAtLeast(1) ?: PanelLayout.columns(maxWidth.value)
        val cells = buildList {
            apps.forEach { add(GridCell.App(it)) }
            if (onAdd != null) add(GridCell.Add(onAdd))
        }

        if (cells.isEmpty()) return@BoxWithConstraints
        val pageCells = cells.chunked(safeColumns * 2)
        val pages = pageCells.size
        val pagerState = rememberPagerState(initialPage = page.coerceIn(0, pages - 1)) { pages }
        val settledCallback = rememberUpdatedState(onPageSettled)
        LaunchedEffect(page, pages) {
            pagerState.scrollToPage(page.coerceIn(0, pages - 1))
            if (pages > 1) {
                snapshotFlow { pagerState.settledPage }.distinctUntilChanged().drop(1).collect {
                    settledCallback.value(it)
                }
            }
        }
        if (pages == 1) {
            GridRows(cells, safeColumns, onLaunch)
        } else {
            Column {
                HorizontalPager(state = pagerState,
                    modifier = Modifier.fillMaxWidth().height(CellSize * 2 + CellGap).testTag("icon_pager"),
                    verticalAlignment = Alignment.Top,
                ) { index -> GridRows(pageCells[index], safeColumns, onLaunch) }
                Spacer(Modifier.height(CellGap))
                Row(Modifier.fillMaxWidth().height(24.dp).testTag("icon_pager_dots")
                    .semantics { contentDescription = "ページ ${pagerState.currentPage + 1}/$pages" },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    repeat(pages) { index ->
                        Box(Modifier.size(8.dp).clip(CircleShape).background(
                            Color.White.copy(alpha = if (index == pagerState.currentPage) 1f else 0.4f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun GridRows(cells: List<GridCell>, safeColumns: Int, onLaunch: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CellGap),
    ) {
        for (row in cells.chunked(safeColumns)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CellGap),
            ) {
                for (cell in row) {
                    Box(
                        modifier = Modifier.size(CellSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (cell) {
                            is GridCell.App -> AppCell(app = cell.info, onLaunch = onLaunch)
                            is GridCell.Add -> AddCell(onAdd = cell.onClick)
                        }
                    }
                }
                repeat(safeColumns - row.size) {
                    Spacer(modifier = Modifier.size(CellSize))
                }
            }
        }
    }
}

@Composable
private fun AppCell(
    app: AppInfo,
    onLaunch: (String) -> Unit,
) {
    val tag = if (app.installed) "icon_${app.pkg}" else "missing_${app.pkg}"
    val labelText = if (app.installed) app.label else "${app.label}(アプリが見つかりません)"
    val alpha = if (app.installed) 1f else 0.4f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(CellSize)
            .semantics { contentDescription = labelText }
            .clickable {
                if (app.installed) {
                    onLaunch(app.pkg)
                }
            }
            .padding(8.dp)
            .alpha(alpha)
            .testTag(tag),
    ) {
        if (app.icon != null) {
            val colorFilter = if (app.installed) {
                null
            } else {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            }
            Image(
                bitmap = app.icon,
                contentDescription = null,
                colorFilter = colorFilter,
                modifier = Modifier.size(GridIconSize),
            )
        } else {
            val initial = app.label.firstOrNull()?.toString() ?: "?"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(GridIconSize)
                    .clip(CircleShape)
                    .background(Palette.Panel),
            ) {
                Text(
                    text = initial,
                    fontSize = Dims.BodyText,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun AddCell(
    onAdd: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(CellSize)
            .clickable { onAdd() }
            .padding(8.dp)
            .testTag("icon_add"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(GridIconSize)
                .clip(CircleShape)
                .background(Palette.Panel),
        ) {
            Text(
                text = "＋",
                fontSize = Dims.BodyText,
                fontWeight = FontWeight.Bold,
                color = Palette.PanelAccent,
            )
        }
    }
}
