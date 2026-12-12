package com.gt8d.launcher.settings

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.AppCatalogSnapshot
import com.gt8d.launcher.apps.AppCatalogState
import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette

@Composable
internal fun rememberSettingsCatalog(
    labelFor: ((String) -> String)?,
    launchablePackages: (() -> List<String>)?,
    iconFor: ((String) -> ImageBitmap?)? = null,
): SettingsCatalog {
    // 一覧と名前を差し替えた画面は AppGraph の初期化を必要としない。
    if (labelFor != null && launchablePackages != null) {
        return SettingsCatalog(null, AppCatalogSnapshot(ready = true), labelFor, launchablePackages, iconFor)
    }
    val catalog = AppGraph.appCatalogState
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(catalog, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) catalog.resume()
        }
        // RESUMED なら addObserver で初回の ON_RESUME も受け取る。
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) catalog.resume()
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val snapshot by key(catalog) { catalog.snapshot.collectAsStateWithLifecycle() }
    return SettingsCatalog(catalog, snapshot, labelFor, launchablePackages, iconFor)
}

private val AppCatalogSnapshot.current get() = ready && !loading && failure == null

internal class SettingsCatalog(
    private val state: AppCatalogState?,
    private val apps: AppCatalogSnapshot,
    private val labelFor: ((String) -> String)?,
    private val launchablePackages: (() -> List<String>)?,
    private val iconFor: ((String) -> ImageBitmap?)?,
) {
    val settingsPkg = apps.settings?.packageName
    val editable = apps.current
    fun installed() = launchablePackages?.invoke()?.toSet() ?: apps.installed
    fun label(pkg: String) = labelFor?.invoke(pkg) ?: apps.label(pkg) ?: pkg
    fun icon(pkg: String) = if (iconFor != null) iconFor(pkg) else apps.infos[pkg]?.icon

    // パッケージ変更通知から次の描画までに、古い候補や除外条件で保存しない。
    fun canChange(): Boolean {
        val latest = state?.snapshot?.value ?: return editable
        return editable && latest.current && apps.settings == latest.settings && apps.installed == latest.installed
    }

    @Composable
    fun request(packages: Set<String>, icons: Boolean = false) {
        val needIcons = icons && iconFor == null
        if (state != null && (labelFor == null || needIcons)) {
            LaunchedEffect(state, packages, needIcons) { state.request(packages, needIcons) }
        }
    }

    @Composable
    fun Status() {
        if (!editable) {
            if (!apps.loading && apps.failure != null) {
                Text("アプリ一覧を取得できませんでした", color = Palette.Danger, fontSize = Dims.BodyText)
            } else Text("読み込み中", color = Palette.Muted, fontSize = Dims.BodyText)
        }
    }

    @Composable
    fun candidates(excluded: Set<String> = emptySet()): List<String> {
        if (!editable) return emptyList()
        val ownPkg = LocalContext.current.packageName
        val packages = installed() - ownPkg - OwnPackages.PANEL_HOST - excluded
        request(packages)
        // 起動先名は使わず、全件のアプリ名が揃ってから一度に並べる。
        if (labelFor == null && packages.any { it.isNotBlank() && apps.label(it) == null }) {
            Text("読み込み中", color = Palette.Muted, fontSize = Dims.BodyText)
            return emptyList()
        }
        return packages.sortedBy(::label)
    }
}
