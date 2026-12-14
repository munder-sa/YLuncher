package com.gt8d.launcher.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import com.gt8d.launcher.ui.layout.OneLineText
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.HiddenApps
import com.gt8d.launcher.apps.FrequentApp
import com.gt8d.launcher.apps.dockAppsFor
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.DockMode
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.config.MAX_DOCK_APPS
import com.gt8d.launcher.config.MAX_PANEL_APPS
import com.gt8d.launcher.ui.panel.AppInfo
import com.gt8d.launcher.ui.panel.BoardTabIcon
import com.gt8d.launcher.ui.panel.label
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette

@Composable
fun ListsScreen(
    config: LauncherConfig,
    onUpdate: ((LauncherConfig) -> LauncherConfig) -> Unit,
    labelFor: ((String) -> String)? = null,
    launchablePackages: (() -> List<String>)? = null,
    frequent: List<FrequentApp>? = AppGraph.frequentApps.collectAsState().value,
    usageAvailable: Boolean = AppGraph.usageAvailable.collectAsState().value,
    settingsApp: AppInfo? = null,
) {
    LaunchedEffect(Unit) { AppGraph.refreshFrequentApps() }
    val catalog = rememberSettingsCatalog(labelFor, launchablePackages)
    val settingsPkg = settingsApp?.pkg ?: catalog.settingsPkg
    val excluded = setOfNotNull(settingsPkg) + HiddenApps.packages
    SettingsAutoSaveNote()
    catalog.Status()
    var picking by remember { mutableStateOf<String?>(null) }
    fun apps(cfg: LauncherConfig, section: String): List<String> = when (section) {
        "home" -> cfg.homeApps
        "panel" -> cfg.panelApps
        else -> cfg.dockApps.filterNot { it in excluded }
    }
    fun limit(section: String): Int? = when (section) {
        "panel" -> MAX_PANEL_APPS
        "dock" -> MAX_DOCK_APPS
        else -> null
    }
    fun change(section: String, transform: (List<String>) -> List<String>) {
        if (!catalog.canChange()) return
        onUpdate { cfg ->
            val changed = transform(apps(cfg, section))
            when (section) {
                "home" -> cfg.copy(homeApps = changed)
                "panel" -> cfg.copy(panelApps = changed)
                else -> cfg.copy(dockApps = changed)
            }
        }
    }
    val section = picking
    if (section != null) {
        BackHandler { picking = null }
        SettingsButton("アプリの選択を戻る", "lists_${section}_pick_back") { picking = null }
        val current = if (section == "idle") emptyList() else apps(config, section)
        val max = limit(section)
        catalog.candidates(if (section == "dock") excluded else emptySet()).forEach { pkg ->
            SettingsRow(catalog.label(pkg), "lists_${section}_pick_$pkg", modifier = Modifier.fillMaxWidth(),
                enabled = pkg !in current && (max == null || current.size < max), onClick = {
                if (!catalog.canChange()) return@SettingsRow
                if (section == "idle") onUpdate { it.copy(idleApp = pkg) }
                else change(section) { DailySettings.add(it, pkg, max) }
                picking = null
            })
        }
        return
    }
    SettingsSection {
        Row(Modifier.fillMaxWidth().heightIn(min = Dims.MinTouch).background(Palette.Panel)
            .testTag("lists_board_enabled")
            .toggleable(config.boardEnabled, role = Role.Switch) { enabled ->
                onUpdate { it.copy(boardEnabled = enabled) }
            }
            .padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                OneLineText("新しいパネル")
                Text("オンにすると、横広のホーム右側は再生専用になります。分割画面ではボードのウィジェットを編集できます。オフで従来の表示に戻ります。",
                    color = Palette.Muted, fontSize = Dims.BodyText)
            }
            Switch(config.boardEnabled, onCheckedChange = null)
        }
        if (config.boardEnabled) {
            BoardTabLegend()
            BoardSwitchRow("動きを減らす", "lists_board_reduce_motion", config.boardReduceMotion) { reduce ->
                onUpdate { latest ->
                    if (!latest.boardEnabled || latest.boardReduceMotion == reduce) latest
                    else latest.copy(boardReduceMotion = reduce)
                }
            }
            BoardSwitchRow("曲の色", "lists_board_artwork_color", config.boardArtworkColor) { enabled ->
                onUpdate { latest ->
                    if (!latest.boardEnabled || latest.boardArtworkColor == enabled) latest
                    else latest.copy(boardArtworkColor = enabled)
                }
            }
        }
    }
    val autoDock = config.dockMode == DockMode.Auto
    val dock = if (autoDock) dockAppsFor(config.dockMode, config.dockApps, frequent, catalog.installed(), excluded)
        else apps(config, "dock")
    if (catalog.editable) catalog.request((config.panelApps + dock + config.idleApp).toSet())
    listOf("panel" to "パネルのアイコン", "dock" to "ドックのアプリ").forEach { (key, title) ->
        val list = if (key == "dock") dock else config.panelApps
        val prefix = "lists_${key}_"
        val auto = key == "dock" && autoDock
        SettingsSection(title) {
            if (key == "dock") {
                SettingsSegments(listOf("自動(よく使う)" to "lists_dock_mode_auto",
                    "自分で選ぶ" to "lists_dock_mode_manual"),
                    if (auto) 0 else 1, { selected ->
                        if (catalog.canChange()) onUpdate { it.copy(dockMode = if (selected == 0) DockMode.Auto else DockMode.Manual) }
                    }, enabled = catalog.editable)
            }
            if (auto) {
                if (!usageAvailable) Text("使用状況へのアクセスを許可すると、よく使うアプリが並びます",
                    color = Palette.Muted, fontSize = Dims.BodyText)
                list.forEachIndexed { index, pkg ->
                    Row(Modifier.fillMaxWidth().background(Palette.Panel).padding(16.dp)
                        .testTag("lists_dock_auto_row_$pkg"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OneLineText("${index + 1}. ${catalog.label(pkg)}", Modifier.weight(1f), fontSize = Dims.BodyText)
                        val count = frequent?.firstOrNull { it.pkg == pkg }?.count
                        OneLineText(count?.let { "7日で $it 回" } ?: "記録なし",
                            color = Palette.Muted, fontSize = Dims.BodyText)
                    }
                }
            } else list.forEachIndexed { index, pkg ->
                Column(Modifier.fillMaxWidth().background(Palette.Panel).padding(16.dp).testTag("${prefix}row_$pkg")) {
                    OneLineText(catalog.label(pkg), fontSize = Dims.BodyText)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsButton("▲", "${prefix}up_$pkg", enabled = catalog.editable && index > 0) { change(key) { DailySettings.moveUp(it, pkg) } }
                        SettingsButton("▼", "${prefix}down_$pkg", enabled = catalog.editable && index < list.lastIndex) { change(key) { DailySettings.moveDown(it, pkg) } }
                        SettingsButton("削除", "${prefix}remove_$pkg", kind = SettingsButtonKind.Danger, enabled = catalog.editable) { change(key) { DailySettings.remove(it, pkg) } }
                    }
                }
            }
        }
        if (!auto) {
            val max = limit(key)
            val full = max != null && list.size >= max
            SettingsButton("追加", "${prefix}add", Modifier.fillMaxWidth(), enabled = catalog.editable && !full) { picking = key }
            if (full) Text("最大 $max 個まで", color = Palette.Muted, fontSize = Dims.BodyText)
        }
        if (key == "dock" && settingsPkg != null) {
            Row(Modifier.fillMaxWidth().padding(16.dp).testTag("lists_dock_settings_row")) {
                OneLineText("設定", Modifier.weight(1f), fontSize = Dims.BodyText)
                OneLineText("固定", color = Palette.Muted, fontSize = Dims.BodyText)
            }
        }
    }
    Text("停止中に表示するアプリ", Modifier.padding(vertical = 8.dp), color = Palette.Muted, fontSize = Dims.BodyText)
    OneLineText(catalog.label(config.idleApp), Modifier.testTag("lists_idle_row_${config.idleApp}"), fontSize = Dims.BodyText)
    SettingsButton("変更", "lists_idle_change", Modifier.fillMaxWidth(), enabled = catalog.editable) { picking = "idle" }
}

@Composable
private fun BoardSwitchRow(label: String, tag: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Dims.MinTouch).background(Palette.Panel)
        .testTag(tag)
        .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
        .padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).padding(end = 8.dp), color = Color.White, fontSize = Dims.BodyText)
        Switch(checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoardTabLegend() {
    FlowRow(
        Modifier.fillMaxWidth().background(Palette.Panel).testTag("lists_board_legend")
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (tab in BoardTab.entries) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BoardTabIcon(tab, Color.White, Modifier.testTag("lists_board_icon_${tab.name.lowercase()}"), compact = true)
                Text(tab.label, Modifier.width(IntrinsicSize.Max), color = Color.White, fontSize = 16.sp)
            }
        }
    }
}
