package com.gt8d.launcher.apps

import android.app.Application
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal typealias FrequentRefresherFactory =
    (Application, (List<FrequentApp>?, Boolean) -> Unit) -> FrequentAppsRefresher

/** 更新と差し替えは AppGraph のロック内から呼ぶ。 */
internal class FrequentAppsOwner {
    private val _frequentApps = MutableStateFlow<List<FrequentApp>?>(null)
    val frequentApps = _frequentApps.asStateFlow()
    private val _usageAvailable = MutableStateFlow(false)
    val usageAvailable = _usageAvailable.asStateFlow()
    private var refresher: FrequentAppsRefresher? = null
    private var testFactory: FrequentRefresherFactory? = null
    private var testOverride = false

    fun refresh(app: Application) {
        if (testOverride) return
        val current = refresher ?: createRefresher(app).also { refresher = it }
        current.refresh()
    }

    fun onApplicationChanged() {
        discardRefresher()
        if (!testOverride) publish(null, false)
    }

    fun resetForTest(factory: FrequentRefresherFactory? = testFactory) {
        discardRefresher()
        testFactory = factory
        testOverride = false
        publish(null, false)
    }

    fun setForTest(ranked: List<FrequentApp>?, available: Boolean) {
        discardRefresher()
        testOverride = true
        publish(ranked, available)
    }

    private fun discardRefresher() {
        refresher?.close()
        refresher = null
    }

    // 更新結果の公開と close は Refresher のロックで直列化される。ここで AppGraph のロックは取らない。
    private fun publish(ranked: List<FrequentApp>?, available: Boolean) {
        _usageAvailable.value = available
        _frequentApps.value = ranked
    }

    private fun createRefresher(app: Application): FrequentAppsRefresher {
        testFactory?.let { return it(app, ::publish) }
        val history = UsageHistory(app)
        val launchLog = LaunchLog(File(app.filesDir, "launch_log.tsv"))
        val catalog = AppCatalog(app)
        return FrequentAppsRefresher(
            available = { history.available() },
            launchesSince = { since -> history.launchesSince(since)?.let { launchLog.merge(it, since) } },
            eligible = {
                val excluded = setOfNotNull(app.packageName, OwnPackages.PANEL_HOST,
                    settingsComponent(app.packageManager)?.packageName) + HiddenApps.packages
                catalog.installed() - excluded
            },
            publish = ::publish,
        )
    }
}
