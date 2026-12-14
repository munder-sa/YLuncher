package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.SignalWifi0Bar
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.NetworkWifi1Bar
import androidx.compose.material.icons.filled.NetworkWifi2Bar
import androidx.compose.material.icons.filled.NetworkWifi3Bar
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.config.MAX_DOCK_APPS
import com.gt8d.launcher.ui.layout.PanelLayout
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette

private val DockTouch = 64.dp
private val DockAppIcon = 58.dp
private val DockActionIcon = 28.dp
private val StatusRowHeight = 32.dp
private val StatusIcon = 26.dp
private val StatusRowGap = 8.dp

val WifiBars = SemanticsPropertyKey<Int>("WifiBars")
val CellBars = SemanticsPropertyKey<Int>("CellBars")

@Composable
internal fun BoardDock(state: PanelState, actions: PanelActions, showHome: Boolean) {
    val quick = LocalBoardQuick.current
    Dock(
        state.dockStatus, state.dockApps, state.showCar, showHome, actions.onHome,
        actions.onCar, actions.onAppList, actions.onAppListLongPress, actions.onLaunch,
        state.settingsApp, actions.onSettings, onQuickSettings = quick?.toggle, quickOpen = quick?.open == true,
    )
}

// 既存の位置引数と末尾ラムダは引き続き端末設定に渡す。
@Composable
fun Dock(
    status: DockStatus,
    dockApps: List<AppInfo>,
    showCar: Boolean,
    showHome: Boolean,
    onHome: () -> Unit,
    onCar: () -> Unit,
    onAppList: () -> Unit,
    onAppListLongPress: () -> Unit,
    onLaunch: (String) -> Unit,
    settingsApp: AppInfo? = null,
    onSettings: () -> Unit = {},
) = Dock(
    status, dockApps, showCar, showHome, onHome, onCar, onAppList, onAppListLongPress,
    onLaunch, settingsApp, onSettings, onQuickSettings = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Dock(
    status: DockStatus,
    dockApps: List<AppInfo>,
    showCar: Boolean,
    showHome: Boolean,
    onHome: () -> Unit,
    onCar: () -> Unit,
    onAppList: () -> Unit,
    onAppListLongPress: () -> Unit,
    onLaunch: (String) -> Unit,
    settingsApp: AppInfo? = null,
    onSettings: () -> Unit = {},
    onQuickSettings: (() -> Unit)?,
    quickOpen: Boolean = false,
) {
    Column(
        modifier = Modifier.width(PanelLayout.DOCK_DP.dp).testTag("dock"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        val entry = if (onQuickSettings == null) Modifier else Modifier
            .clickable(role = Role.Button, onClick = onQuickSettings)
            .semantics {
                contentDescription = "クイック設定"
                stateDescription = if (quickOpen) "開いています" else "閉じています"
            }
        Surface(
            color = Palette.Background1,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(StatusRowHeight * 2 + StatusRowGap)
                .testTag("dock_status").then(entry),
        ) {
            DockStatusCard(status)
        }
        BoardQuickBackground(Modifier.fillMaxWidth().weight(1f, fill = false)) { apps ->
            Surface(
                color = Palette.Background1,
                shape = RoundedCornerShape(16.dp),
                modifier = apps.testTag("dock_apps"),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val visibleApps = dockApps.take(MAX_DOCK_APPS).filter { it.installed }
                    for (app in visibleApps) {
                        DockAppButton(
                            app = app,
                            onLaunch = onLaunch,
                        )
                    }

                    if (settingsApp != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(DockTouch)
                                .clickable(onClick = onSettings)
                                .semantics { contentDescription = "設定" }.testTag("dock_settings"),
                        ) {
                            if (settingsApp.icon != null) {
                                Image(settingsApp.icon, null, Modifier.size(DockAppIcon))
                            } else {
                                Icon(Icons.Default.Settings, null, Modifier.size(DockActionIcon)
                                    .testTag("dock_settings_fallback"), tint = Color.White)
                            }
                        }
                    }

                    if (showHome) {
                        DockIconButton(
                            icon = Icons.Default.Home,
                            contentDescription = "ホーム",
                            tag = "dock_home",
                            onClick = onHome,
                        )
                    }

                    if (showCar) {
                        DockIconButton(
                            icon = Icons.Default.DirectionsCar,
                            contentDescription = "車",
                            tag = "dock_car",
                            onClick = onCar,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(DockTouch)
                            .combinedClickable(
                                onClick = onAppList,
                                onLongClick = onAppListLongPress,
                            )
                            .testTag("dock_applist"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "アプリ一覧",
                            tint = Color.White,
                            modifier = Modifier.size(DockActionIcon),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockStatusCard(status: DockStatus) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(StatusRowGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (status.cell != CellIndicator.Unavailable) {
            Row(
                modifier = Modifier.height(StatusRowHeight).testTag("dock_cell_row"),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockCell(status.cell)
            }
        }
        Row(
            modifier = Modifier.height(StatusRowHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val bars = (status.wifi as? WifiIndicator.Connected)?.bars ?: -1
            Icon(
                imageVector = when (status.wifi) {
                    WifiIndicator.Off -> Icons.Default.SignalWifiOff
                    WifiIndicator.Disconnected -> Icons.Default.SignalWifi0Bar
                    is WifiIndicator.Connected -> when (bars) {
                        0 -> Icons.Default.SignalWifi0Bar
                        1 -> Icons.Default.NetworkWifi1Bar
                        2 -> Icons.Default.NetworkWifi2Bar
                        3 -> Icons.Default.NetworkWifi3Bar
                        else -> Icons.Default.SignalWifi4Bar
                    }
                },
                contentDescription = when (status.wifi) {
                    WifiIndicator.Off -> "Wi-Fi オフ"
                    WifiIndicator.Disconnected -> "Wi-Fi 未接続"
                    is WifiIndicator.Connected -> "Wi-Fi 強さ $bars/4"
                },
                tint = if (bars >= 0) Color.White else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(StatusIcon).testTag("dock_wifi")
                    .semantics { this[WifiBars] = bars },
            )
            if (status.bluetoothOn != null) {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = "Bluetooth",
                    tint = if (status.bluetoothOn) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(StatusIcon).testTag("dock_bt"),
                )
            }
        }
    }
}

@Composable
private fun DockCell(cell: CellIndicator) {
    val bars = (cell as? CellIndicator.Signal)?.bars ?: -1
    val modifier = Modifier.size(StatusIcon).testTag("dock_cell").semantics { this[CellBars] = bars }
    when (cell) {
        CellIndicator.Unavailable -> Unit
        CellIndicator.Airplane -> Icon(Icons.Default.AirplanemodeActive, "機内モード", modifier, tint = Color.White)
        CellIndicator.NoSim, is CellIndicator.Signal -> {
            val slashed = cell == CellIndicator.NoSim
            val iconBars = if (slashed) 0 else bars
            val description = when {
                slashed -> "SIM なし"
                bars == 0 -> "モバイル通信 圏外"
                else -> "モバイル通信 強さ $bars/4" + ((cell as? CellIndicator.Signal)?.label?.let { " $it" } ?: "")
            }
            Image(
                imageVector = remember(iconBars, slashed) { cellSignalIcon(iconBars, slashed) },
                contentDescription = description,
                modifier = modifier,
            )
            if (cell is CellIndicator.Signal && cell.label != null) {
                Text(cell.label, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = Color.White, modifier = Modifier.testTag("dock_cell_label"))
            }
        }
    }
}

@Composable
private fun DockAppButton(
    app: AppInfo,
    onLaunch: (String) -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(DockTouch)
            .clickable { onLaunch(app.pkg) }
            .semantics { contentDescription = app.label }
            .testTag("dock_app_${app.pkg}"),
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                modifier = Modifier.size(DockAppIcon),
            )
        } else {
            val initial = app.label.firstOrNull()?.toString() ?: "?"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(DockAppIcon)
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
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(DockTouch)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(DockActionIcon),
        )
    }
}
