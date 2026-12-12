package com.gt8d.launcher.link

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.notice.Notice
import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.config.LinkConfig
import com.gt8d.launcher.config.Side
import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.split.SplitMode
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.split.VendorBridge
import com.gt8d.launcher.time.ElapsedClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class LinkEntryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            DiagLog.d("Link", "recreated; link discarded")
            finish()
            return
        }
        var url: String? = null
        try {
            val receivedAt = ElapsedClock.nowMs()
            val homeFront = RecentFront.isFront(AppGraph.homeResumed, AppGraph.homePausedAtMs, receivedAt)
            val panelFront = RecentFront.isFront(AppGraph.panelInSplit, AppGraph.panelSplitPausedAtMs, receivedAt)
            val incoming = intent?.dataString ?: run {
                finish()
                return
            }
            url = incoming
            val ref = LinkRouter.referrerPackage(referrer?.toString())
            val pair = AppGraph.runner.lastOpenedPair
            val startedAt = AppGraph.runner.lastReadyAtMs ?: AppGraph.runner.lastOpenedAtMs
            val clues = FrontClues(
                homeResumed = homeFront,
                panelInSplit = panelFront,
                lastPair = pair,
                otherForegroundAfterLastPair = false,
                referrer = ref,
                panelSide = when (AppGraph.panelPlacement.value) {
                    PanelPlacement.Left -> Side.Left
                    PanelPlacement.Right -> Side.Right
                    PanelPlacement.Full, null -> null
                },
            )
            val flow = AppGraph.configForHome
            val history = CompletableDeferred<Boolean?>()
            val deadline = receivedAt + CONFIG_WAIT_MS
            if (pair != null && startedAt != null && LinkRouter.needsHistory(homeFront, panelFront, pair, ref)) {
                AppGraph.watcher.readAsync(startedAt, receivedAt, valid = {
                    !isDestroyed && !isFinishing && ElapsedClock.nowMs() < deadline
                }) { result ->
                    history.complete(result?.packages?.any {
                        it != pair.first && it != pair.second && !OwnPackages.isOwn(it) &&
                            it != VendorBridge.VENDOR_PKG
                    })
                }
            } else {
                history.complete(false)
            }
            lifecycleScope.launch {
                var config = flow.value?.link
                withTimeoutOrNull(deadline - ElapsedClock.nowMs()) {
                    if (config == null) config = flow.filterNotNull().first().link
                    history.await()
                }
                if (isDestroyed || isFinishing) return@launch
                val link = config ?: LinkConfig()
                val other = if (history.isCompleted) history.await() else null
                if (other == null) {
                    openWithConfig(incoming, link)
                    finish()
                } else {
                    routeAndOpen(incoming, link, clues.copy(otherForegroundAfterLastPair = other))
                }
            }
        } catch (e: Exception) {
            DiagLog.d("Link", "entry failed: $e")
            url?.let { incoming -> openWithConfig(incoming, LinkConfig()) }
            finish()
        }
    }

    private fun routeAndOpen(incoming: String, config: LinkConfig, clues: FrontClues) {
        var sent = false
        try {
            val browser = BrowserChooser.choose(config.browserPkg, BrowserChooser.installedBrowsers(packageManager))
            if (browser == null) {
                DiagLog.d("Link", "no browser")
                AppGraph.noticeOverlay.show(Notice.NoBrowser)
                return
            }
            val front = LinkRouter.detectFront(clues, packageName, browser)
            val route = LinkRouter.route(incoming, config.copy(browserPkg = browser),
                front, AppGraph.selector.current() == SplitMode.Vendor)
            DiagLog.d("Link", "front=$front route=$route ref=${clues.referrer}")
            val context = applicationContext
            val sendView = {
                if (!sent) {
                    sent = true
                    openBrowser(context, incoming, browser)
                }
            }
            when (route) {
                LinkRoute.FullscreenBrowser -> sendView()
                is LinkRoute.SplitWithBrowser -> {
                    val left = if (route.browserSide == Side.Left) browser else route.app
                    val right = if (route.browserSide == Side.Left) route.app else browser
                    if (!AppGraph.runner.openForLink(left, right, onReady = sendView, onNotSplit = sendView)) {
                        sendView()
                    }
                }
            }
        } catch (e: Exception) {
            DiagLog.d("Link", "entry failed: $e")
            if (!sent) {
                sent = true
                openWithConfig(incoming, config)
            }
        } finally {
            finish()
        }
    }

    private fun openWithConfig(url: String, config: LinkConfig) {
        runCatching {
            val browser = BrowserChooser.choose(config.browserPkg, BrowserChooser.installedBrowsers(packageManager))
            if (browser == null) {
                DiagLog.d("Link", "no browser")
                AppGraph.noticeOverlay.show(Notice.NoBrowser)
            }
            else openBrowser(applicationContext, url, browser)
        }.onFailure { DiagLog.d("Link", "browser lookup failed: $it") }
    }

    companion object {
        const val CONFIG_WAIT_MS = 1_500L
        private fun openBrowser(context: Context, url: String, browser: String) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .setPackage(browser).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                DiagLog.d("Link", "browser VIEW failed: $it")
                AppGraph.noticeOverlay.show(Notice.BrowserFailed)
            }
        }
    }
}
