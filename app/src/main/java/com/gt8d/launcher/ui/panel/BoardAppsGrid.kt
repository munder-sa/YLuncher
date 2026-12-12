package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.ui.apps.AppListEntry
import com.gt8d.launcher.ui.layout.OneLineText
import com.gt8d.launcher.ui.layout.PanelLayout
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette

internal fun boardAppEntries(entries: List<AppListEntry>, panelApps: List<String>): List<AppListEntry> {
    // 登録順はパッケージ単位。同じ順位の起動先と登録外のアプリは一覧の順を保つ。
    val rank = panelApps.distinct().withIndex().associate { it.value to it.index }
    return entries.filter { it.pkg.isNotBlank() && it.cls.isNotBlank() }
        .distinctBy { it.pkg to it.cls }
        .sortedBy { rank[it.pkg] ?: Int.MAX_VALUE }
}

@Composable
internal fun BoardAppsGrid(
    entries: List<AppListEntry>,
    panelApps: List<String>,
    gridState: LazyGridState,
    iconFor: (String) -> ImageBitmap?,
    onLaunch: (AppListEntry) -> Unit,
) {
    val ordered = remember(entries, panelApps) { boardAppEntries(entries, panelApps) }
    if (ordered.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("起動できるアプリがありません", color = Palette.Muted, fontSize = 16.sp)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(Dims.MinTouch),
        state = gridState,
        modifier = Modifier.fillMaxSize().testTag("board_apps_grid"),
        verticalArrangement = Arrangement.spacedBy(PanelLayout.GAP_DP.dp),
    ) {
        items(ordered, key = { "${it.pkg}/${it.cls}" }) { entry ->
            val label = entry.label.ifBlank { entry.pkg }
            val icon = iconFor(entry.pkg)
            Column(
                Modifier.fillMaxWidth().heightIn(min = Dims.MinTouch).clip(BoardShape)
                    .clickable(role = Role.Button) { onLaunch(entry) }
                    .testTag("board_app_${entry.pkg}/${entry.cls}")
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                if (icon != null) {
                    Image(icon, null, Modifier.size(58.dp).testTag("board_icon_${entry.pkg}/${entry.cls}"))
                } else {
                    Box(
                        Modifier.size(58.dp).background(Palette.Panel, CircleShape).clearAndSetSemantics {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label.take(1), color = Color.White, fontSize = Dims.BodyText, fontWeight = FontWeight.Bold)
                    }
                }
                OneLineText(label, fontSize = 16.sp)
            }
        }
    }
}
