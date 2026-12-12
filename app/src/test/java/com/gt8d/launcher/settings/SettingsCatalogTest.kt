package com.gt8d.launcher.settings

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.apps.AppCatalog
import com.gt8d.launcher.apps.AppCatalogSource
import com.gt8d.launcher.apps.AppCatalogState
import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.ui.apps.AppListEntry
import com.gt8d.launcher.ui.panel.AppInfo
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

internal class SettingsTestSource : AppCatalogSource {
    var lists = 0
    var fail = false
    var fixed: ComponentName? = null
    var entries = listOf(
        AppListEntry("alpha", "First", "A"),
        AppListEntry("alpha", "Second", "B"),
        AppListEntry("beta", "Main", "Z"),
        AppListEntry("gamma", "Main", "C"),
        AppListEntry(OwnPackages.PANEL_HOST, "Panel", "Panel"),
    )
    val names = mutableMapOf("alpha" to "Zoo", "beta" to "Apple", "gamma" to "Map")
    val labels = mutableListOf<String>()
    val icons = mutableListOf<String>()
    var image: ImageBitmap? = null

    override suspend fun entries(): List<AppListEntry> {
        lists++
        check(!fail)
        return entries
    }
    override suspend fun settings(entries: List<AppListEntry>) = fixed
    override suspend fun label(pkg: String, installed: Set<String>): String {
        labels += pkg
        return names[pkg] ?: pkg
    }
    override suspend fun info(pkg: String, installed: Set<String>): AppInfo {
        icons += pkg
        return AppInfo(pkg, names[pkg] ?: pkg, image, pkg in installed)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsCatalogTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val pm = shadowOf(app.packageManager)

    private fun register(pkg: String, launcher: Boolean): ComponentName {
        val component = ComponentName(pkg, "$pkg.Main")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
        })
        pm.addIntentFilterForActivity(component, if (launcher)
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        else IntentFilter(Settings.ACTION_SETTINGS).apply { addCategory(Intent.CATEGORY_DEFAULT) })
        app.sendBroadcast(Intent(Intent.ACTION_PACKAGE_ADDED, Uri.parse("package:$pkg")))
        shadowOf(Looper.getMainLooper()).idle()
        return component
    }

    @Test fun settingsFollowPackageBroadcasts_withoutRequestingAnIcon() {
        AppCatalogState(app, AppCatalog(app), Dispatchers.Unconfined).use { state ->
            state.resume()
            assertTrue(state.snapshot.value.ready)
            assertNull(state.snapshot.value.settings)
            val standard = register("standard", false)
            assertEquals(standard, state.snapshot.value.settings)
            assertFalse("standard" in state.snapshot.value.installed)
            val vendor = register("com.suding.settings", true)
            assertEquals(vendor, state.snapshot.value.settings)
            assertTrue(state.snapshot.value.infos.isEmpty())
            pm.removeActivity(vendor)
            pm.removePackage(vendor.packageName)
            app.sendBroadcast(Intent(Intent.ACTION_PACKAGE_REMOVED, Uri.parse("package:${vendor.packageName}")))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(standard, state.snapshot.value.settings)
            assertTrue(state.snapshot.value.infos.isEmpty())
            state.request(setOf("standard"))
            assertTrue("standard" in state.snapshot.value.infos)
        }
    }

    @Test fun changingOnlyTheFixedComponent_rejectsClicksFromThePreviousSnapshot() {
        val source = SettingsTestSource()
        AppCatalogState(source, Dispatchers.Unconfined).use { state ->
            state.resume()
            val previous = SettingsCatalog(state, state.snapshot.value, null, null, null)
            assertTrue(previous.canChange())
            source.fixed = ComponentName("alpha", "First")
            state.invalidate("alpha")
            assertFalse(previous.canChange())
            assertEquals(setOf("alpha", "beta", "gamma", OwnPackages.PANEL_HOST), previous.installed())
            assertEquals("alpha", previous.label("alpha"))
        }
    }
}
