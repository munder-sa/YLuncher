package com.gt8d.launcher.config

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

const val CONFIG_VERSION = 3
const val MAX_PANEL_APPS = 10
const val MAX_DOCK_APPS = 4

@Serializable
enum class SplitRatio(val label: String, val vendorValue: String) {
    R3_7("3:7", "3:7"),
    R4_6("4:6", "2:3"),
    R5_5("5:5", "1:1"),
    R6_4("6:4", "3:2"),
    R7_3("7:3", "7:3");

    companion object {
        val forPanel: List<SplitRatio> = listOf(R4_6, R5_5, R6_4)
    }
}

fun SplitRatio.displayWeights(): Pair<Float, Float> {
    val parts = label.split(":")
    val left = parts.getOrNull(0)?.toFloatOrNull()?.takeIf { it > 0f } ?: 1f
    val right = parts.getOrNull(1)?.toFloatOrNull()?.takeIf { it > 0f } ?: 1f
    return left to right
}

fun SplitRatio.allowedFor(left: Slot, right: Slot): Boolean =
    if (left is Slot.Panel || right is Slot.Panel) this in SplitRatio.forPanel else true

fun SplitRatio.mirrored(): SplitRatio = when (this) {
    SplitRatio.R3_7 -> SplitRatio.R7_3
    SplitRatio.R4_6 -> SplitRatio.R6_4
    SplitRatio.R5_5 -> SplitRatio.R5_5
    SplitRatio.R6_4 -> SplitRatio.R4_6
    SplitRatio.R7_3 -> SplitRatio.R3_7
}

@Serializable
enum class Side { Left, Right }

@Serializable
data class BootConfig(
    val waitForCar: Boolean = false,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class LauncherConfig(
    val version: Int = CONFIG_VERSION,
    val screenSets: List<ScreenSet>,
    val homeApps: List<String>,
    val panelApps: List<String>,
    val dockApps: List<String>,
    val idleApp: String,
    val link: LinkConfig = LinkConfig(),
    val gesture: GestureConfig = GestureConfig(),
    val boot: BootConfig = BootConfig(),
    val panelView: PanelView = PanelView.Apps,
    val dockMode: DockMode = DockMode.Auto,
    val appListPkgs: List<String>? = null,
    val lyricsEnabled: Boolean = false,
    // 既定のままなら従来の v3 と同じ形式で保存する。
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val boardEnabled: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val boardTab: BoardTab = BoardTab.Board,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val boardLayout: BoardLayout = BoardLayout(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val boardReduceMotion: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val boardArtworkColor: Boolean = false,
)

@Serializable
enum class DockMode { Auto, Manual }

@Serializable
enum class PanelView { Apps, Sets }

@Serializable
enum class BoardTab { Board, Apps, Sets }

@Serializable
enum class BoardWidget { Weather, Calendar, Rain, Forecast, Empty }

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BoardLayout(
    val wide: Boolean = false,
    val left: BoardWidget = BoardWidget.Weather,
    val right: BoardWidget = BoardWidget.Calendar,
    val single: BoardWidget = BoardWidget.Weather,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lowerLeft: BoardWidget = BoardWidget.Empty,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lowerRight: BoardWidget = BoardWidget.Empty,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lowerWide: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lowerSingle: BoardWidget = BoardWidget.Empty,
) {
    val lowerRow: BoardLayout
        get() = if (lowerWide) {
            BoardLayout(wide = true, single = lowerSingle)
        } else {
            BoardLayout(left = lowerLeft, right = lowerRight)
        }

    val hasLowerRow: Boolean
        get() = when {
            wide -> false
            lowerWide -> lowerSingle != BoardWidget.Empty
            else -> lowerLeft != BoardWidget.Empty || lowerRight != BoardWidget.Empty
        }

    // 下段の左右だけを更新し、横長の選択と配置は保持する。
    fun withLowerRow(row: BoardLayout): BoardLayout =
        copy(lowerLeft = row.left, lowerRight = row.right)

    fun swapped(): BoardLayout = copy(left = right, right = left)

    fun place(rightSlot: Boolean, widget: BoardWidget): BoardLayout {
        if (wide) return copy(single = widget)
        val opposite = if (rightSlot) left else right
        if (widget != BoardWidget.Empty && widget == opposite) return swapped()
        return if (rightSlot) copy(right = widget) else copy(left = widget)
    }

    val needsWeather: Boolean
        get() = if (wide) single.needsWeather else left.needsWeather || right.needsWeather

    fun needsWeatherFor(idle: Boolean): Boolean =
        needsWeather || (idle && hasLowerRow && lowerRow.needsWeather)
}

private val BoardWidget.needsWeather: Boolean
    get() = this == BoardWidget.Weather || this == BoardWidget.Rain || this == BoardWidget.Forecast

@Serializable
data class ScreenSet(
    val id: String,
    val left: Slot,
    val right: Slot,
    val ratio: SplitRatio = SplitRatio.R5_5,
    val appPairLabel: String? = null,
)

@Serializable
sealed interface Slot {
    @Serializable
    data class App(val pkg: String) : Slot

    @Serializable
    data object Panel : Slot
}

val ScreenSet.panelSide: Side? get() = when {
    left is Slot.Panel -> Side.Left
    right is Slot.Panel -> Side.Right
    else -> null
}
val ScreenSet.isValid: Boolean get() = !(left is Slot.Panel && right is Slot.Panel)
fun ScreenSet.slotAt(side: Side): Slot = if (side == Side.Left) left else right
fun ScreenSet.appPkgAt(side: Side): String? = (slotAt(side) as? Slot.App)?.pkg
fun ScreenSet.swapped(): ScreenSet =
    copy(left = right, right = left, ratio = ratio.mirrored(), appPairLabel = null)

@Serializable
data class LinkConfig(
    val mode: LinkMode = LinkMode.InAppSplit,
    // 保存データとの互換のため残す。振り分けには使わない。
    val chromeDomains: List<String> = listOf("accounts.google.com"),
    val browserPkg: String = "com.android.chrome",
)

@Serializable
enum class LinkMode {
    InAppSplit, // ブラウザで分割(保存名は維持)
    Chrome, // 全画面で開く(保存名は維持)
}

@Serializable
data class GestureConfig(
    val stripWidthPx: Int = 48,
    val glow: Boolean = true,
    val longPressMs: Int = 1000,
)
