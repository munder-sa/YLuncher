package com.gt8d.launcher.sets

import com.gt8d.launcher.notice.Notice
import com.gt8d.launcher.pip.PipDetector
import com.gt8d.launcher.apps.MapsFreeDrive
import com.gt8d.launcher.apps.MapsFreeDriveRedirects
import com.gt8d.launcher.apps.SplitRedirect
import com.gt8d.launcher.apps.SplitRedirects

import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.config.ScreenSet
import com.gt8d.launcher.config.Slot
import com.gt8d.launcher.config.Side
import com.gt8d.launcher.config.SplitRatio
import com.gt8d.launcher.config.swapped
import com.gt8d.launcher.curtain.CurtainController
import com.gt8d.launcher.curtain.CurtainTarget
import com.gt8d.launcher.curtain.CurtainView
import com.gt8d.launcher.curtain.HideReason
import com.gt8d.launcher.foreground.ForegroundEvents
import com.gt8d.launcher.foreground.ForegroundEventsUnavailableException
import com.gt8d.launcher.foreground.ForegroundWatcher
import com.gt8d.launcher.foreground.ForegroundPoll
import com.gt8d.launcher.foreground.DelayedHistory
import com.gt8d.launcher.foreground.ResumeEvent
import com.gt8d.launcher.foreground.WarmTracker
import com.gt8d.launcher.foreground.foregroundPkgsSince
import com.gt8d.launcher.split.ActivityLauncher
import com.gt8d.launcher.split.DirectSplitClient
import com.gt8d.launcher.split.DirectSplitOutcome
import com.gt8d.launcher.split.DirectSplitPending
import com.gt8d.launcher.split.DirectSplitResult
import com.gt8d.launcher.split.DirectSplitRunner
import com.gt8d.launcher.split.DirectSplitScript
import com.gt8d.launcher.split.FailReason
import com.gt8d.launcher.split.LaunchResult
import com.gt8d.launcher.split.LaunchSpec
import com.gt8d.launcher.split.SplitLauncher
import com.gt8d.launcher.split.SplitMode
import com.gt8d.launcher.split.SplitModeSelector
import com.gt8d.launcher.split.SplitModeState
import com.gt8d.launcher.split.SplitModeStore
import com.gt8d.launcher.time.FakeScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.split.StockLauncherWarmup
import com.gt8d.launcher.split.StockLauncherWarmupState

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class SetRunnerTest {
    private class FakePip(vararg packages: String) : PipDetector {
        val pinned = packages.toMutableSet()
        val expanded = mutableListOf<String>()
        val actions = mutableListOf<String>()
        var pauseIfPlaying: (String) -> Boolean = { false }
        var playPackage: (String) -> Unit = {}
        var expandSent = true

        override fun isInPip(pkg: String) = pkg in pinned
        override fun expand(pkg: String): Boolean {
            actions.add("expand $pkg")
            expanded.add(pkg)
            return expandSent
        }
    }

    @Test fun pip_noPinnedApp_opensImmediatelyWithoutExpanding() {
        val pip = FakePip("com.gt8d.launcher.panel", "maps")
        val e = TestEnv(pip = pip)
        e.runner.open(1)
        assertTrue(pip.expanded.isEmpty())
        assertEquals(listOf(SplitCall("youtube", "com.gt8d.launcher.panel", SplitRatio.R6_4)), e.vendor.calls)
        assertTrue(e.curtain.isShowing)
        resumePanelApp(e, "youtube")
        assertTrue(pip.actions.isEmpty())
    }

    private fun playingPipEnv(direct: Boolean = false) = TestEnv(pip = FakePip("youtube")).apply {
        directAvailable = direct
        pip.pauseIfPlaying = { it == "youtube" }
    }

    private fun TestEnv.clearPip() {
        pip.pinned.clear()
        scheduler.advanceBy(100)
    }

    @Test fun pip_direct_pausesBeforeExpandAndResumesOnceOnOk() {
        val e = playingPipEnv(direct = true)
        e.runner.open(1)
        assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
        assertTrue(e.directClient.scripts.isEmpty())
        e.clearPip()
        assertEquals(1, e.directClient.scripts.size)
        assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
        assertTrue(e.reply(DirectSplitOutcome.Ok))
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertFalse(e.reply(DirectSplitOutcome.Ok))
        e.scheduler.advanceBy(10_000)
        assertEquals(listOf("pause youtube", "expand youtube", "play youtube"), e.pip.actions)
    }

    @Test fun pip_vendorBoot_resumesOnlyPlayingPackageOnceAfterBothReady() {
        val e = playingPipEnv()
        e.pip.pinned.add("applemusic")
        e.runner.openForBoot(2)
        val beforeReady = listOf("pause youtube", "expand youtube", "pause applemusic", "expand applemusic")
        assertEquals(beforeReady, e.pip.actions)
        e.clearPip()
        assertEquals(1, e.vendor.calls.size)
        assertFalse(e.curtain.isShowing)
        e.events.events.add(ResumeEvent("youtube", e.scheduler.nowMs()))
        e.scheduler.advanceBy(200)
        assertEquals(beforeReady, e.pip.actions)
        e.events.events.add(ResumeEvent("applemusic", e.scheduler.nowMs()))
        e.scheduler.advanceBy(200)
        assertEquals(1, e.runner.readyCount)
        assertEquals(beforeReady + "play youtube", e.pip.actions)
        e.scheduler.advanceBy(10_000)
        assertEquals(beforeReady + "play youtube", e.pip.actions)
    }

    @Test fun pip_alreadyPaused_staysPausedAfterSuccessfulSplit() {
        val e = TestEnv(pip = FakePip("youtube"))
        e.runner.open(2)
        e.clearPip()
        finishApps(e)
        assertEquals(1, e.runner.readyCount)
        assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
    }

    @Test fun pip_linkAndPanelReopen_expandWithoutMediaOperations() {
        for (link in listOf(true, false)) {
            val e = playingPipEnv(direct = true)
            if (link) assertTrue(e.runner.openForLink("youtube", "maps", {}, {}))
            else assertTrue(e.runner.reopenWithApp("youtube", Side.Right))
            e.clearPip()
            assertTrue(e.reply(DirectSplitOutcome.Ok))
            assertEquals(listOf("expand youtube"), e.pip.actions)
        }
    }

    @Test fun pip_cancelThenNewSet_neitherLateOkNorNewSuccessResumesOldPackage() {
        val e = playingPipEnv(direct = true)
        e.runner.open(1)
        e.clearPip()
        val id = e.directClient.lastId()
        e.runner.cancelOpening()
        e.runner.open(2)
        assertTrue(late(e, id))
        assertTrue(e.reply(DirectSplitOutcome.Ok))
        assertEquals(listOf(HideReason.Cancelled, HideReason.Ready), e.curtainView.hiddenReasons)
        assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
    }

    @Test fun pip_pendingSetOrHome_skipsResumeWhenCurrentSplitSucceeds() {
        for (next in listOf(2, SetNavigator.HOME)) {
            val e = playingPipEnv(direct = true)
            e.runner.open(1)
            e.clearPip()
            e.runner.open(next)
            assertTrue(e.reply(DirectSplitOutcome.Ok))
            assertEquals(next, e.runner.currentIndex)
            if (next == 2) assertTrue(e.reply(DirectSplitOutcome.Ok))
            assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
        }
    }

    @Test fun pip_failureSingleLaunchAndTimeout_doNotResume() {
        for (reason in listOf("failure", "single", "timeout")) {
            val e = playingPipEnv()
            if (reason == "failure") e.vendor.result = LaunchResult.Failed(FailReason.Exception)
            if (reason == "single") e.apps.unresizeablePkgs.add("youtube")
            e.runner.open(2)
            e.clearPip()
            val expected = when (reason) {
                "failure" -> HideReason.Failed
                "single" -> {
                    e.events.events.add(ResumeEvent("youtube", e.scheduler.nowMs()))
                    HideReason.Ready
                }
                else -> HideReason.Safety
            }
            e.scheduler.advanceBy(CurtainController.SAFETY_MS)
            assertEquals(listOf(expected), e.curtainView.hiddenReasons)
            assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
        }
    }

    @Test fun pip_mediaExceptions_doNotBlockExpandOrCurtainCleanup() {
        for (pauseFails in listOf(true, false)) {
            val e = playingPipEnv()
            if (pauseFails) e.pip.pauseIfPlaying = { error("pause") }
            else e.pip.playPackage = { error("play") }
            e.runner.open(2)
            e.clearPip()
            finishApps(e)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
            val expected = listOf("pause youtube", "expand youtube")
            assertEquals(if (pauseFails) expected else expected + "play youtube", e.pip.actions)
        }
    }

    @Test fun pip_waitsForBothAppsAndRedirectTargetBeforeShowingCurtainAndLaunching() {
        val source = MapsFreeDrive.DRIVE_MODE_LAUNCHER
        val maps = Defaults.PKG_MAPS
        val pip = FakePip(source, maps, "youtube")
        val e = mapsEnv(panel = false, pip = pip)
        e.runner.open(1)
        assertNotNull(e.runner.opening.value)
        assertEquals(listOf(source, maps, "youtube").sorted(), pip.expanded.sorted())
        assertFalse(e.curtain.isShowing)
        assertTrue(e.vendor.calls.isEmpty())

        pip.pinned.remove("youtube")
        pip.pinned.remove(source)
        e.scheduler.advanceBy(100)
        assertTrue(e.vendor.calls.isEmpty())
        pip.pinned.clear()
        e.scheduler.advanceBy(99)
        assertFalse(e.curtain.isShowing)
        assertTrue(e.vendor.calls.isEmpty())
        e.scheduler.advanceBy(1)
        assertTrue(e.curtain.isShowing)
        assertEquals(listOf(SplitCall(maps, "youtube", SplitRatio.R6_4)), e.vendor.calls)
    }

    @Test fun pip_stillPinnedAt1500ms_bootLaunchesOnceWithoutCurtainOrFailure() {
        val pip = FakePip("maps").apply { expandSent = false }
        val e = TestEnv(pip = pip)
        e.runner.openForBoot(3)
        e.scheduler.advanceBy(1499)
        e.runner.openForBoot(3)
        assertEquals(listOf("maps"), pip.expanded)
        assertTrue(e.vendor.calls.isEmpty())
        e.scheduler.advanceBy(1)
        assertEquals(listOf(SplitCall("youtube", "maps", SplitRatio.R5_5)), e.vendor.calls)
        assertTrue(e.curtainView.shownTargets.isEmpty())
        assertTrue(e.messenger.notices.isEmpty())
        assertEquals(SplitModeState(), e.store.state)
    }

    @Test fun pip_newSetSupersedesWait_withoutLaunchingOldSet() {
        val pip = FakePip("maps")
        pip.pauseIfPlaying = { true }
        val e = TestEnv(pip = pip)
        e.runner.openForBoot(3)
        e.scheduler.advanceBy(50)
        e.runner.open(2)
        val expected = listOf(SplitCall("youtube", "applemusic", SplitRatio.R6_4))
        assertEquals(expected, e.vendor.calls)
        assertTrue(e.curtain.isShowing)
        pip.pinned.clear()
        e.scheduler.advanceBy(1500)
        assertEquals(expected, e.vendor.calls)
        finishApps(e)
        assertEquals(listOf("pause maps", "expand maps"), pip.actions)
    }

    @Test fun pip_homeAndCancellationDiscardWait() {
        for (home in listOf(true, false)) {
            val e = TestEnv(pip = FakePip("maps"))
            e.runner.open(3)
            e.scheduler.advanceBy(50)
            if (home) e.runner.home() else e.runner.cancelOpening()
            assertNull(e.runner.opening.value)
            assertEquals(SetNavigator.HOME, e.runner.currentIndex)
            e.scheduler.advanceBy(1500)
            assertEquals(1, e.startHomeCount)
            assertTrue(e.vendor.calls.isEmpty())
            assertTrue(e.messenger.notices.isEmpty())
        }
    }

    @Test fun reopenWithApp_buildsPanelAndAppPair_usesCurrentSetRatioOrDefault() {
        for (side in listOf(Side.Left, Side.Right)) {
            for (sameSide in listOf(false, true)) {
                val e = TestEnv(initialLastSetIndex = 1)
                val setSide = if (sameSide) side else if (side == Side.Left) Side.Right else Side.Left
                e.config = e.config.copy(screenSets = listOf(ScreenSet(
                    "current",
                    if (setSide == Side.Left) Slot.Panel else Slot.App("youtube"),
                    if (setSide == Side.Right) Slot.Panel else Slot.App("youtube"),
                    SplitRatio.R5_5,
                )))
                assertTrue(e.runner.reopenWithApp("maps", side))
                val ratio = if (sameSide) SplitRatio.R5_5 else if (side == Side.Right) SplitRatio.R6_4 else SplitRatio.R4_6
                assertEquals(listOf(SplitCall(
                    if (side == Side.Left) "com.gt8d.launcher.panel" else "maps",
                    if (side == Side.Right) "com.gt8d.launcher.panel" else "maps",
                    ratio,
                )), e.vendor.calls)
                assertEquals(1, e.runner.currentIndex)
            }
        }
    }

    @Test fun reopenWithApp_returnsFalseWhileOpening_andKeepsCurrentIndex() {
        val e = TestEnv(initialLastSetIndex = 2)
        assertTrue(e.runner.reopenWithApp("maps", Side.Right))
        assertFalse(e.runner.reopenWithApp("youtube", Side.Left))
        assertEquals(1, e.vendor.calls.size)
        assertEquals(2, e.runner.currentIndex)
        assertEquals(2, e.lastIndex.lastSetIndex)
        val loading = TestEnv(loading = true)
        assertFalse(loading.runner.reopenWithApp("maps", Side.Left))
        assertTrue(loading.vendor.calls.isEmpty())
    }

    private fun coldVendor() = TestEnv().apply { stockState.warmedBootId = null }

    private fun finishApps(e: TestEnv, runner: SetRunner = e.runner) {
        val at = e.scheduler.nowMs() + 1
        e.events.events.add(ResumeEvent("youtube", at))
        e.events.events.add(ResumeEvent("applemusic", at))
        e.scheduler.advanceBy(200)
        assertNull(runner.opening.value)
    }

    @Test fun vendor_firstRequestInBootWarms_allEntryPoints() {
        for (entry in listOf("normal", "link", "boot")) {
            val e = coldVendor()
            val requests = mutableListOf<Long>()
            e.vendor.onOpen = { requests.add(e.scheduler.nowMs()) }
            when (entry) {
                "normal" -> e.runner.open(2)
                "link" -> assertTrue(e.runner.openForLink("youtube", "applemusic", {}, {}))
                else -> e.runner.openForBoot(2)
            }
            assertEquals(entry != "boot", e.curtain.isShowing)
            assertNotNull(e.runner.opening.value)
            assertEquals(0L, e.runner.opening.value!!.startedAtMs)
            assertEquals(0L, e.runner.lastOpenedAtMs)
            assertTrue(requests.isEmpty()); assertEquals(0, e.stockStarts)
            e.scheduler.advanceBy(if (entry == "boot") 0 else 199)
            assertEquals(if (entry == "boot") 1 else 0, e.stockStarts)
            if (entry != "boot") e.scheduler.advanceBy(1)
            assertEquals(listOf(if (entry == "boot") 0L else 200L), e.stockStartTimes)
            val limitMs = if (entry == "boot") 3500L else 1500L
            e.scheduler.advanceBy(limitMs - e.scheduler.nowMs())
            assertEquals(listOf(limitMs), requests)
            assertEquals(0, e.runner.readyCount); assertNull(e.runner.lastReadyAtMs)
            assertEquals(entry != "boot", e.curtain.isShowing)
            assertEquals(if (entry == "boot") 0 else 1, e.curtainView.shownTargets.size)
        }
    }

    @Test fun vendor_observedResumeWaits2500msForBootAnd300msWithCurtain() {
        for (boot in listOf(true, false)) {
            val e = coldVendor()
            if (boot) e.runner.openForBoot(2) else e.runner.open(2)
            e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 301L))
            e.scheduler.advanceBy(400) // Both paths first observe this resume at 400 ms.
            val settleMs = if (boot) 2500L else 300L
            e.scheduler.advanceBy(settleMs - 1)
            assertTrue(e.vendor.calls.isEmpty())
            e.scheduler.advanceBy(1)
            assertEquals(1, e.vendor.calls.size)
        }
    }

    @Test fun vendor_sameBootNextRequestOpensImmediately() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(1500); finishApps(e)
        e.runner.open(3)
        assertEquals(2, e.vendor.calls.size); assertEquals(1, e.stockStarts)
    }

    @Test fun vendor_recreatedRunnerSkipsWarmupWithinBoot() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(1500); finishApps(e)
        val recreated = e.createRunner(); recreated.open(3)
        assertEquals(2, e.vendor.calls.size); assertEquals(1, e.stockStarts)
    }

    @Test fun vendor_newBootWarmsAgain() {
        val e = TestEnv(); e.stockState.bootId = "count:2"; e.createRunner().open(2)
        assertTrue(e.vendor.calls.isEmpty()); e.scheduler.advanceBy(1500)
        assertEquals(1, e.stockStarts); assertEquals("count:2", e.stockState.warmedBootId)
    }

    @Test fun vendor_noProgressTimeoutRewarmsNextRequest() {
        val e = TestEnv(); e.runner.open(2); e.scheduler.advanceBy(4000)
        assertEquals(e.stockState.bootId, e.stockState.retryWarmupBootId)
        assertEquals(1, e.selector.state.consecutiveFailures)
        e.runner.home(); assertEquals(e.stockState.bootId, e.stockState.retryWarmupBootId)
        e.runner.open(3); assertEquals(2, e.vendor.calls.size)
        e.scheduler.advanceBy(1500); assertEquals(3, e.vendor.calls.size)
        assertEquals(1, e.stockStarts); assertNull(e.stockState.retryWarmupBootId)
    }

    @Test fun vendor_progressTimeoutRequestsRewarm() {
        for (progress in listOf("app", "stock", "own", "panel")) {
            val e = TestEnv(); e.runner.open(2)
            e.scheduler.advanceBy(100)
            when (progress) {
                "own" -> e.runner.ownScreenResumed()
                "panel" -> e.runner.panelResumedInSplit()
                else -> e.events.events.add(ResumeEvent(if (progress == "app") "youtube" else SetRunner.STOCK_LAUNCHER_PKG, 100))
            }
            e.scheduler.advanceBy(3900)
            assertEquals(e.stockState.bootId, e.stockState.retryWarmupBootId)
            assertEquals(0, e.selector.state.consecutiveFailures)
            assertEquals(1, e.vendor.calls.size)
            e.runner.open(3)
            assertEquals(1, e.vendor.calls.size)
            e.scheduler.advanceBy(1500)
            assertEquals(1, e.stockStarts)
            assertEquals(2, e.vendor.calls.size)
            assertNull(e.stockState.retryWarmupBootId)
        }
    }

    @Test fun vendor_monitoringUnavailableDoesNotRequestRewarm() {
        for (queryFails in listOf(false, true)) {
            val e = TestEnv(); e.runner.open(2)
            if (queryFails) e.events.queryFails = true else e.events.isAvailable = false
            e.scheduler.advanceBy(4000)
            assertNull(e.stockState.retryWarmupBootId); assertEquals(0, e.selector.state.consecutiveFailures)
        }
    }

    @Test fun vendor_cancelOrLaunchFailureDoesNotRequestRewarm() {
        for (failure in listOf(false, true)) {
            val e = TestEnv()
            if (failure) e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
            e.runner.open(2)
            if (!failure) e.runner.cancelOpening()
            e.scheduler.advanceBy(10000); assertNull(e.stockState.retryWarmupBootId)
        }
    }

    @Test fun vendor_retryAt3000FromSplitRequest() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(4499)
        assertEquals(1, e.vendor.calls.size); e.scheduler.advanceBy(1)
        assertEquals(2, e.vendor.calls.size); assertEquals(1, e.stockStarts)
        assertEquals(e.vendor.calls[0], e.vendor.calls[1])
    }

    @Test fun vendor_postSplitProgressSkipsRetry() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(1600)
        e.events.events.add(ResumeEvent("youtube", 1600)); e.scheduler.advanceBy(2900)
        assertEquals(1, e.vendor.calls.size)
    }

    @Test fun vendor_warmupProgressDoesNotSkipRetryOrFailureCount() {
        val e = coldVendor(); e.runner.open(2)
        e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 201))
        e.events.events.add(ResumeEvent("youtube", 250))
        e.events.events.add(ResumeEvent("applemusic", 250))
        e.scheduler.advanceBy(300); e.runner.ownScreenResumed(); e.runner.panelResumedInSplit()
        e.scheduler.advanceBy(299); assertTrue(e.vendor.calls.isEmpty())
        e.scheduler.advanceBy(1); assertEquals(1, e.vendor.calls.size)
        assertEquals(0, e.runner.readyCount)
        e.scheduler.advanceBy(2999); assertEquals(1, e.vendor.calls.size)
        e.scheduler.advanceBy(1); assertEquals(2, e.vendor.calls.size)
        e.scheduler.advanceBy(1000)
        assertEquals(1, e.selector.state.consecutiveFailures)
        assertEquals(e.stockState.bootId, e.stockState.retryWarmupBootId)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
    }

    @Test fun vendor_safetyAt4000FromSplitRequest() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(5499)
        assertTrue(e.curtain.isShowing); e.scheduler.advanceBy(1)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
    }

    @Test fun vendor_retryDoesNotExtendSafety() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(4500)
        assertEquals(2, e.vendor.calls.size); e.scheduler.advanceBy(1000)
        assertNull(e.runner.opening.value); assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
        e.scheduler.advanceBy(5000); assertEquals(2, e.vendor.calls.size)
    }

    @Test fun vendor_synchronousOpenTimeDoesNotExtendDeadlines() {
        val e = TestEnv(); val calls = mutableListOf<Long>()
        e.vendor.onOpen = {
            calls.add(e.scheduler.nowMs())
            if (calls.size == 1) e.scheduler.advanceBy(1000)
        }
        e.runner.open(2); assertEquals(1000L, e.scheduler.nowMs())
        e.scheduler.advanceBy(1999); assertEquals(listOf(0L), calls)
        e.scheduler.advanceBy(1); assertEquals(listOf(0L, 3000L), calls)
        e.scheduler.advanceBy(1000); assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
        val late = TestEnv()
        late.vendor.onOpen = { late.scheduler.advanceBy(5000) }
        late.runner.open(2); assertNull(late.runner.opening.value)
        late.scheduler.advanceBy(10000); assertEquals(1, late.vendor.calls.size)
    }

    @Test fun vendor_warmupFailureStillRequestsSplit() {
        val e = coldVendor(); e.stockStartResult = false; e.runner.open(2)
        e.scheduler.advanceBy(1500); assertEquals(1, e.vendor.calls.size)
        assertNull(e.stockState.warmedBootId); assertEquals(0, e.selector.state.consecutiveFailures)
    }

    @Test fun nonVendorAndFallback_doNotWarm() {
        for (mode in listOf("home", "leftOnly", "appPair", "missing", "unsupported")) {
            val e = coldVendor()
            when (mode) {
                "home" -> e.runner.home()
                "leftOnly" -> { e.selector.onBoot(false); e.runner.open(2) }
                "appPair" -> { e.dReady = true; e.selector.onBoot(false); e.runner.open(2) }
                "missing" -> { e.installed.remove("applemusic"); e.runner.open(2) }
                else -> { e.apps.unresizeablePkgs.add("youtube"); e.runner.open(2) }
            }
            e.scheduler.advanceBy(1500); assertEquals(0, e.stockStarts); assertNull(e.stockState.warmedBootId)
        }
    }

    @Test fun monitoringUnavailable_keepsCurtainThroughWarmup() {
        for (warm in listOf(false, true)) {
            val e = coldVendor(); e.events.isAvailable = false
            if (warm) { e.warm.markForeground("youtube"); e.warm.markForeground("applemusic") }
            e.runner.open(2); e.scheduler.advanceBy(1499)
            assertTrue(e.curtain.isShowing); assertTrue(e.vendor.calls.isEmpty())
            e.scheduler.advanceBy(1); assertEquals(1, e.vendor.calls.size)
            e.scheduler.advanceBy((if (warm) 800L else 3500L) - 1)
            assertTrue(e.curtain.isShowing); e.scheduler.advanceBy(1)
            assertEquals(listOf(HideReason.Timed), e.curtainView.hiddenReasons)
            assertNull(e.stockState.retryWarmupBootId)
        }
    }

    @Test fun cancelDuringWarmup_neverRequestsVendor() {
        for (at in listOf(199L, 250L, 400L, 1500L)) {
            val e = coldVendor()
            // Register cancellation first to exercise the shared deadline at 1500ms.
            e.scheduler.schedule(at) { e.runner.cancelOpening() }
            e.runner.open(2); e.scheduler.advanceBy(10000)
            assertTrue(e.vendor.calls.isEmpty()); assertNull(e.stockState.warmedBootId)
            assertNull(e.runner.opening.value); assertEquals(0, e.runner.readyCount)
        }
        val immediate = coldVendor()
        immediate.curtainView.onShow = { immediate.runner.cancelOpening() }
        immediate.runner.open(2); immediate.scheduler.advanceBy(10000)
        assertEquals(0, immediate.stockStarts); assertTrue(immediate.vendor.calls.isEmpty())
        assertNull(immediate.stockState.warmedBootId)
    }

    @Test fun pendingDuringWarmup_doesNotStartConcurrentWarmup() {
        val e = coldVendor(); e.runner.open(2); e.runner.open(3); e.runner.open(3)
        assertFalse(e.runner.openForLink("youtube", "maps", {}, {}))
        e.scheduler.advanceBy(1500); assertEquals(1, e.stockStarts); assertEquals(1, e.vendor.calls.size)
        e.events.events.add(ResumeEvent("youtube", 1501))
        e.events.events.add(ResumeEvent("applemusic", 1501))
        e.scheduler.advanceBy(200)
        assertEquals(2, e.vendor.calls.size); assertEquals(1, e.stockStarts)
        assertEquals("maps", e.vendor.calls.last().right)
        val same = coldVendor(); same.runner.open(2); same.runner.open(2)
        same.scheduler.advanceBy(1500); finishApps(same)
        assertEquals(1, same.vendor.calls.size); assertEquals(1, same.stockStarts)
    }

    @Test fun cancelOpeningDuringBootWarmup_neverRequestsVendorOrRecordsWarmed() {
        for (at in listOf(0L, 250L, 400L)) {
            val e = coldVendor()
            e.runner.openForBoot(2)
            if (at == 400L) {
                e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 101L))
            }
            e.scheduler.advanceBy(at)
            e.runner.openForBoot(3)
            e.runner.cancelOpening()
            e.runner.cancelOpening()
            e.scheduler.advanceBy(10000)
            assertTrue(e.vendor.calls.isEmpty())
            assertNull(e.stockState.warmedBootId)
            assertNull(e.stockState.retryWarmupBootId)
            assertNull(e.runner.opening.value)
            assertEquals(0, e.runner.readyCount)
            assertEquals(1, e.startHomeCount)
            assertTrue(e.curtainView.shownTargets.isEmpty())
        }
    }

    @Test fun oldWarmupCompletion_doesNotAffectNewOpening() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(250)
        e.runner.cancelOpening(); e.runner.open(3); e.scheduler.advanceBy(1250)
        assertTrue(e.vendor.calls.isEmpty()); assertNull(e.stockState.warmedBootId)
        assertEquals("maps", e.runner.opening.value!!.right)
        e.scheduler.advanceBy(250); assertEquals(1, e.vendor.calls.size)
        assertEquals("maps", e.vendor.calls.single().right); assertEquals(0, e.runner.readyCount)
    }

    @Test fun cancelGuard_includesStockLauncher() {
        val e = coldVendor(); e.runner.open(2); e.scheduler.advanceBy(250); e.runner.cancelOpening()
        assertEquals(1, e.startHomeCount)
        e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 300))
        e.scheduler.advanceBy(200); assertEquals(2, e.startHomeCount)
        e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 500))
        e.scheduler.advanceBy(200); assertEquals(3, e.startHomeCount)
        e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 700))
        e.scheduler.advanceBy(6000); assertEquals(3, e.startHomeCount)
    }

    @Test fun link_callbacksAreNotTriggeredByWarmup() {
        val e = coldVendor(); var ready = 0; var failed = 0
        e.runner.openForLink("youtube", "applemusic", { ready++ }, { failed++ })
        e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 201))
        e.scheduler.advanceBy(600); assertEquals(0, ready); assertEquals(0, failed)
        finishApps(e); assertEquals(1, ready); assertEquals(0, failed)
        e.scheduler.advanceBy(10000); assertEquals(1, ready); assertEquals(0, failed)
    }

    private fun mapsEnv(
        panel: Boolean = true,
        pip: FakePip = FakePip(),
        source: String = MapsFreeDrive.DRIVE_MODE_LAUNCHER,
        poll: ForegroundPoll = ForegroundPoll.Immediate,
    ) = TestEnv(pip = pip, poll = poll).apply {
        val partner = if (panel) Slot.Panel else Slot.App("youtube")
        val mapsSet = ScreenSet("maps", Slot.App(source), partner, SplitRatio.R6_4)
        config = config.copy(screenSets = listOf(mapsSet, config.screenSets[1]))
        installed.add(Defaults.PKG_MAPS)
        installed.add(source)
        redirects = MapsFreeDriveRedirects(SplitRedirects { null }, installed::contains)
    }

    private fun mapsFreeDriveCall() = SplitRedirect(
        Defaults.PKG_MAPS, null, android.net.Uri.parse(MapsFreeDrive.URI),
    ) to false

    @Test fun ordinaryMapsSet_opensMapsWithoutSendingRedirect() {
        val maps = Defaults.PKG_MAPS
        val e = mapsEnv(source = maps)
        e.runner.open(1)
        assertEquals(listOf(SplitCall(maps, "com.gt8d.launcher.panel", SplitRatio.R6_4)), e.vendor.calls)
        e.runner.panelPlacementChanged(PanelPlacement.Right)
        resumePanelApp(e, maps)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        e.scheduler.advanceBy(10_000)
        assertTrue(e.apps.redirectCalls.isEmpty())
    }

    @Test fun coldMaps_afterPip_closesCurtainAtReadyAndSendsOnce2500msLater() {
        val maps = Defaults.PKG_MAPS
        val pip = FakePip(maps)
        val e = mapsEnv(pip = pip)
        e.runner.open(1)
        e.warm.markForeground(maps)
        e.scheduler.advanceBy(100)
        assertTrue(e.vendor.calls.isEmpty())
        pip.pinned.clear()
        e.scheduler.advanceBy(100)
        assertTrue(e.apps.startAppCalls.isEmpty())
        assertEquals(listOf(SplitCall(maps, "com.gt8d.launcher.panel", SplitRatio.R6_4)), e.vendor.calls)
        e.runner.panelPlacementChanged(PanelPlacement.Right)
        resumePanelApp(e, maps)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertFalse(e.curtain.isShowing)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.events.events.add(ResumeEvent(maps, e.scheduler.nowMs()))
        e.scheduler.advanceBy(2499)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.scheduler.advanceBy(1)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
        e.scheduler.advanceBy(10_000)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
    }

    @Test fun coldMaps_afterSafety_sendsPartnerAtLateReadyAndMapsOnce2500msLater() {
        val maps = Defaults.PKG_MAPS
        val e = mapsEnv(panel = false)
        val partner = SplitRedirect("applemusic", null, android.net.Uri.parse("music://play"))
        e.redirects = MapsFreeDriveRedirects(
            SplitRedirects { if (it == "youtube") partner else null },
            e.installed::contains,
        )
        e.runner.open(1)
        assertEquals(listOf(SplitCall(maps, partner.targetPkg, SplitRatio.R6_4)), e.vendor.calls)
        e.events.events.add(ResumeEvent(partner.targetPkg, e.scheduler.nowMs() + 1))
        e.scheduler.advanceBy(CurtainController.SAFETY_MS)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.scheduler.advanceBy(9000)
        e.events.events.add(ResumeEvent(maps, e.scheduler.nowMs()))
        e.scheduler.advanceBy(SetRunner.POLL_MS)
        assertEquals(listOf(partner to false), e.apps.redirectCalls)
        e.events.events.add(ResumeEvent(maps, e.scheduler.nowMs() + 1))
        e.scheduler.advanceBy(2499)
        assertEquals(listOf(partner to false), e.apps.redirectCalls)
        e.scheduler.advanceBy(1)
        val expected = listOf(partner to false, mapsFreeDriveCall())
        assertEquals(expected, e.apps.redirectCalls)
        e.scheduler.advanceBy(10_000)
        assertEquals(expected, e.apps.redirectCalls)
    }

    @Test fun warmMaps_splitsImmediatelyAndSendsFreeDriveWhenReady() {
        val maps = Defaults.PKG_MAPS
        val e = mapsEnv()
        e.warm.markForeground(maps)
        e.runner.open(1)
        assertTrue(e.apps.startAppCalls.isEmpty())
        assertEquals(listOf(SplitCall(maps, "com.gt8d.launcher.panel", SplitRatio.R6_4)), e.vendor.calls)
        assertTrue(e.apps.redirectCalls.isEmpty())
        resumePanelApp(e, maps)
        val redirect = SplitRedirect(maps, null, android.net.Uri.parse(MapsFreeDrive.URI))
        assertEquals(listOf(redirect to false), e.apps.redirectCalls)
    }

    @Test fun coldMaps_resumedOnlyBeforeReady_stillSendsDelayedRedirect() {
        // 実機ではマップは ready より前に前面になり、その後は前面化の記録が増えない。
        val maps = Defaults.PKG_MAPS
        val e = mapsEnv()
        e.runner.open(1)
        e.runner.panelPlacementChanged(PanelPlacement.Right)
        resumePanelApp(e, maps)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        e.scheduler.advanceBy(2499)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.scheduler.advanceBy(1)
        assertEquals(1, e.apps.redirectCalls.size)
        e.scheduler.advanceBy(5000)
        assertEquals(1, e.apps.redirectCalls.size)
    }

    @Test fun coldMaps_panelReturnsDuringPlacementWait_sendsRedirectOnce() {
        val e = mapsEnv()
        e.runner.open(1)
        e.runner.panelPlacementChanged(PanelPlacement.Right)
        resumePanelApp(e, Defaults.PKG_MAPS)
        e.runner.panelPlacementChanged(null)
        e.scheduler.advanceBy(2500)
        e.scheduler.schedule(600) { e.runner.panelPlacementChanged(PanelPlacement.Right) }
        e.scheduler.advanceBy(599)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.scheduler.advanceBy(1)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
        e.scheduler.advanceBy(3000)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
    }

    @Test fun coldMaps_panelLeavesSplitDuringDelay_discardsRedirect() {
        for (placement in listOf(PanelPlacement.Full, null)) {
            val e = mapsEnv()
            e.runner.open(1)
            e.runner.panelPlacementChanged(PanelPlacement.Right)
            resumePanelApp(e, Defaults.PKG_MAPS)
            e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, e.scheduler.nowMs()))
            e.scheduler.advanceBy(2499)
            e.runner.panelPlacementChanged(placement)
            e.scheduler.advanceBy(1)
            assertTrue(e.apps.redirectCalls.isEmpty())
            e.scheduler.advanceBy(3000)
            e.runner.panelPlacementChanged(PanelPlacement.Right)
            e.scheduler.advanceBy(3000)
            assertTrue(e.apps.redirectCalls.isEmpty())
        }
    }

    @Test fun coldMaps_homeDuringPlacementWait_discardsRedirect() {
        val e = mapsEnv()
        e.runner.open(1)
        resumePanelApp(e, Defaults.PKG_MAPS)
        e.scheduler.advanceBy(2500 + 400L)
        e.runner.home()
        e.runner.panelPlacementChanged(PanelPlacement.Right)
        e.scheduler.advanceBy(3000)
        assertTrue(e.apps.redirectCalls.isEmpty())
    }

    @Test fun coldMaps_bootSplitsImmediatelyAndDelaysRedirectWithoutCurtain() {
        val maps = Defaults.PKG_MAPS
        val e = mapsEnv()
        e.config = e.config.copy(screenSets = listOf(e.config.screenSets.first().swapped()))
        e.runner.openForBoot(1)
        assertTrue(e.apps.startAppCalls.isEmpty())
        assertEquals(listOf(SplitCall("com.gt8d.launcher.panel", maps, SplitRatio.R4_6)), e.vendor.calls)
        e.runner.panelPlacementChanged(PanelPlacement.Left)
        resumePanelApp(e, maps)
        assertNull(e.runner.opening.value)
        e.events.events.add(ResumeEvent(maps, e.scheduler.nowMs() + 1))
        e.scheduler.advanceBy(2499)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.scheduler.advanceBy(1)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
        assertTrue(e.curtainView.shownTargets.isEmpty())
        assertTrue(e.messenger.notices.isEmpty())
        assertEquals(SplitModeState(), e.store.state)
    }

    @Test fun coldMaps_newSetHomeAndCancelDuringDelayDiscardRedirect() {
        for (action in listOf("open", "home", "cancel")) {
            val e = mapsEnv()
            e.runner.open(1)
            e.runner.panelPlacementChanged(PanelPlacement.Right)
            resumePanelApp(e, Defaults.PKG_MAPS)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
            e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, e.scheduler.nowMs()))
            e.scheduler.advanceBy(2499)
            when (action) {
                "open" -> { e.runner.open(2); finishApps(e) }
                "home" -> e.runner.home()
                "cancel" -> e.runner.cancelOpening()
            }
            e.scheduler.advanceBy(2500)
            assertTrue(action, e.apps.redirectCalls.isEmpty())
        }
    }

    @Test fun setWithoutMapsAndLinkWithColdMaps_splitWithoutPrelaunch() {
        val e = mapsEnv()
        e.runner.open(2)
        finishApps(e)
        assertTrue(e.runner.openForLink("youtube", Defaults.PKG_MAPS, {}, {}))
        assertEquals(listOf(
            SplitCall("youtube", "applemusic", SplitRatio.R6_4),
            SplitCall("youtube", Defaults.PKG_MAPS, SplitRatio.R5_5),
        ), e.vendor.calls)
        assertTrue(e.apps.startAppCalls.isEmpty())
    }

    private fun openWarmMapsUntilSafety(panel: Boolean = true, progress: Boolean = true) = mapsEnv(panel).apply {
        warm.markForeground(Defaults.PKG_MAPS)
        runner.open(1)
        if (progress) events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 100))
        scheduler.advanceBy(CurtainController.SAFETY_MS)
        assertEquals(listOf(HideReason.Safety), curtainView.hiddenReasons)
        assertTrue(apps.redirectCalls.isEmpty())
    }

    @Test fun warmMaps_afterSafety_sendsFreeDriveOnceWhenBothSidesResume() {
        for (panel in listOf(true, false)) {
            val e = openWarmMapsUntilSafety(panel = panel)
            e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, e.scheduler.nowMs()))
            e.scheduler.advanceBy(SetRunner.POLL_MS)
            assertTrue(e.apps.redirectCalls.isEmpty())

            if (panel) e.runner.panelResumedInSplit()
            else e.events.events.add(ResumeEvent("youtube", e.scheduler.nowMs()))
            e.scheduler.advanceBy(SetRunner.POLL_MS)
            val expected = SplitRedirect(Defaults.PKG_MAPS, null, android.net.Uri.parse(MapsFreeDrive.URI))
            assertEquals(listOf(expected to false), e.apps.redirectCalls)
            e.scheduler.advanceBy(10_000)
            assertEquals(1, e.apps.redirectCalls.size)
            assertEquals(0, e.runner.readyCount)
            assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
            assertEquals(listOf(Notice.Slow), e.messenger.notices)
        }
    }

    @Test fun lateRedirect_expiresTenSecondsAfterSafety() {
        for (withinDeadline in listOf(true, false)) {
            val e = openWarmMapsUntilSafety()
            e.scheduler.advanceBy(if (withinDeadline) 9_600 else 10_001)
            e.runner.panelResumedInSplit()
            e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, e.scheduler.nowMs()))
            e.scheduler.advanceBy(SetRunner.POLL_MS)
            assertEquals(if (withinDeadline) 1 else 0, e.apps.redirectCalls.size)
        }
    }

    @Test fun lateRedirect_discardedOnSetChangeHomeCancelOrMonitoringLoss() {
        for (action in listOf("open", "home", "cancel", "unavailable", "queryFailure")) {
            val e = openWarmMapsUntilSafety()
            when (action) {
                "open" -> e.runner.open(2)
                "home" -> e.runner.home()
                "cancel" -> e.runner.cancelOpening()
                "unavailable" -> e.events.isAvailable = false
                "queryFailure" -> e.events.queryFails = true
            }
            e.scheduler.advanceBy(SetRunner.POLL_MS)
            e.events.isAvailable = true
            e.events.queryFails = false
            e.runner.panelResumedInSplit()
            e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, e.scheduler.nowMs()))
            e.scheduler.advanceBy(SetRunner.POLL_MS)
            assertTrue(action, e.apps.redirectCalls.isEmpty())
        }
    }

    @Test fun lateRedirect_safetyWithoutProgressDiscardsMapsEvenIfBothResumeLater() {
        val e = openWarmMapsUntilSafety(progress = false)
        assertEquals(1, e.selector.state.consecutiveFailures)
        e.runner.panelResumedInSplit()
        e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, e.scheduler.nowMs()))
        e.scheduler.advanceBy(SetRunner.POLL_MS)
        assertTrue(e.apps.redirectCalls.isEmpty())
    }

    @org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
    @org.robolectric.annotation.Config(sdk = [35])
    class RedirectTests {
        private val source = "local.aibox.gptlive"
        private val target = "com.openai.chatgpt"
        private val redirect get() = SplitRedirect(target, null, android.net.Uri.parse("https://chat.com/?mode=voice"))
        private fun env(panelLeft: Boolean? = null, scope: CoroutineScope? = null): TestEnv = TestEnv(scope = scope).also { e ->
            val left = if (panelLeft == true) Slot.Panel else if (panelLeft == false) Slot.App(source) else Slot.App("applemusic")
            val right = if (panelLeft == false) Slot.Panel else Slot.App(source)
            e.config = e.config.copy(screenSets = listOf(ScreenSet("redirect", left, right, SplitRatio.R6_4), e.config.screenSets[2]))
            e.installed.addAll(listOf(source, target))
            e.redirects = SplitRedirects { if (it == source) redirect else null }
        }
        private fun ready(e: TestEnv, panel: Boolean = false) {
            val at = e.scheduler.nowMs() + 100
            e.events.events.add(ResumeEvent(target, at))
            if (panel) e.runner.panelResumedInSplit() else e.events.events.add(ResumeEvent("applemusic", at))
            e.scheduler.advanceBy(200)
        }
        @Test fun split_usesTarget_andSendsOnlyAfterReady() {
            for (panel in listOf(null, true, false)) {
                val e = env(panel)
                e.runner.open(1)
                val expected = if (panel == true) "com.gt8d.launcher.panel" to target else if (panel == false) target to "com.gt8d.launcher.panel" else "applemusic" to target
                assertEquals(expected, e.runner.lastOpenedPair)
                assertEquals(expected.first, e.vendor.calls.single().left)
                assertEquals(expected.second, e.vendor.calls.single().right)
                assertEquals(expected.first, e.runner.opening.value!!.left)
                assertEquals(expected.second, e.runner.opening.value!!.right)
                assertTrue(e.apps.redirectCalls.isEmpty())
                assertNull(e.runner.panelPartner.value)
                ready(e, panel != null)
                assertEquals(if (panel != null) target else null, e.runner.panelPartner.value)
                assertEquals(listOf(redirect to false), e.apps.redirectCalls)
                assertEquals(expected, e.runner.lastOpenedPair)
                e.scheduler.advanceBy(10000)
                assertEquals(1, e.apps.redirectCalls.size)
            }
        }
        @Test fun retry_sendsOnceAfterReady_andNewOpenSendsAgain() {
            val e = env(); e.runner.open(1); e.scheduler.advanceBy(3000)
            assertEquals(2, e.vendor.calls.size); assertTrue(e.apps.redirectCalls.isEmpty())
            ready(e); assertEquals(1, e.apps.redirectCalls.size)
            e.scheduler.advanceBy(1000); e.runner.open(1); ready(e)
            assertEquals(2, e.apps.redirectCalls.size)
        }
        @Test fun bootReady_sendsBeforePendingSetStarts() {
            val e = env(); val order = mutableListOf<String>()
            e.apps.onRedirect = { order.add("redirect") }
            e.runner.openForBoot(1); e.runner.open(2)
            ready(e)
            assertEquals(listOf("redirect"), order)
            assertEquals(2, e.vendor.calls.size)
            assertEquals(1, e.apps.redirectVendorCallCounts.single())
        }
        @Test fun safetyCancelFailureBootTimeoutAndAbort_doNotSend() {
            for (action in listOf("safety", "cancel", "failure", "retryFailure", "timeout", "abort")) {
                val e = env()
                if (action == "failure") e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
                if (action in listOf("timeout", "abort")) e.runner.openForBoot(1) else e.runner.open(1)
                when (action) {
                    "cancel" -> e.runner.cancelOpening()
                    "abort" -> e.runner.abortBootToHome()
                    "retryFailure" -> e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
                }
                e.scheduler.advanceBy(11000)
                assertTrue(e.apps.redirectCalls.isEmpty())
                if (action == "failure" || action == "retryFailure") assertEquals(listOf(StartAppCall("applemusic", false)), e.apps.startAppCalls)
            }
        }
        @Test fun leftOnly_opensOriginalAndWaitsForTarget() {
            val e = env(false)
            e.selector.onFailure(FailReason.EntryMissing, countable = true)
            e.runner.open(1)
            assertEquals(listOf(StartAppCall(source, false)), e.apps.startAppCalls)
            ready(e, true)
            assertNull(e.runner.opening.value)
            assertTrue(e.apps.redirectCalls.isEmpty())
        }
        @Test fun nullRedirectAndSameTarget_useOriginalPackages_andLinkDoesNotResolve() {
            val e = env(); e.redirects = SplitRedirects { null }; e.runner.open(1)
            assertEquals(source, e.vendor.calls.single().right)
            e.runner.cancelOpening()
            e.redirects = SplitRedirects { SplitRedirect(target, null, null) }
            e.runner.open(1)
            assertEquals("applemusic", e.vendor.calls.last().left)
            assertEquals(source, e.vendor.calls.last().right)
            e.runner.cancelOpening()
            e.redirects = SplitRedirects { error("link must not resolve redirects") }
            assertTrue(e.runner.openForLink("applemusic", source, {}, {}))
            assertEquals(source, e.vendor.calls.last().right)
        }
        @Test fun packageOnlyRedirect_doesNotSend() {
            val e = env(); e.redirects = SplitRedirects { if (it == source) SplitRedirect(target, null, null) else null }
            e.runner.open(1); ready(e)
            assertTrue(e.apps.redirectCalls.isEmpty()); assertEquals(1, e.runner.readyCount)
        }
        @OptIn(ExperimentalCoroutinesApi::class)
        @Test fun panelSwap_savesOriginalInBothDirections_andSuppressesOtherPartner() = runTest {
            for (panelLeft in listOf(true, false)) {
                for (changed in listOf(false, true)) {
                    val e = env(panelLeft, this)
                    val original = e.config.screenSets.first()
                    e.runner.open(1); ready(e, true)
                    if (changed) e.runner.panelLaunched("maps")
                    e.runner.onPanelPlacementChanged(if (panelLeft) PanelPlacement.Right else PanelPlacement.Left)
                    advanceUntilIdle()
                    assertEquals(if (changed) original else original.swapped(), e.config.screenSets.first())
                }
            }
        }
        @Test fun bothRedirects_sendLeftThenRight_evenIfFirstFails() {
            val e = env()
            val leftRedirect = SplitRedirect("music.target", null, android.net.Uri.parse("https://example.com/music"))
            e.redirects = SplitRedirects { if (it == source) redirect else if (it == "applemusic") leftRedirect else null }
            e.apps.redirectResult = false
            e.runner.open(1)
            e.events.events.add(ResumeEvent("music.target", 100))
            e.events.events.add(ResumeEvent(target, 120))
            e.scheduler.advanceBy(200)
            assertEquals(listOf(leftRedirect to false, redirect to false), e.apps.redirectCalls)
            assertEquals(1, e.runner.readyCount)
        }
        @Test fun fallbackPaths_openOriginal_andWaitForTarget() {
            for (path in listOf("unresizeable", "panelMissing", "otherMissing")) {
                val e = env(false)
                when (path) {
                    "unresizeable" -> e.apps.unresizeablePkgs.add(target)
                    "panelMissing" -> e.installed.remove("com.gt8d.launcher.panel")
                    "otherMissing" -> e.config = e.config.copy(screenSets = listOf(ScreenSet("fallback", Slot.App(source), Slot.App("missing"), SplitRatio.R6_4)))
                }
                e.runner.open(1)
                assertEquals(listOf(StartAppCall(source, false)), e.apps.startAppCalls)
                assertTrue(e.warm.isWarm(source))
                e.events.events.add(ResumeEvent(source, 100)); e.scheduler.advanceBy(200)
                assertNotNull(e.runner.opening.value)
                ready(e, true)
                assertNull(e.runner.opening.value)
                assertTrue(e.warm.isWarm(target))
                assertTrue(e.apps.redirectCalls.isEmpty())
            }
        }
        @Test fun missingOriginal_doesNotLaunchRedirectTarget() {
            val e = env(false); e.installed.remove(source); e.runner.open(1)
            assertTrue(e.vendor.calls.isEmpty())
            assertTrue(e.apps.startAppCalls.isEmpty())
            assertEquals(listOf(Notice.AppMissing(source)), e.messenger.notices)
            assertTrue(e.apps.redirectCalls.isEmpty())
        }
        @Test fun initialAndRetryFailure_openOriginalRedirectApp() {
            for (retry in listOf(false, true)) {
                val e = env(false)
                if (!retry) e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
                e.runner.open(1)
                if (retry) {
                    e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
                    e.scheduler.advanceBy(3000)
                }
                assertEquals(listOf(StartAppCall(source, false)), e.apps.startAppCalls)
                assertTrue(e.warm.isWarm(source))
                assertFalse(e.warm.isWarm(target))
                assertTrue(e.apps.redirectCalls.isEmpty())
            }
        }
        @Test fun sourceNextToItsTarget_disablesRedirectOnBothSides() {
            val e = env()
            e.config = e.config.copy(screenSets = listOf(ScreenSet("same", Slot.App(source), Slot.App(target), SplitRatio.R6_4)))
            e.runner.open(1)
            assertEquals(source, e.vendor.calls.single().left)
            assertEquals(target, e.vendor.calls.single().right)
            e.events.events.add(ResumeEvent(source, 100)); e.events.events.add(ResumeEvent(target, 120))
            e.scheduler.advanceBy(200)
            assertEquals(1, e.runner.readyCount)
            assertTrue(e.apps.redirectCalls.isEmpty())
        }
    }
    // 追加8: 純正ランチャー自身も HOME を送るため、途中の HOME は取消ではなく「印」にする(追加5の仕様変更)。
    private fun directEnv(homeVisible: Boolean) = TestEnv(homeVisible = { homeVisible }).apply { directAvailable = true }

    @Test fun lastIndexSaveFailure_stillOpensSetOnce() {
        val e = TestEnv()
        val writes = mutableListOf<Int>()
        val runner = e.createRunner(object : LastIndexStore {
            override var lastSetIndex: Int
                get() = 0
                set(value) {
                    writes.add(value)
                    throw java.io.IOException("write failed")
                }
        })
        runner.open(2)
        assertEquals(listOf(2), writes)
        assertEquals(2, runner.currentIndexFlow.value)
        assertEquals(listOf(SplitCall("youtube", "applemusic", SplitRatio.R6_4)), e.vendor.calls)
    }

    @Test fun homeIntent_duringPreviousSet_doesNotCancelNextSplitFailure() {
        val e = directEnv(true)
        e.runner.open(2)
        e.scheduler.advanceBy(SetRunner.SELF_HOME_IGNORE_MS + 1)
        e.runner.onHomeIntent()
        e.reply(DirectSplitOutcome.Ok)
        e.runner.open(3)
        e.reply(DirectSplitOutcome.Fail)
        assertEquals(listOf(HideReason.Ready, HideReason.Failed), e.curtainView.hiddenReasons)
        assertEquals(listOf(StartAppCall("youtube", false)), e.apps.startAppCalls)
        assertEquals(listOf(Notice.SplitFailed("youtube")), e.messenger.notices)
    }

    @Test fun homeIntent_whileOpening_onlyNotes_thenOkCompletesSplit() {
        val e = directEnv(true)
        e.runner.open(2)
        e.runner.onHomeIntent()
        assertNotNull(e.runner.opening.value)
        assertTrue(e.curtainView.hiddenReasons.isEmpty())
        e.reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertNotNull(e.runner.lastReadyAtMs)
    }

    @Test fun homeIntent_thenFailWithHomeVisible_staysHomeWithoutReopenOrNotice() {
        for (deadline in listOf(false, true)) {
            val e = directEnv(true)
            e.runner.open(2)
            e.runner.onHomeIntent()
            val homes = e.startHomeCount
            if (deadline) e.scheduler.advanceBy(DirectSplitScript.RECENTS_DEADLINE_MS) else e.reply(DirectSplitOutcome.Fail)
            assertEquals(listOf(HideReason.Cancelled), e.curtainView.hiddenReasons)
            assertNull(e.runner.opening.value)
            assertEquals(SetNavigator.HOME, e.runner.currentIndex)
            assertEquals(homes + 1, e.startHomeCount)
            assertTrue(e.messenger.notices.isEmpty())
            assertEquals(0, e.selector.state.consecutiveFailures)
            assertTrue(e.vendor.calls.isEmpty())
        }
    }

    @Test fun homeIntent_thenFailWithHomeNotVisible_reopensAsBefore() {
        val e = directEnv(false)
        e.runner.open(2)
        e.runner.onHomeIntent()
        e.reply(DirectSplitOutcome.Fail)
        assertEquals(listOf(HideReason.Failed), e.curtainView.hiddenReasons)
        assertEquals(1, e.selector.state.consecutiveFailures)
        assertTrue(e.messenger.notices.any { it is Notice.SplitFailed })
    }

    @Test fun failWithoutHomeIntent_reopensAsBefore() {
        val e = directEnv(true)
        e.runner.open(2)
        e.reply(DirectSplitOutcome.Fail)
        assertEquals(listOf(HideReason.Failed), e.curtainView.hiddenReasons)
        assertEquals(1, e.selector.state.consecutiveFailures)
        assertTrue(e.messenger.notices.any { it is Notice.SplitFailed })
    }

    @Test fun homeIntent_rightAfterOwnStartHome_isIgnoredUntilWindowPasses() {
        for (afterWindow in listOf(false, true)) {
            val e = directEnv(true)
            e.runner.open(2)
            e.runner.cancelOpening() // own startHome
            e.runner.open(3)
            e.scheduler.advanceBy(SetRunner.SELF_HOME_IGNORE_MS - 100 + if (afterWindow) 200 else 0)
            e.runner.onHomeIntent()
            e.reply(DirectSplitOutcome.Fail)
            // 窓の内側の HOME は印にならず、失敗は今までどおり開き直す
            assertEquals(if (afterWindow) HideReason.Cancelled else HideReason.Failed, e.curtainView.hiddenReasons.last())
        }
    }

    @Test fun homeIntent_whenNotOpening_doesNothing() {
        val e = TestEnv()
        e.runner.onHomeIntent()
        assertEquals(0, e.startHomeCount)
        assertTrue(e.curtainView.hiddenReasons.isEmpty())
    }

    @Test fun cancelOpening_clearsStatePendingAndRetry_withoutFailureOrNotice() {
        val e = TestEnv()
        e.runner.open(2)
        e.runner.next()
        e.runner.cancelOpening()
        assertEquals(1, e.startHomeCount)
        assertEquals(SetNavigator.HOME, e.runner.currentIndex)
        assertEquals(SetNavigator.HOME, e.lastIndex.lastSetIndex)
        assertNull(e.runner.opening.value)
        assertNull(e.runner.lastOpenedPair)
        assertNull(e.runner.lastOpenedAtMs)
        assertNull(e.runner.lastReadyAtMs)
        e.scheduler.advanceBy(10000)
        assertEquals(1, e.vendor.calls.size)
        assertEquals(0, e.selector.state.consecutiveFailures)
        assertTrue(e.messenger.notices.isEmpty())
        assertEquals(listOf(HideReason.Cancelled), e.curtainView.hiddenReasons)
    }

    @Test fun cancelGuard_panelResumedInSplit_goesHome() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.runner.cancelOpening()
        val homes = e.startHomeCount
        e.scheduler.advanceBy(1000)
        e.runner.panelResumedInSplit()
        assertEquals(homes + 1, e.startHomeCount)
    }

    @Test fun cancelGuard_panelPlacementLeftOrRight_goesHome_fullOrNullDoesNot() {
        for (placement in listOf(PanelPlacement.Left, PanelPlacement.Right, PanelPlacement.Full, null)) {
            val e = leftPanelEnv()
            e.runner.open(1)
            e.runner.cancelOpening()
            val homes = e.startHomeCount
            e.scheduler.advanceBy(1000)
            e.runner.panelPlacementChanged(placement)
            val extra = if (placement == PanelPlacement.Left || placement == PanelPlacement.Right) 1 else 0
            assertEquals("placement=$placement", homes + extra, e.startHomeCount)
        }
    }

    @Test fun cancelGuard_panelSignals_debouncedAndShareTwoReturnLimit() {
        for (foregroundFirst in listOf(false, true)) {
            val e = leftPanelEnv()
            e.runner.open(1)
            e.runner.cancelOpening()
            val homes = e.startHomeCount
            e.scheduler.advanceBy(1000)
            if (foregroundFirst) {
                e.events.events.add(ResumeEvent("y", e.scheduler.nowMs()))
                e.scheduler.advanceBy(200)
            } else {
                e.runner.panelResumedInSplit()
                e.scheduler.advanceBy(499)
                e.runner.panelPlacementChanged(PanelPlacement.Right)
                assertEquals(homes + 1, e.startHomeCount)
                e.scheduler.advanceBy(101)
            }
            assertEquals(homes + 1, e.startHomeCount)
            e.runner.panelPlacementChanged(PanelPlacement.Left)
            assertEquals(homes + 2, e.startHomeCount)
            e.scheduler.advanceBy(600)
            e.runner.panelResumedInSplit()
            e.events.events.add(ResumeEvent("y", e.scheduler.nowMs()))
            e.scheduler.advanceBy(200)
            assertEquals(homes + 2, e.startHomeCount)
        }
    }

    @Test fun cancelGuard_panelSignal_ignoredAfterDeadlineOrWithoutCancel_orWhenSetHasNoPanel() {
        for (scenario in listOf("deadline", "withoutCancel", "noPanel", "open", "unavailable", "queryFailure")) {
            val e = leftPanelEnv()
            if (scenario == "noPanel") {
                e.config = e.config.copy(screenSets = listOf(
                    ScreenSet("s", Slot.App("youtube"), Slot.App("applemusic"), SplitRatio.R5_5),
                ))
            }
            if (scenario == "unavailable") e.events.isAvailable = false
            e.runner.open(1)
            if (scenario != "withoutCancel") e.runner.cancelOpening()
            when (scenario) {
                "deadline" -> e.scheduler.advanceBy(5000)
                "open" -> e.runner.open(1)
                "unavailable" -> e.events.isAvailable = true
                "queryFailure" -> {
                    e.events.queryFails = true
                    e.scheduler.advanceBy(200)
                    e.events.queryFails = false
                }
            }
            val homes = e.startHomeCount
            e.runner.panelResumedInSplit()
            e.runner.panelPlacementChanged(PanelPlacement.Left)
            e.scheduler.advanceBy(600)
            e.runner.panelPlacementChanged(PanelPlacement.Right)
            assertEquals("scenario=$scenario", homes, e.startHomeCount)
        }
    }

    @Test fun cancelGuard_watchesActualLeftRightPanelAndVendor_notUnrelatedOrPending() {
        for ((index, pkg, expected) in listOf(
            Triple(2, "youtube", 2), Triple(2, "applemusic", 2),
            Triple(1, "com.gt8d.launcher.panel", 2),
            Triple(2, com.gt8d.launcher.split.VendorBridge.VENDOR_PKG, 2),
            Triple(2, "unrelated", 1), Triple(2, "maps", 1),
        )) {
            val e = TestEnv()
            e.runner.open(index)
            e.runner.next()
            e.runner.cancelOpening()
            e.scheduler.advanceBy(1500)
            e.events.events.add(ResumeEvent(pkg, e.scheduler.nowMs()))
            e.scheduler.advanceBy(500)
            assertEquals("pkg=$pkg", expected, e.startHomeCount)
            e.scheduler.advanceBy(5000)
            assertEquals(expected, e.startHomeCount)
            assertEquals(1, e.vendor.calls.size)
        }
    }

    @Test fun cancelGuard_fixedDeadlineAndAtMostTwoAdditionalHomes() {
        val e = TestEnv()
        e.runner.open(2)
        e.runner.cancelOpening()
        repeat(4) {
            e.scheduler.advanceBy(500)
            e.events.events.add(ResumeEvent("youtube", e.scheduler.nowMs()))
            e.scheduler.advanceBy(300)
        }
        assertEquals(3, e.startHomeCount)
        val late = TestEnv()
        late.runner.open(2)
        late.runner.cancelOpening()
        late.scheduler.advanceBy(4500)
        late.events.events.add(ResumeEvent("youtube", 4500))
        late.scheduler.advanceBy(300)
        assertEquals(2, late.startHomeCount)
        late.scheduler.advanceBy(300)
        late.events.events.add(ResumeEvent("applemusic", late.scheduler.nowMs()))
        late.scheduler.advanceBy(1000)
        assertEquals(2, late.startHomeCount)
    }

    @Test fun cancelGuard_deadlineStartsAtCancellation_andQueryFailureStopsGuard() {
        for (queryFails in listOf(false, true)) {
            val e = leftPanelEnv()
            e.runner.open(1)
            e.scheduler.advanceBy(1000)
            e.runner.cancelOpening()
            if (queryFails) {
                e.events.queryFails = true
                e.scheduler.advanceBy(200)
                e.events.queryFails = false
            }
            e.scheduler.advanceBy(4000)
            e.events.events.add(ResumeEvent("com.gt8d.launcher.panel", e.scheduler.nowMs()))
            e.scheduler.advanceBy(200)
            assertEquals(if (queryFails) 1 else 2, e.startHomeCount)
            e.scheduler.advanceBy(1000)
            e.events.events.add(ResumeEvent("y", e.scheduler.nowMs()))
            e.scheduler.advanceBy(1000)
            assertEquals(if (queryFails) 1 else 2, e.startHomeCount)
        }
    }

    @Test fun cancelGuard_stopsWhenMonitoringUnavailableInitiallyOrDuringGuard() {
        for (initially in listOf(true, false)) {
            val e = TestEnv(watcherAvailable = !initially)
            e.runner.open(2)
            e.runner.cancelOpening()
            e.events.isAvailable = false
            e.scheduler.advanceBy(200)
            e.events.isAvailable = true
            e.events.events.add(ResumeEvent("youtube", e.scheduler.nowMs()))
            e.scheduler.advanceBy(5000)
            assertEquals(1, e.startHomeCount)
        }
    }

    @Test fun cancelGuard_allSixOperationsStopIt_evenBeforeNullConfigReturn() {
        val operations = listOf<(SetRunner) -> Unit>(
            { it.open(1) }, { it.next() }, { it.prev() }, { it.home() },
            { it.openForBoot(1) }, { it.openForLink("youtube", "maps", {}, {}) },
        )
        for (operation in operations) for (loading in listOf(false, true)) {
            val e = TestEnv()
            e.runner.open(2)
            e.runner.cancelOpening()
            e.loading = loading
            operation(e.runner)
            val homesAfterOperation = e.startHomeCount
            e.events.events.add(ResumeEvent("youtube", 100))
            e.scheduler.advanceBy(2000)
            assertEquals(homesAfterOperation, e.startHomeCount)
        }
    }

    @Test fun cancel_thenNextOpensNormally_andOldAppDoesNotReturnHome() {
        val e = TestEnv()
        e.runner.open(2)
        e.runner.cancelOpening()
        e.runner.next()
        assertEquals(1, e.runner.currentIndex)
        assertEquals(2, e.vendor.calls.size)
        e.events.events.add(ResumeEvent("applemusic", 100))
        e.scheduler.advanceBy(200)
        assertEquals(1, e.startHomeCount)
        resumePanelApp(e, "youtube")
        assertEquals(1, e.runner.readyCount)
        assertNull(e.runner.opening.value)
    }

    @Test fun cancelLink_doesNotInvokeEitherCallback() {
        val e = TestEnv()
        var ready = 0
        var fallback = 0
        assertTrue(e.runner.openForLink("youtube", "maps", { ready++ }, { fallback++ }))
        e.runner.cancelOpening()
        e.scheduler.advanceBy(10000)
        assertEquals(0, ready)
        assertEquals(0, fallback)
        assertTrue(e.messenger.notices.isEmpty())
    }

    @Test fun target_cancellableOnlyForExistingSets() {
        val e = TestEnv()
        assertFalse(e.runner.targetFor(SetNavigator.HOME).cancellable)
        assertFalse(e.runner.targetFor(99).cancellable)
        assertTrue(e.runner.targetFor(1).cancellable)
    }
    @Test fun unsupported_namesFirstUnsupportedApp_andReportsFullscreenFailure() {
        for (unsupported in listOf(setOf("youtube"), setOf("applemusic"), setOf("youtube", "applemusic"))) {
            for (started in listOf(true, false)) {
                val e = TestEnv()
                e.apps.unresizeablePkgs.addAll(unsupported)
                e.apps.startAppResult = started
                e.runner.open(2)
                val label = if ("youtube" in unsupported) "youtube" else "applemusic"
                assertEquals(listOf(if (started) Notice.SplitUnsupported(label) else Notice.OpenFailed("youtube")), e.messenger.notices)
                assertEquals(listOf(StartAppCall("youtube", false)), e.apps.startAppCalls)
            }
        }
    }

    @Test fun leftOnlyAndLaunchFailure_reportFullscreenResult() {
        for (leftOnly in listOf(true, false)) for (started in listOf(true, false)) {
            val e = TestEnv()
            if (leftOnly) e.selector.onFailure(FailReason.EntryMissing, countable = true)
            else e.vendor.result = LaunchResult.Failed(FailReason.Exception)
            e.apps.startAppResult = started
            e.runner.open(2)
            assertEquals(listOf(if (started) Notice.SplitFailed("youtube") else Notice.OpenFailed("youtube")), e.messenger.notices)
            assertEquals(listOf(StartAppCall("youtube", false)), e.apps.startAppCalls)
        }
    }

    @Test fun missingApps_notifyOnlyFirst_inSlotCheckOrder() {
        for (panel in listOf("none", "left", "right")) {
            for (missing in listOf(setOf("app"), setOf("other"), setOf("app", "other"))) {
                val e = if (panel == "left") leftPanelEnv() else TestEnv()
                val app = if (panel == "left") "y" else "youtube"
                val other = if (panel == "none") "applemusic" else "com.gt8d.launcher.panel"
                if ("app" in missing) e.installed.remove(app)
                if ("other" in missing) e.installed.remove(other)
                e.runner.open(if (panel == "none") 2 else 1)
                val label = if ("app" in missing) app else if (panel == "none") other else "YLuncher パネル"
                assertEquals(listOf(Notice.AppMissing(label)), e.messenger.notices)
            }
        }
    }

    @Test fun missingApp_usesLabelOrPackageWhenLabelBlank() {
        for (label in listOf("動画アプリ", "")) {
            val e = TestEnv()
            e.labels["youtube"] = label
            e.installed.remove("youtube")
            e.runner.open(2)
            assertEquals(listOf(Notice.AppMissing(if (label.isBlank()) "youtube" else label)), e.messenger.notices)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun placement_wiring() = runTest {
        val e = TestEnv(scope = this)
        e.runner.open(1); resumePanelApp(e, "youtube")
        e.runner.onPanelPlacementChanged(PanelPlacement.Left); advanceUntilIdle()
        assertEquals(Slot.Panel, e.config.screenSets.first().left)
        assertEquals("com.gt8d.launcher.panel" to "youtube", e.runner.lastOpenedPair)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun panelLaunched_oneShotApp_keepsPairAndSaverPartner() = runTest {
        for (panelLeft in listOf(true, false)) {
            val e = TestEnv(scope = this)
            if (panelLeft) {
                e.config = e.config.copy(screenSets = listOf(
                    ScreenSet("set1", Slot.Panel, Slot.App("youtube"), SplitRatio.R4_6),
                ))
            }
            val original = e.config.screenSets.first()
            e.runner.open(1); resumePanelApp(e, "youtube")
            assertEquals(1, e.runner.readyCount)
            val pair = e.runner.lastOpenedPair
            e.runner.panelLaunched("com.ds.backcar")
            assertEquals(pair, e.runner.lastOpenedPair)
            assertEquals("youtube", e.runner.panelPartner.value)
            e.runner.onPanelPlacementChanged(if (panelLeft) PanelPlacement.Right else PanelPlacement.Left)
            advanceUntilIdle()
            assertEquals(original.swapped(), e.config.screenSets.first())
            assertEquals(pair!!.second to pair.first, e.runner.lastOpenedPair)
            assertEquals("youtube", e.runner.panelPartner.value)
            e.runner.panelLaunched("maps")
            assertEquals("maps", e.runner.panelPartner.value)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun panelLaunched_forwardsPartner() = runTest {
        val e = TestEnv(scope = this)
        e.runner.open(1); resumePanelApp(e, "youtube")
        e.runner.panelLaunched("maps")
        e.runner.onPanelPlacementChanged(PanelPlacement.Left); advanceUntilIdle()
        assertEquals(Slot.App("youtube"), e.config.screenSets.first().left)
        assertEquals("maps" to "com.gt8d.launcher.panel", e.runner.lastOpenedPair)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun session_beginOnReady_endOnHomeNextLinkFailSafety() = runTest {
        for (action in listOf<(TestEnv) -> Unit>(
            { it.runner.home() }, { it.runner.open(2) },
            { it.runner.openForLink("youtube", "maps", {}, {}) },
            { it.vendor.result = LaunchResult.Failed(FailReason.EntryMissing); it.runner.open(1) },
            { it.runner.open(1); it.scheduler.advanceBy(4000) },
        )) {
            val e = TestEnv(scope = this)
            e.config = e.config.copy(screenSets = e.config.screenSets.mapIndexed { i, s ->
                if (i == 0) ScreenSet(s.id, Slot.Panel, Slot.App("youtube"), SplitRatio.R4_6) else s
            })
            e.runner.open(1)
            e.runner.onPanelPlacementChanged(PanelPlacement.Right); advanceUntilIdle()
            assertEquals(Slot.Panel, e.config.screenSets.first().left)
            resumePanelApp(e, "youtube"); advanceUntilIdle()
            assertEquals(Slot.Panel, e.config.screenSets.first().right)
            assertEquals("youtube", e.runner.panelPartner.value)
            e.events.events.clear()
            action(e)
            assertNull(e.runner.panelPartner.value)
            e.runner.onPanelPlacementChanged(PanelPlacement.Left); advanceUntilIdle()
            assertEquals(Slot.Panel, e.config.screenSets.first().right)
            e.runner.panelLaunched("maps")
            assertNull(e.runner.panelPartner.value)
        }
    }
    private fun leftPanelEnv() = TestEnv().apply {
        config = config.copy(screenSets = listOf(ScreenSet("s", Slot.Panel, Slot.App("y"), SplitRatio.R4_6)))
        installed.add("y")
    }

    private fun resumePanelApp(e: TestEnv, pkg: String) {
        e.events.events.add(ResumeEvent(pkg, e.scheduler.nowMs()))
        e.runner.panelResumedInSplit()
        e.scheduler.advanceBy(200)
    }

    @Test fun leftPanel_passesPanelHostOnLeft() {
        val e = leftPanelEnv()
        e.runner.open(1)
        assertEquals(listOf(SplitCall("com.gt8d.launcher.panel", "y", SplitRatio.R4_6)), e.vendor.calls)
        assertEquals("com.gt8d.launcher.panel" to "y", e.runner.lastOpenedPair)
        assertEquals(Opening("com.gt8d.launcher.panel", "y", 0), e.runner.opening.value)
    }

    @Test fun leftPanel_waitBoth_readyWithPanelSignal() {
        val e = leftPanelEnv()
        e.runner.open(1)
        resumePanelApp(e, "y")
        assertEquals(1, e.runner.readyCount)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertFalse(e.curtain.isShowing)
    }

    @Test fun leftPanel_appResumeAlone_notReady() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.events.events.add(ResumeEvent("y", 0))
        e.scheduler.advanceBy(200)
        assertEquals(0, e.runner.readyCount)
        assertTrue(e.curtain.isShowing)
    }

    @Test fun leftPanel_panelSignalAlone_notReady() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.runner.panelResumedInSplit()
        e.scheduler.advanceBy(200)
        assertEquals(0, e.runner.readyCount)
        assertTrue(e.curtain.isShowing)
    }

    @Test fun leftPanel_retrySkipped_whenProgress() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.events.events.add(ResumeEvent("y", 100))
        e.scheduler.advanceBy(3000)
        assertEquals(1, e.vendor.calls.size)
        assertEquals(0, e.runner.readyCount)
    }

    @Test fun leftPanel_retry_preservesSidesAndRatio() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.scheduler.advanceBy(3000)
        assertEquals(List(2) { SplitCall("com.gt8d.launcher.panel", "y", SplitRatio.R4_6) }, e.vendor.calls)
    }

    @Test fun leftPanel_appMissing_goesHome() {
        val e = leftPanelEnv()
        e.installed.remove("y")
        e.runner.open(1)
        assertEquals(1, e.startHomeCount)
        assertTrue(e.apps.startAppCalls.isEmpty())
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun missingApp_homeVisible_completesReadyBeforeSafety() {
        for (leftPanel in listOf(true, false)) {
            val e = TestEnv(homeVisible = { true })
            e.config = e.config.copy(screenSets = listOf(ScreenSet("missing",
                if (leftPanel) Slot.Panel else Slot.App("missingLeft"), Slot.App("missingRight"), SplitRatio.R5_5)))
            e.runner.open(1)
            assertEquals(1, e.startHomeCount)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
            assertFalse(e.curtain.isShowing)
            assertNull(e.runner.opening.value)
            assertEquals(listOf(Notice.AppMissing(if (leftPanel) "missingRight" else "missingLeft")), e.messenger.notices)
            e.scheduler.advanceBy(4000)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        }
    }

    @Test fun missingApp_homeNotVisible_waitsForForeground() {
        for (leftPanel in listOf(true, false)) {
            val e = TestEnv(homeVisible = { false })
            e.config = e.config.copy(screenSets = listOf(ScreenSet("missing",
                if (leftPanel) Slot.Panel else Slot.App("missingLeft"), Slot.App("missingRight"), SplitRatio.R5_5)))
            e.runner.open(1)
            assertEquals(1, e.startHomeCount)
            e.scheduler.advanceBy(200)
            assertTrue(e.curtain.isShowing)
            assertTrue(e.curtainView.hiddenReasons.isEmpty())
            e.events.events.add(ResumeEvent(e.ownPkg, 250))
            e.scheduler.advanceBy(200)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
            assertNull(e.runner.opening.value)
            assertEquals(listOf(Notice.AppMissing(if (leftPanel) "missingRight" else "missingLeft")), e.messenger.notices)
        }
    }

    @Test fun missingApp_homeVisible_bootCompletesWithoutCurtain() {
        for (leftPanel in listOf(true, false)) {
            val e = TestEnv(homeVisible = { true })
            e.config = e.config.copy(screenSets = listOf(ScreenSet("missing",
                if (leftPanel) Slot.Panel else Slot.App("missingLeft"), Slot.App("missingRight"), SplitRatio.R5_5)))
            e.runner.openForBoot(1)
            assertEquals(1, e.startHomeCount)
            assertNull(e.runner.opening.value)
            assertTrue(e.curtainView.shownTargets.isEmpty())
            assertEquals(listOf(Notice.AppMissing(if (leftPanel) "missingRight" else "missingLeft")), e.messenger.notices)
        }
    }

    @Test fun leftPanel_panelHostMissing_opensAppFullscreen() {
        val e = leftPanelEnv()
        e.installed.remove("com.gt8d.launcher.panel")
        e.runner.open(1)
        assertEquals(listOf(StartAppCall("y", false)), e.apps.startAppCalls)
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun leftPanel_splitUnavailable_opensAppFullscreen() {
        val e = leftPanelEnv()
        e.selector.onFailure(FailReason.EntryMissing, countable = true)
        e.runner.open(1)
        assertEquals(listOf(StartAppCall("y", false)), e.apps.startAppCalls)
        assertEquals(1, e.messenger.splitUnavailableCount)
        assertEquals(listOf(Notice.SplitFailed("y")), e.messenger.notices)
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun leftPanel_startFailed_opensAppFullscreen() {
        val e = leftPanelEnv()
        e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
        e.runner.open(1)
        assertEquals(listOf(StartAppCall("y", false)), e.apps.startAppCalls)
        assertEquals(listOf(HideReason.Failed), e.curtainView.hiddenReasons)
    }

    @Test fun leftPanel_panelHostResizeExempt() {
        val e = leftPanelEnv()
        e.apps.unresizeablePkgs.add("com.gt8d.launcher.panel")
        e.runner.open(1)
        assertEquals(1, e.vendor.calls.size)
        assertTrue(e.apps.startAppCalls.isEmpty())
    }

    @Test fun leftPanel_unresizeableApp_opensAppFullscreen() {
        val e = leftPanelEnv()
        e.apps.unresizeablePkgs.add("y")
        e.runner.open(1)
        assertEquals(listOf(StartAppCall("y", false)), e.apps.startAppCalls)
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun curtainInput_leftPanel() {
        val e = leftPanelEnv()
        e.runner.open(1)
        val target = e.curtainView.shownTargets.single()
        assertEquals("1  パネル | y", target.setName)
        assertEquals(com.gt8d.launcher.curtain.SlotPreview.Panel, target.left)
        assertEquals(com.gt8d.launcher.curtain.SlotPreview.App("y", "y"), target.right)
    }

    @Test fun curtainAndBootTarget_useNumberedSetLabel() {
        val e = TestEnv()
        assertEquals("1  youtube | パネル", e.runner.targetFor(1).setName)
        assertEquals("2  youtube | applemusic", e.runner.targetFor(2).setName)
        assertEquals("ホーム", e.runner.targetFor(0).setName)
        e.runner.open(1)
        assertEquals("1  youtube | パネル", e.curtainView.shownTargets.single().setName)
    }

    @Test fun panelPartner_waitsForBothSides_thenTracksChangesUntilNextSet() {
        val e = leftPanelEnv()
        val partner = e.runner.panelPartner
        assertNull(partner.value)
        e.runner.open(1)
        assertEquals("com.gt8d.launcher.panel" to "y", e.runner.lastOpenedPair)
        e.runner.panelLaunched("maps")
        e.events.events.add(ResumeEvent("y", e.scheduler.nowMs()))
        e.scheduler.advanceBy(SetRunner.POLL_MS)
        assertNull(partner.value)
        e.runner.panelResumedInSplit()
        e.scheduler.advanceBy(SetRunner.POLL_MS)
        assertEquals("y", partner.value)
        e.runner.panelLaunched("maps")
        assertEquals("maps", partner.value)
        e.runner.open(1)
        assertNull(partner.value)
        resumePanelApp(e, "y")
        assertEquals("y", partner.value)
        e.runner.home()
        assertNull(partner.value)
    }

    @Test fun panelPartner_directCancelAndLateSuccess_doNotRestorePreviousPartner() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(1)
        assertNull(e.runner.panelPartner.value)
        assertTrue(e.reply(DirectSplitOutcome.Ok))
        assertEquals("youtube", e.runner.panelPartner.value)
        assertTrue(e.runner.reopenWithApp("maps", Side.Left))
        assertNull(e.runner.panelPartner.value)
        val id = e.directClient.lastId()
        e.runner.cancelOpening()
        assertTrue(late(e, id))
        assertNull(e.runner.panelPartner.value)
    }

    @Test fun panelPartner_invalidReadyPartner_isNotPublished() {
        for (pkg in listOf(" ", "com.gt8d.launcher", "com.gt8d.launcher.panel", "com.ds.backcar")) {
            val e = TestEnv()
            e.installed.add(pkg)
            assertTrue(e.runner.reopenWithApp(pkg, Side.Right))
            resumePanelApp(e, pkg)
            assertEquals(1, e.runner.readyCount)
            assertNull(e.runner.panelPartner.value)
        }
    }

    @Test fun panelLaunched_updatesPartner_leftAndRight() {
        val left = leftPanelEnv()
        left.runner.open(1)
        left.runner.panelLaunched("maps")
        assertEquals("com.gt8d.launcher.panel" to "y", left.runner.lastOpenedPair)
        resumePanelApp(left, "y")
        left.runner.panelLaunched("maps")
        assertEquals("com.gt8d.launcher.panel" to "maps", left.runner.lastOpenedPair)
        val right = TestEnv()
        right.runner.open(1)
        resumePanelApp(right, "youtube")
        right.runner.panelLaunched("maps")
        assertEquals("maps" to "com.gt8d.launcher.panel", right.runner.lastOpenedPair)
        right.runner.home()
        right.runner.panelLaunched("y")
        assertNull(right.runner.lastOpenedPair)
        val apps = TestEnv()
        apps.runner.open(2)
        apps.runner.panelLaunched("maps")
        assertEquals("youtube" to "applemusic", apps.runner.lastOpenedPair)
    }

    @Test fun panelLaunched_ignoredAfterFallback() {
        val e = leftPanelEnv()
        e.runner.open(1)
        resumePanelApp(e, "y")
        e.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
        e.runner.open(1)
        e.runner.panelLaunched("maps")
        assertEquals("com.gt8d.launcher.panel" to "y", e.runner.lastOpenedPair)
    }

    @Test fun leftPanel_bootReady_allowsPanelLaunched() {
        val e = leftPanelEnv()
        e.runner.openForBoot(1)
        resumePanelApp(e, "y")
        e.runner.panelLaunched("maps")
        assertEquals("com.gt8d.launcher.panel" to "maps", e.runner.lastOpenedPair)
        assertTrue(e.curtainView.shownTargets.isEmpty())
        assertNull(e.runner.opening.value)
        assertEquals("maps", e.runner.panelPartner.value)
        e.runner.abortBootToHome()
        assertNull(e.runner.panelPartner.value)
    }

    @Test fun leftPanel_hostResumeAlone_doesNotSkipRetry() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.events.events.add(ResumeEvent("com.gt8d.launcher.panel", 100))
        e.scheduler.advanceBy(3000)
        assertEquals(2, e.vendor.calls.size)
        assertEquals(0, e.runner.readyCount)
    }

    @Test fun panelLaunched_ignoredAfterSafety() {
        val e = leftPanelEnv()
        e.runner.open(1)
        e.scheduler.advanceBy(4000)
        e.runner.panelLaunched("maps")
        assertEquals("com.gt8d.launcher.panel" to "y", e.runner.lastOpenedPair)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
    }

    @Test fun currentIndexFlow_followsOpenAndHome() {
        val env = TestEnv(initialLastSetIndex = 2)
        assertEquals(2, env.runner.currentIndexFlow.value)
        env.runner.open(1)
        assertEquals(1, env.runner.currentIndexFlow.value)
        env.events.events.add(ResumeEvent("youtube", 100L))
        env.runner.panelResumedInSplit()
        env.scheduler.advanceBy(200L)
        env.runner.home()
        assertEquals(0, env.runner.currentIndexFlow.value)
        env.runner.followIndex(3)
        assertEquals(3, env.runner.currentIndexFlow.value)
    }
    @Test fun panelSet_passesPanelHostToVendor() {
        val env = TestEnv()
        env.runner.open(1)
        assertEquals(listOf(SplitCall("youtube", "com.gt8d.launcher.panel", SplitRatio.R6_4)), env.vendor.calls)
        assertEquals(Opening("youtube", "com.gt8d.launcher.panel", 0L), env.runner.opening.value)
        env.scheduler.advanceBy(3000L)
        assertEquals(2, env.vendor.calls.size)
        assertEquals("com.gt8d.launcher.panel", env.vendor.calls.last().right)
    }

    @Test fun panelSet_hostMissing_opensLeftOnly_withoutVendor() {
        val env = TestEnv()
        env.installed.remove("com.gt8d.launcher.panel")
        env.runner.open(1)
        assertTrue(env.vendor.calls.isEmpty())
        assertTrue(env.appPair.calls.isEmpty())
        assertEquals(listOf(StartAppCall("youtube", false)), env.apps.startAppCalls)
        env.scheduler.advanceBy(4000L)
        assertEquals(0, env.selector.state.consecutiveFailures)
        assertEquals(0, env.messenger.splitUnavailableCount)
        assertEquals(0, env.messenger.switchFailedCount)
        assertEquals(listOf(Notice.AppMissing("YLuncher パネル")), env.messenger.notices)
    }

    @Test fun panelSet_lastOpenedPair_rightIsHost() {
        val env = TestEnv()
        env.runner.open(1)
        assertEquals("youtube" to "com.gt8d.launcher.panel", env.runner.lastOpenedPair)
    }

    @Test
    fun retrySkipped_whenOwnScreenResumedDuringOpening() {
        val e = TestEnv()
        e.runner.open(1)
        e.scheduler.advanceBy(1000)
        e.runner.ownScreenResumed()
        e.scheduler.advanceBy(2000)
        assertEquals(1, e.vendor.calls.size)
        assertTrue(e.curtain.isShowing)
        e.scheduler.advanceBy(999)
        assertTrue(e.curtain.isShowing)
        e.scheduler.advanceBy(1)
        assertFalse(e.curtain.isShowing)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
    }

    @Test
    fun retrySkipped_whenStockLauncherResumed() {
        val e = TestEnv()
        e.runner.open(2)
        e.scheduler.advanceBy(1500)
        e.events.events.add(ResumeEvent("com.android.launcher3", 1500))
        e.scheduler.advanceBy(1500)
        assertEquals(1, e.vendor.calls.size)
    }

    @Test
    fun retrySkipped_whenLeftResumed() {
        val e = TestEnv()
        e.runner.open(2)
        e.scheduler.advanceBy(500)
        e.events.events.add(ResumeEvent("youtube", 500))
        e.scheduler.advanceBy(2500)
        assertEquals(1, e.vendor.calls.size)
    }

    @Test
    fun retryHappens_whenNothingSeen() {
        val e = TestEnv()
        e.runner.open(2)
        e.scheduler.advanceBy(2999)
        assertEquals(1, e.vendor.calls.size)
        e.scheduler.advanceBy(1)
        assertEquals(2, e.vendor.calls.size)
    }

    @Test
    fun ownScreenResumed_outsideOpening_isIgnored() {
        val e = TestEnv()
        e.runner.ownScreenResumed()
        e.runner.open(2)
        e.scheduler.advanceBy(3000)
        assertEquals(2, e.vendor.calls.size)
    }

    @Test
    fun ownScreenSeen_resetsOnNextOpen() {
        val e = TestEnv()
        e.runner.open(1)
        e.scheduler.advanceBy(1000)
        e.runner.ownScreenResumed()
        e.scheduler.advanceBy(2000)
        assertEquals(1, e.vendor.calls.size)
        e.scheduler.advanceBy(1000)
        assertNull(e.runner.opening.value)
        e.runner.open(2)
        e.scheduler.advanceBy(1500)
        assertEquals(2, e.vendor.calls.size)
        e.scheduler.advanceBy(3000)
        assertEquals(3, e.vendor.calls.size)
    }

    @Test fun followIndex_updatesCurrentAndSaved_withoutOpening() {
        val e = TestEnv()
        e.runner.followIndex(2)
        assertEquals(2, e.runner.currentIndex)
        assertEquals(2, e.lastIndex.lastSetIndex)
        assertTrue(e.vendor.calls.isEmpty())
        assertTrue(e.appPair.calls.isEmpty())
        assertTrue(e.apps.startAppCalls.isEmpty())
        assertTrue(e.curtainView.shownTargets.isEmpty())
        assertEquals(0, e.startHomeCount)
        assertNull(e.runner.opening.value)
    }
    @Test
    fun abortBootToHome_duringNormalOpening_doesNothing() {
        val e = TestEnv()
        e.runner.open(2)
        e.runner.open(3)
        val opening = e.runner.opening.value
        e.runner.abortBootToHome()
        assertEquals(opening, e.runner.opening.value)
        assertEquals(2, e.runner.currentIndex)
        assertEquals(2, e.lastIndex.lastSetIndex)
        assertEquals(0, e.startHomeCount)
        assertEquals(1, e.curtainView.updatedTargets.size)
        completeBootSetTwo(e)
        assertEquals(3, e.runner.currentIndex)
        assertEquals(2, e.vendor.calls.size)
        e.scheduler.advanceBy(3000)
        assertEquals(3, e.vendor.calls.size)
    }

    @Test
    fun abortBootToHome_duringLinkOpening_doesNothing() {
        val e = TestEnv()
        var fallback = 0
        assertTrue(e.runner.openForLink("youtube", "com.android.chrome", onReady = {}) { fallback++ })
        e.runner.abortBootToHome()
        e.events.events.add(ResumeEvent("youtube", 100))
        e.events.events.add(ResumeEvent("com.android.chrome", 120))
        e.scheduler.advanceBy(200)
        assertEquals(1, e.runner.readyCount)
        assertEquals(0, fallback)
        assertEquals(0, e.startHomeCount)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        e.scheduler.advanceBy(20000)
        assertEquals(1, e.vendor.calls.size)
    }

    @Test
    fun abortBootToHome_afterBootReady_startsHomeWithoutCurtain() {
        val e = TestEnv()
        e.runner.openForBoot(2)
        completeBootSetTwo(e)
        assertNull(e.runner.opening.value)
        assertEquals(1, e.runner.readyCount)
        e.runner.abortBootToHome()
        assertEquals(1, e.startHomeCount)
        assertEquals(0, e.runner.currentIndex)
        assertEquals(0, e.lastIndex.lastSetIndex)
        assertNull(e.runner.lastOpenedPair)
        assertNull(e.runner.lastOpenedAtMs)
        assertEquals(1, e.runner.readyCount)
        assertTrue(e.warm.isWarm("youtube"))
        assertTrue(e.warm.isWarm("applemusic"))
        assertTrue(e.curtainView.shownTargets.isEmpty())
        assertTrue(e.curtainView.hiddenReasons.isEmpty())
    }

    @Test
    fun abortBootToHome_cancelsSingleWait() {
        val e = TestEnv()
        e.installed.remove("applemusic")
        e.runner.openForBoot(2)
        e.runner.abortBootToHome()
        assertNull(e.runner.opening.value)
        assertEquals(1, e.startHomeCount)
        e.scheduler.advanceBy(100)
        e.events.events.add(ResumeEvent("youtube", 100))
        e.runner.panelResumedInSplit()
        e.scheduler.advanceBy(20000)
        assertEquals(0, e.runner.readyCount)
        assertEquals(1, e.startHomeCount)
    }

    @Test
    fun abortBootToHome_thenNormalOpen_canComplete() {
        val e = TestEnv()
        e.runner.openForBoot(2)
        e.runner.abortBootToHome()
        e.runner.open(1)
        e.events.events.add(ResumeEvent("youtube", 100))
        e.runner.panelResumedInSplit()
        e.scheduler.advanceBy(200)
        assertEquals(1, e.runner.readyCount)
        assertEquals(1, e.runner.currentIndex)
        assertNull(e.runner.opening.value)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
    }

    private fun assertLoadingRejected(operation: (TestEnv) -> Unit) {
        val e = TestEnv(initialLastSetIndex = 4, loading = true)
        operation(e)
        fun unchanged() {
            assertEquals(4, e.runner.currentIndex)
            assertEquals(4, e.lastIndex.lastSetIndex)
            assertNull(e.runner.opening.value)
            assertNull(e.runner.lastOpenedPair)
            assertNull(e.runner.lastOpenedAtMs)
            assertEquals(0, e.vendor.calls.size)
            assertEquals(0, e.appPair.calls.size)
            assertEquals(0, e.apps.startAppCalls.size)
            assertEquals(0, e.startHomeCount)
            assertEquals(0, e.curtainView.shownTargets.size)
            assertEquals(0, e.curtainView.updatedTargets.size)
            assertEquals(0, e.curtainView.hiddenReasons.size)
            assertEquals(0, e.runner.readyCount)
            assertEquals(SplitModeState(), e.selector.state)
            assertFalse(e.warm.isWarm("youtube"))
            assertEquals(0, e.messenger.splitUnavailableCount)
            assertEquals(0, e.messenger.switchFailedCount)
            assertTrue(e.messenger.notices.isEmpty())
        }
        unchanged()
        e.scheduler.advanceBy(20000)
        unchanged()
        val target = e.runner.targetFor(1)
        assertEquals(1, target.count)
        assertEquals(0, target.position)
        e.loading = false
        e.scheduler.advanceBy(20000)
        unchanged()
        e.runner.open(3)
        assertEquals(SplitCall("youtube", "maps", SplitRatio.R5_5), e.vendor.calls.single())
    }

    @Test fun loadingConfig_open_doesNothing() {
        listOf(1, 0).forEach { index -> assertLoadingRejected { it.runner.open(index) } }
    }
    @Test fun loadingConfig_next_doesNothing() = assertLoadingRejected { it.runner.next() }
    @Test fun loadingConfig_prev_doesNothing() = assertLoadingRejected { it.runner.prev() }
    @Test fun loadingConfig_home_doesNothing() = assertLoadingRejected { it.runner.home() }
    @Test fun loadingConfig_openForBoot_doesNothing() {
        listOf(1, 0).forEach { index -> assertLoadingRejected { it.runner.openForBoot(index) } }
    }
    @Test fun loadingConfig_openForLink_returnsFalseWithoutCallback() = assertLoadingRejected {
        var fallback = 0
        assertFalse(it.runner.openForLink("youtube", "com.android.chrome", onReady = {}) { fallback++ })
        assertEquals(0, fallback)
    }
    @Test fun loadingConfig_construction_preservesSavedIndex() = assertLoadingRejected {}
    @Test fun loadedConfig_rejectedOperationsAreNotReplayed() = assertLoadingRejected {
        it.runner.open(1)
        it.runner.next()
        it.runner.prev()
        it.runner.home()
        it.runner.openForBoot(2)
        assertFalse(it.runner.openForLink("youtube", "com.android.chrome", onReady = {}) { throw AssertionError("fallback") })
    }
    @Test fun loadingConfig_doesNotReplacePendingRequest() {
        val e = TestEnv()
        e.runner.open(2)
        e.runner.open(3)
        e.loading = true
        e.runner.open(1)
        e.runner.next()
        e.runner.prev()
        e.runner.home()
        e.runner.openForBoot(0)
        assertFalse(e.runner.openForLink("youtube", "com.android.chrome", onReady = {}) { throw AssertionError("fallback") })
        assertEquals(1, e.curtainView.updatedTargets.size)
        e.loading = false
        completeBootSetTwo(e)
        assertEquals(3, e.runner.currentIndex)
        assertEquals(SplitCall("youtube", "maps", SplitRatio.R5_5), e.vendor.calls.last())
    }

    @Test
    fun directLaunchSuccess_withoutUsageAccess_makesNextOpenWarm() {
        // 右のパネル(中継)は「本体のパネルの画面が生きている」ときだけ暖かい(Task 056)。このテストは左の暖かさを確かめるため、パネルは生きている前提にする。
        val savedPanelAlive = com.gt8d.launcher.AppGraph.panelAlive
        com.gt8d.launcher.AppGraph.panelAlive = true
        try {
        val env = TestEnv(watcherAvailable = false)
        env.selector.onFailure(FailReason.EntryMissing, countable = true)
        env.runner.open(1)
        env.scheduler.advanceBy(3499)
        assertTrue(env.curtain.isShowing)
        env.scheduler.advanceBy(1)
        assertFalse(env.curtain.isShowing)
        assertEquals(listOf(HideReason.Timed), env.curtainView.hiddenReasons)
        env.runner.open(1)
        env.scheduler.advanceBy(799)
        assertTrue(env.curtain.isShowing)
        env.scheduler.advanceBy(1)
        assertFalse(env.curtain.isShowing)
        assertEquals(listOf(HideReason.Timed, HideReason.Timed), env.curtainView.hiddenReasons)
        assertEquals(2, env.apps.startAppCalls.size)
        assertTrue(env.warm.isWarm("youtube"))
        assertEquals(0, env.runner.readyCount)
        assertEquals(0, env.selector.state.consecutiveFailures)
        } finally {
            com.gt8d.launcher.AppGraph.panelAlive = savedPanelAlive
        }
    }

    @Test
    fun directLaunchFailure_withoutUsageAccess_keepsNextOpenCold() {
        val env = TestEnv(watcherAvailable = false)
        env.apps.startAppResult = false
        env.selector.onFailure(FailReason.EntryMissing, countable = true)
        repeat(2) { operation ->
            env.runner.open(1)
            env.scheduler.advanceBy(3499)
            assertTrue(env.curtain.isShowing)
            env.scheduler.advanceBy(1)
            assertFalse(env.curtain.isShowing)
            assertEquals(List(operation + 1) { HideReason.Timed }, env.curtainView.hiddenReasons)
            assertFalse(env.warm.isWarm("youtube"))
        }
        assertEquals(2, env.apps.startAppCalls.size)
        assertEquals(0, env.runner.readyCount)
        assertEquals(0, env.selector.state.consecutiveFailures)
    }

    private fun completeBootSetTwo(env: TestEnv) {
        env.events.events.add(ResumeEvent("youtube", 100))
        env.events.events.add(ResumeEvent("applemusic", 120))
        env.scheduler.advanceBy(200)
    }

    @Test
    fun pendingBootSet_preservesNoCurtainAndUncountedTimeout() {
        val env = TestEnv()
        env.runner.openForBoot(2)
        env.runner.openForBoot(3)
        completeBootSetTwo(env)
        assertEquals(3, env.runner.currentIndex)
        assertEquals(SplitCall("youtube", "maps", SplitRatio.R5_5), env.vendor.calls.last())
        assertEquals(0, env.curtainView.shownTargets.size)
        env.scheduler.advanceBy(9999)
        assertNotNull(env.runner.opening.value)
        env.scheduler.advanceBy(1)
        assertNull(env.runner.opening.value)
        assertEquals(0, env.selector.state.consecutiveFailures)
    }

    @Test
    fun pendingBootHome_startsHomeWithoutCurtain() {
        val env = TestEnv()
        env.runner.openForBoot(2)
        env.runner.openForBoot(0)
        completeBootSetTwo(env)
        assertEquals(1, env.startHomeCount)
        assertEquals(0, env.runner.currentIndex)
        assertEquals(0, env.lastIndex.lastSetIndex)
        assertNull(env.runner.lastOpenedPair)
        assertNull(env.runner.lastOpenedAtMs)
        assertEquals(0, env.curtainView.shownTargets.size)
    }

    @Test
    fun pendingLatestRequest_preservesItsOwnRoute() {
        val normal = TestEnv()
        normal.runner.openForBoot(2)
        normal.runner.openForBoot(1)
        normal.runner.open(3)
        completeBootSetTwo(normal)
        assertEquals(3, normal.runner.currentIndex)
        assertEquals(1, normal.curtainView.shownTargets.size)
        assertTrue(normal.curtain.isShowing)

        val boot = TestEnv()
        boot.runner.openForBoot(2)
        boot.runner.open(1)
        boot.runner.openForBoot(3)
        completeBootSetTwo(boot)
        assertEquals(3, boot.runner.currentIndex)
        assertEquals(0, boot.curtainView.shownTargets.size)
        assertFalse(boot.curtain.isShowing)
    }

    @Test
    fun nextAfterPendingBoot_usesPendingIndexAndNormalRoute() {
        val env = TestEnv()
        env.runner.openForBoot(1)
        env.runner.openForBoot(2)
        env.runner.next()
        env.events.events.add(ResumeEvent("youtube", 100))
        env.runner.panelResumedInSplit()
        env.scheduler.advanceBy(200)
        assertEquals(3, env.runner.currentIndex)
        assertEquals(SplitCall("youtube", "maps", SplitRatio.R5_5), env.vendor.calls.last())
        assertEquals(1, env.curtainView.shownTargets.size)
        assertTrue(env.curtain.isShowing)
    }

    @Test
    fun retryEntryMissing_disablesVendorImmediately() {
        val env = TestEnv()
        env.runner.open(2)
        env.scheduler.advanceBy(2999)
        env.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
        env.scheduler.advanceBy(1)
        assertEquals(2, env.vendor.calls.size)
        assertFalse(env.selector.state.vendorUsable)
        assertEquals(FailReason.EntryMissing, env.selector.state.lastFailure)
        assertEquals(listOf(StartAppCall("youtube", false)), env.apps.startAppCalls)
        assertEquals(1, env.messenger.splitUnavailableCount)
        assertEquals(listOf(Notice.SplitFailed("youtube")), env.messenger.notices)
        assertNull(env.runner.opening.value)
    }

    @Test
    fun retryException_countsOnce_andCancelsTimeout() {
        val env = TestEnv()
        env.runner.open(2)
        env.scheduler.advanceBy(2999)
        env.vendor.result = LaunchResult.Failed(FailReason.Exception)
        env.scheduler.advanceBy(1)
        assertEquals(1, env.selector.state.consecutiveFailures)
        assertEquals(FailReason.Exception, env.selector.state.lastFailure)
        assertEquals(listOf(HideReason.Failed), env.curtainView.hiddenReasons)
        assertNull(env.runner.opening.value)
        env.scheduler.advanceBy(7000)
        assertEquals(1, env.selector.state.consecutiveFailures)
        assertEquals(2, env.vendor.calls.size)
        assertEquals(0, env.messenger.switchFailedCount)
    }

    @Test
    fun bootRetryException_countsKnownFailureWithoutCurtain() {
        val env = TestEnv()
        env.runner.openForBoot(2)
        env.scheduler.advanceBy(2999)
        env.vendor.result = LaunchResult.Failed(FailReason.Exception)
        env.scheduler.advanceBy(1)
        assertEquals(1, env.selector.state.consecutiveFailures)
        assertEquals(FailReason.Exception, env.selector.state.lastFailure)
        assertEquals(listOf(StartAppCall("youtube", false)), env.apps.startAppCalls)
        assertNull(env.runner.opening.value)
        assertEquals(0, env.curtainView.shownTargets.size)
        env.scheduler.advanceBy(7000)
        assertEquals(1, env.selector.state.consecutiveFailures)
        assertEquals(FailReason.Exception, env.selector.state.lastFailure)
        assertEquals(2, env.vendor.calls.size)
    }

    @Test
    fun linkRetryFailure_callsFallbackOnce() {
        val env = TestEnv()
        var calls = 0
        env.runner.openForLink("youtube", "com.android.chrome", onReady = {}) { calls++ }
        env.scheduler.advanceBy(2999)
        env.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
        env.scheduler.advanceBy(1)
        assertEquals(1, calls)
        assertNull(env.runner.opening.value)
        assertEquals(listOf(HideReason.Failed), env.curtainView.hiddenReasons)
        env.scheduler.advanceBy(7000)
        assertEquals(1, calls)
    }

    @Test
    fun queryFailure_threeOperations_doNotDisableVendor() {
        val env = TestEnv()
        env.events.queryFails = true
        repeat(3) { operation ->
            env.runner.open(2)
            env.scheduler.advanceBy(3499)
            assertNotNull(env.runner.opening.value)
            env.scheduler.advanceBy(1)
            assertNull(env.runner.opening.value)
            assertEquals(operation + 1, env.vendor.calls.size)
            assertEquals(List(operation + 1) { HideReason.Timed }, env.curtainView.hiddenReasons)
            assertEquals(0, env.selector.state.consecutiveFailures)
            assertTrue(env.selector.state.vendorUsable)
            assertEquals(0, env.messenger.switchFailedCount)
            assertEquals(0, env.runner.readyCount)
        }
    }

    @Test
    fun queryFailureDuringWait_stopsRetryAndTimeoutCounting() {
        val env = TestEnv()
        env.runner.open(2)
        env.scheduler.advanceBy(1000)
        env.events.queryFails = true
        env.scheduler.advanceBy(2000)
        assertEquals(1, env.vendor.calls.size)
        env.scheduler.advanceBy(499)
        assertNotNull(env.runner.opening.value)
        env.scheduler.advanceBy(1)
        assertNull(env.runner.opening.value)
        assertFalse(env.curtain.isShowing)
        assertEquals(listOf(HideReason.Ready), env.curtainView.hiddenReasons)
        env.scheduler.advanceBy(6500)
        assertEquals(0, env.selector.state.consecutiveFailures)
        assertEquals(0, env.runner.readyCount)
        assertEquals(0, env.messenger.switchFailedCount)
    }

    @Test
    fun linkQueryFailureDuringWait_callsFallbackOnce() {
        val env = TestEnv()
        var calls = 0
        env.runner.openForLink("youtube", "com.android.chrome", onReady = {}) { calls++ }
        env.scheduler.advanceBy(1000)
        env.events.queryFails = true
        env.scheduler.advanceBy(2499)
        assertEquals(0, calls)
        env.scheduler.advanceBy(1)
        assertEquals(1, calls)
        assertNull(env.runner.opening.value)
        env.scheduler.advanceBy(6500)
        assertEquals(1, calls)
        assertEquals(0, env.selector.state.consecutiveFailures)
        assertEquals(0, env.runner.readyCount)
    }

    @Test
    fun futureResumeEvents_doNotCompleteBeforeTheirTime() {
        val env = TestEnv()
        env.runner.open(2)
        env.events.events.add(ResumeEvent("youtube", 250L))
        env.events.events.add(ResumeEvent("applemusic", 280L))
        env.scheduler.advanceBy(200L)
        assertEquals(0, env.runner.readyCount)
        assertNotNull(env.runner.opening.value)
        env.scheduler.advanceBy(200L)
        assertEquals(1, env.runner.readyCount)
        assertNull(env.runner.opening.value)
    }

    @Test
    fun openForLink_opensVendorWithBrowserRight_keepsLastIndex() {
        val env = TestEnv(initialLastSetIndex = 2)
        env.installed.add("org.videolan.vlc")
        env.scheduler.advanceBy(123)
        val index = env.runner.currentIndex
        val last = env.lastIndex.lastSetIndex
        assertTrue(env.runner.openForLink("org.videolan.vlc", "com.android.chrome", onReady = {}) {})
        assertEquals(listOf(SplitCall("org.videolan.vlc", "com.android.chrome", SplitRatio.R5_5)), env.vendor.calls)
        assertTrue(env.curtain.isShowing)
        assertEquals(index, env.runner.currentIndex)
        assertEquals(last, env.lastIndex.lastSetIndex)
        assertEquals("org.videolan.vlc" to "com.android.chrome", env.runner.lastOpenedPair)
        assertEquals(123L, env.runner.lastOpenedAtMs)
    }

    @Test
    fun openForLink_whileOpening_ignored() {
        val env = TestEnv()
        env.installed.add("org.videolan.vlc")
        var calls = 0
        env.runner.open(1)
        assertFalse(env.runner.openForLink("org.videolan.vlc", "com.android.chrome", onReady = {}) { calls++ })
        assertEquals(1, env.vendor.calls.size)
        assertEquals(0, calls)
    }

    @Test
    fun openForLink_launchFailed_callsNotSplitOnce() {
        val env = TestEnv()
        env.installed.add("org.videolan.vlc")
        env.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
        var calls = 0
        assertTrue(env.runner.openForLink("org.videolan.vlc", "com.android.chrome", onReady = {}) { calls++ })
        env.scheduler.advanceBy(10000)
        assertEquals(1, calls)
    }

    @Test
    fun openForLink_timeout_callsNotSplitOnce() {
        val env = TestEnv()
        env.installed.add("org.videolan.vlc")
        var calls = 0
        env.runner.openForLink("org.videolan.vlc", "com.android.chrome", onReady = {}) { calls++ }
        env.scheduler.advanceBy(4000)
        assertEquals(listOf(HideReason.Safety), env.curtainView.hiddenReasons)
        assertEquals(1, calls)
        env.scheduler.advanceBy(5000)
        assertEquals(1, calls)
    }

    @Test
    fun openForLink_ready_doesNotCallNotSplit() {
        val env = TestEnv()
        env.installed.add("org.videolan.vlc")
        var calls = 0
        env.runner.openForLink("org.videolan.vlc", "com.android.chrome", onReady = {}) { calls++ }
        env.events.events.add(ResumeEvent("org.videolan.vlc", 100))
        env.events.events.add(ResumeEvent("com.android.chrome", 120))
        env.scheduler.advanceBy(200)
        assertFalse(env.curtain.isShowing)
        assertEquals(listOf(HideReason.Ready), env.curtainView.hiddenReasons)
        env.scheduler.advanceBy(5000)
        assertEquals(0, calls)
    }

    @Test
    fun open_afterLinkSuccess_noStaleFallback() {
        val env = TestEnv()
        env.installed.add("org.videolan.vlc")
        var calls = 0
        env.runner.openForLink("org.videolan.vlc", "com.android.chrome", onReady = {}) { calls++ }
        env.events.events.add(ResumeEvent("org.videolan.vlc", 100))
        env.events.events.add(ResumeEvent("com.android.chrome", 120))
        env.scheduler.advanceBy(200)
        assertFalse(env.curtain.isShowing)
        env.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)
        env.runner.open(1)
        assertEquals(2, env.vendor.calls.size)
        assertEquals(0, calls)
    }

    @Test
    fun lastOpenedAtMs_clearedByHome() {
        val env = TestEnv()
        env.scheduler.advanceBy(123)
        env.runner.open(1)
        assertEquals(123L, env.runner.lastOpenedAtMs)
        env.events.events.add(ResumeEvent("youtube", 150))
        env.runner.panelResumedInSplit()
        env.scheduler.advanceBy(200)
        assertNull(env.runner.opening.value)
        env.runner.home()
        assertNull(env.runner.lastOpenedAtMs)
    }


    @Test fun link_ready_callsOnReadyOnce() {
        val e = TestEnv()
        var ready = 0; var failed = 0
        assertTrue(e.runner.openForLink("youtube", "com.android.chrome", { ready++ }, { failed++ }))
        assertEquals(0, ready)
        e.events.events.add(ResumeEvent("youtube", 100))
        e.events.events.add(ResumeEvent("com.android.chrome", 120))
        e.scheduler.advanceBy(200)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertEquals(1, ready); assertEquals(0, failed)
        e.scheduler.advanceBy(10000)
        assertEquals(1, ready); assertEquals(0, failed)
    }
    @Test fun link_timed_callsOnReadyOnce() {
        val e = TestEnv(watcherAvailable = false)
        var ready = 0; var failed = 0
        e.runner.openForLink("youtube", "com.android.chrome", { ready++ }, { failed++ })
        e.scheduler.advanceBy(3499)
        assertEquals(0, ready)
        e.scheduler.advanceBy(1)
        assertEquals(listOf(HideReason.Timed), e.curtainView.hiddenReasons)
        assertEquals(1, ready); assertEquals(0, failed)
        e.scheduler.advanceBy(10000)
        assertEquals(1, ready); assertEquals(0, failed)
    }
    @Test fun link_safety_callsNotSplitOnce() {
        val e = TestEnv()
        var ready = 0; var failed = 0
        e.runner.openForLink("youtube", "com.android.chrome", { ready++ }, { failed++ })
        e.scheduler.advanceBy(4000)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
        assertEquals(0, ready); assertEquals(1, failed)
        e.scheduler.advanceBy(10000)
        assertEquals(0, ready); assertEquals(1, failed)
    }
    @Test fun link_overridden_callsNeither() {
        listOf<(SetRunner) -> Unit>({ it.next() }, { it.prev() }, { it.home() },
            { it.open(0) }, { it.openForBoot(0) }).forEach { override ->
            val e = TestEnv()
            var ready = 0; var failed = 0
            e.runner.openForLink("youtube", "com.android.chrome", { ready++ }, { failed++ })
            override(e.runner)
            e.scheduler.advanceBy(10000)
            assertEquals(0, ready); assertEquals(0, failed)
        }
    }
    @Test fun link_secondLink_cancelsFirstCallbacks() {
        val e = TestEnv()
        var calls = 0
        e.runner.openForLink("youtube", "com.android.chrome", { calls++ }, { calls++ })
        assertFalse(e.runner.openForLink("maps", "com.android.chrome", { calls++ }, { calls++ }))
        e.events.events.add(ResumeEvent("youtube", 100))
        e.events.events.add(ResumeEvent("com.android.chrome", 120))
        e.scheduler.advanceBy(10000)
        assertEquals(0, calls)
        assertEquals(1, e.vendor.calls.size)
    }
    @Test fun link_singleLaunchFallback_callsNotSplitOnly() {
        val e = TestEnv()
        var ready = 0; var failed = 0
        e.runner.openForLink("missing", "com.android.chrome", { ready++ }, { failed++ })
        assertEquals(0, ready); assertEquals(1, failed)
        assertEquals(listOf(StartAppCall("com.android.chrome", false)), e.apps.startAppCalls)
        e.scheduler.advanceBy(10000)
        assertEquals(0, ready); assertEquals(1, failed)
    }
    @Test fun link_monitoringUnavailableFromStart_timed_callsOnReady() {
        val e = TestEnv()
        e.events.queryFails = true
        var ready = 0; var failed = 0
        e.runner.openForLink("youtube", "com.android.chrome", { ready++ }, { failed++ })
        e.scheduler.advanceBy(3500)
        assertEquals(listOf(HideReason.Timed), e.curtainView.hiddenReasons)
        assertEquals(1, ready); assertEquals(0, failed)
    }
    @Test fun link_rightIsBrowserInVendorCall() {
        val e = TestEnv()
        e.runner.openForLink("youtube", "com.brave.browser", {}, {})
        assertEquals(listOf(SplitCall("youtube", "com.brave.browser", SplitRatio.R5_5)), e.vendor.calls)
        assertEquals(com.gt8d.launcher.curtain.SlotPreview.App("com.brave.browser", "com.brave.browser"),
            e.curtainView.shownTargets.single().right)
        assertEquals(0, e.runner.currentIndex)
        assertEquals(0, e.runner.currentIndexFlow.value)
    }

    private data class SplitCall(
        val left: String,
        val right: String,
        val ratio: SplitRatio,
    )

    private data class StartAppCall(
        val pkg: String,
        val adjacent: Boolean,
    )

    private class FakeSplitLauncher(
        var result: LaunchResult = LaunchResult.Started,
    ) : SplitLauncher {
        val calls = mutableListOf<SplitCall>()
        var onOpen: () -> Unit = {}
        override fun open(left: String, right: String, ratio: SplitRatio): LaunchResult {
            calls.add(SplitCall(left, right, ratio))
            onOpen()
            return result
        }
    }

    private class FakeActivityLauncher : ActivityLauncher {
        val redirectCalls = mutableListOf<Pair<SplitRedirect, Boolean>>()
        val redirectVendorCallCounts = mutableListOf<Int>()
        var vendorCallCount: () -> Int = { 0 }
        var redirectResult = true
        var onRedirect: () -> Unit = {}
        override fun startRedirect(redirect: SplitRedirect, adjacent: Boolean): Boolean {
            redirectCalls.add(redirect to adjacent)
            redirectVendorCallCounts.add(vendorCallCount())
            onRedirect()
            return redirectResult
        }
        var startAppResult = true
        val startAppCalls = mutableListOf<StartAppCall>()
        val unresizeablePkgs = mutableSetOf<String>()

        override fun canResolve(pkg: String, cls: String): Boolean = true
        override fun start(spec: LaunchSpec) {}
        override fun startApp(pkg: String, adjacent: Boolean): Boolean {
            startAppCalls.add(StartAppCall(pkg, adjacent))
            return startAppResult
        }
        override fun isResizeable(pkg: String): Boolean = pkg !in unresizeablePkgs
    }

    private class FakeCurtainView : CurtainView {
        var onShow: () -> Unit = {}
        val shownTargets = mutableListOf<CurtainTarget>()
        val updatedTargets = mutableListOf<CurtainTarget>()
        var showProgressCount = 0
        val hiddenReasons = mutableListOf<HideReason>()

        override fun show(target: CurtainTarget) {
            shownTargets.add(target)
            onShow()
        }
        override fun update(target: CurtainTarget) {
            updatedTargets.add(target)
        }
        override fun showProgress() {
            showProgressCount++
        }
        override fun hide(reason: HideReason) {
            hiddenReasons.add(reason)
        }
    }

    private class FakeForegroundEvents(
        private val nowMs: () -> Long,
        var isAvailable: Boolean = true,
    ) : ForegroundEvents {
        val events = mutableListOf<ResumeEvent>()
        val queries = mutableListOf<Long>()
        var queryFails = false
        override fun available(): Boolean = isAvailable
        override fun resumedSince(sinceMs: Long): List<ResumeEvent> {
            queries.add(sinceMs)
            if (queryFails) throw ForegroundEventsUnavailableException()
            return events.filter { it.timeMs >= sinceMs && it.timeMs <= nowMs() }
        }
    }

    private class MemorySplitModeStore(
        var state: SplitModeState = SplitModeState(),
    ) : SplitModeStore {
        override fun load(): SplitModeState = state
        override fun save(state: SplitModeState) {
            this.state = state
        }
    }

    private class MemoryLastIndexStore(
        override var lastSetIndex: Int = 0,
    ) : LastIndexStore

    private class FakeMessenger : Messenger {
        val notices = mutableListOf<Notice>()
        val splitUnavailableCount get() = notices.count { it is Notice.SplitFailed || it is Notice.SplitUnsupported }
        val switchFailedCount get() = notices.count { it == Notice.Slow }
        override fun show(notice: Notice) { notices.add(notice) }
    }

    private class MemoryStockState : StockLauncherWarmupState {
        override var bootId = "count:1"
        override var warmedBootId: String? = bootId
        override var retryWarmupBootId: String? = null
    }

    private class FakeDirectClient(private val available: () -> Boolean) : DirectSplitClient {
        val scripts = mutableListOf<String>()
        override fun isAvailable() = available()
        override fun send(script: String): Boolean { scripts.add(script); return true }
        fun lastId() = Regex("--es id (\\S+)").find(scripts.last())!!.groupValues[1]
    }

    private class TestEnv(
        initialLastSetIndex: Int = 0,
        watcherAvailable: Boolean = true,
        ownTaskExists: () -> Boolean = { true },
        var loading: Boolean = false,
        private val scope: CoroutineScope? = null,
        private val homeVisible: () -> Boolean = { false },
        val pip: FakePip = FakePip(),
        private val directScheduler: FakeScheduler? = null,
        poll: ForegroundPoll = ForegroundPoll.Immediate,
    ) {
        val ownPkg = "com.gt8d.launcher"
        var config = LauncherConfig(
            screenSets = listOf(
                ScreenSet("set1", Slot.App("youtube"), Slot.Panel, SplitRatio.R6_4),
                ScreenSet("set2", Slot.App("youtube"), Slot.App("applemusic"), SplitRatio.R6_4),
                ScreenSet("set3", Slot.App("youtube"), Slot.App("maps"), SplitRatio.R5_5),
            ),
            homeApps = emptyList(),
            panelApps = emptyList(),
            dockApps = emptyList(),
            idleApp = "applemusic",
        )
        var installed = mutableSetOf("youtube", "applemusic", "maps", ownPkg, "com.gt8d.launcher.panel")
        val lastIndex = MemoryLastIndexStore(initialLastSetIndex)
        val store = MemorySplitModeStore()
        var dReady = false
        var directAvailable = false
        val directClient = FakeDirectClient { directAvailable }
        val diagClient = FakeDirectClient { true }
        val selector = SplitModeSelector(store) { dReady }.also { it.directAvailable = { directAvailable } }
        val vendor = FakeSplitLauncher()
        val appPair = FakeSplitLauncher()
        val apps = FakeActivityLauncher()
        val scheduler = FakeScheduler()
        val events = FakeForegroundEvents(nowMs = { scheduler.nowMs() }, isAvailable = watcherAvailable)
        val watcher = ForegroundWatcher(events, poll)
        val warm = WarmTracker(ownPkg, ownTaskExists)
        val stockState = MemoryStockState()
        var stockStarts = 0
        val stockStartTimes = mutableListOf<Long>()
        var stockStartResult = true
        fun createWarmup() = StockLauncherWarmup(scheduler, scheduler, watcher, stockState, {
            stockStarts++
            stockStartTimes.add(scheduler.nowMs())
            stockStartResult
        })
        val curtainView = FakeCurtainView()
        val curtain = CurtainController(scheduler, curtainView)
        var startHomeCount = 0
        val messenger = FakeMessenger()
        val labels = mutableMapOf<String, String>()
        var redirects = SplitRedirects { null }

        init { apps.vendorCallCount = { vendor.calls.size } }

        fun createRunner(indexStore: LastIndexStore = lastIndex) = SetRunner(
            SetRunnerDeps(
                config = { if (loading) null else config },
                installed = { installed },
                lastIndex = indexStore,
                selector = selector,
                vendor = vendor,
                appPair = appPair,
                apps = apps,
                redirects = SplitRedirects { redirects.forPackage(it) },
                pip = pip,
                pauseIfPlaying = { pkg ->
                    pip.actions.add("pause $pkg")
                    pip.pauseIfPlaying(pkg)
                },
                playPackage = { pkg ->
                    pip.actions.add("play $pkg")
                    pip.playPackage(pkg)
                },
                direct = DirectSplitRunner(directClient, directScheduler ?: scheduler, { "$it/.Main" }, { true }),
                diag = com.gt8d.launcher.selfcare.DiagCapture(diagClient, scheduler),
                watcher = watcher,
                warm = warm,
                stockLauncherWarmup = createWarmup(),
                curtain = curtain,
                scheduler = scheduler,
                clock = scheduler,
                ownPkg = ownPkg,
                panelHostPkg = "com.gt8d.launcher.panel",
                labelFor = { labels[it] ?: it },
                startHome = { startHomeCount++ },
                messenger = messenger,
                homeVisible = homeVisible,
                scope = scope,
                updateConfig = { f -> config = f(config) },
            ),
        )
        val runner = createRunner()
    }

    private fun TestEnv.reply(outcome: DirectSplitOutcome) =
        DirectSplitPending.deliver(directClient.lastId(), DirectSplitResult(outcome, "x", 960))

    private fun TestEnv.notRun(reason: String, id: String = directClient.lastId()) =
        DirectSplitPending.deliver(id, DirectSplitResult(DirectSplitOutcome.NotRun, reason, 0))

    private fun TestEnv.advanceToSwap() {
        assertTrue(notRun("idle_timeout_start"))
        assertEquals(2, directClient.scripts.size)
        assertTrue(directClient.scripts.last().contains("switchSplitPosition"))
    }

    @Test fun swapUncertain_closesImmediatelyWithoutRetryPlaybackOrFailureCountChange() {
        for (reason in listOf(
            "exit_not_idle", "split_still_active", "start_right", "start_left",
            "targets_not_fullscreen", "idle_timeout_before_split", "task_unknown_to_shell",
        )) {
            val e = playingPipEnv(direct = true)
            e.stockState.warmedBootId = null
            e.selector.onFailure(FailReason.Exception, countable = true)
            val before = e.selector.state
            e.runner.open(1)
            e.clearPip()
            e.advanceToSwap()
            assertTrue(e.notRun(reason))
            assertFalse(reason, e.curtain.isShowing)
            assertNull(e.runner.opening.value)
            assertEquals(listOf(HideReason.Failed), e.curtainView.hiddenReasons)
            assertFalse(e.reply(DirectSplitOutcome.Ok))
            e.scheduler.advanceBy(60_000)
            assertEquals(2, e.directClient.scripts.size)
            assertTrue(e.vendor.calls.isEmpty())
            assertTrue(e.appPair.calls.isEmpty())
            assertEquals(0, e.stockStarts)
            assertTrue(e.events.queries.isEmpty())
            assertTrue(e.apps.startAppCalls.isEmpty())
            assertTrue(e.apps.redirectCalls.isEmpty())
            assertEquals(listOf("pause youtube", "expand youtube"), e.pip.actions)
            assertEquals(listOf(Notice.SplitUncertain), e.messenger.notices)
            assertEquals(before, e.selector.state)
            assertTrue(e.diagClient.scripts.isEmpty())
            assertEquals(0, e.startHomeCount)
            assertEquals(0, e.runner.readyCount)
            assertNull(e.runner.lastReadyAtMs)
            assertEquals(1, e.lastIndex.lastSetIndex)
        }
    }

    @Test fun swapSkippedExit_canStillUseVendorOnce() {
        for (reason in listOf("exit_not_idle_no_task", "split_still_active_no_task")) {
            val e = directEnv(false)
            e.runner.open(2)
            e.advanceToSwap()
            assertTrue(e.notRun(reason))
            assertEquals(listOf(SplitCall("youtube", "applemusic", SplitRatio.R6_4)), e.vendor.calls)
            finishApps(e)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
            assertTrue(e.messenger.notices.isEmpty())
        }
    }

    @Test fun swapUncertain_linkFallsBackOnlyOnceUnlessCancelledOrHomeVisibleAfterIntent() {
        for (action in listOf("none", "cancel", "home", "next")) {
            val e = directEnv(action == "home")
            var ready = 0
            var fallback = 0
            assertTrue(e.runner.openForLink("youtube", "maps", { ready++ }, { fallback++ }))
            e.advanceToSwap()
            val id = e.directClient.lastId()
            when (action) {
                "cancel" -> e.runner.cancelOpening()
                "home" -> e.runner.onHomeIntent()
                "next" -> e.runner.open(2)
            }
            assertTrue(e.notRun("start_left", id))
            assertFalse(e.notRun("start_left", id))
            if (action == "next") {
                assertEquals(2, e.runner.currentIndex)
                assertTrue(e.reply(DirectSplitOutcome.Ok))
            }
            e.scheduler.advanceBy(60_000)
            assertEquals(0, ready)
            assertEquals(action, if (action == "none") 1 else 0, fallback)
            val cancelled = action == "cancel" || action == "home"
            assertEquals(if (cancelled) HideReason.Cancelled else HideReason.Failed, e.curtainView.hiddenReasons.first())
            assertEquals(if (cancelled) emptyList() else listOf(Notice.SplitUncertain), e.messenger.notices)
            assertTrue(e.apps.startAppCalls.isEmpty())
            assertTrue(e.vendor.calls.isEmpty())
            assertEquals(0, e.selector.state.consecutiveFailures)
            assertNull(e.runner.opening.value)
        }
    }

    @Test fun swapUncertain_pendingSetOrHomeRunsOnceAndOldResultCannotAffectIt() {
        for (next in listOf(3, SetNavigator.HOME)) {
            val e = directEnv(false)
            e.runner.open(2)
            e.advanceToSwap()
            val id = e.directClient.lastId()
            e.runner.open(next)
            assertEquals(2, e.directClient.scripts.size)
            assertTrue(e.notRun("exit_not_idle", id))
            assertEquals(next, e.runner.currentIndex)
            assertFalse(late(e, id))
            if (next == 3) {
                assertEquals("youtube" to "maps", e.runner.lastOpenedPair)
                assertTrue(e.curtain.isShowing)
                assertTrue(e.reply(DirectSplitOutcome.Ok))
            }
            e.scheduler.advanceBy(60_000)
            assertEquals(if (next == 3) 3 else 2, e.directClient.scripts.size)
            assertEquals(if (next == 3) 0 else 1, e.startHomeCount)
            assertEquals(listOf(HideReason.Failed, HideReason.Ready), e.curtainView.hiddenReasons)
            assertTrue(e.vendor.calls.isEmpty())
            assertTrue(e.apps.startAppCalls.isEmpty())
        }
    }

    @Test fun swapCancelled_lateUncertainOnlyGuardsHomeUntilNextOperation() {
        for (newSet in listOf(false, true)) {
            val e = directEnv(false)
            e.runner.open(2)
            e.advanceToSwap()
            val id = e.directClient.lastId()
            e.runner.next()
            e.runner.cancelOpening()
            assertEquals(1, e.startHomeCount)
            assertEquals(2, e.directClient.scripts.size)
            if (newSet) e.runner.open(1)
            assertTrue(e.notRun("task_unknown_to_shell", id))
            assertFalse(late(e, id))
            assertEquals(if (newSet) 1 else 2, e.startHomeCount)
            assertEquals(listOf(HideReason.Cancelled), e.curtainView.hiddenReasons)
            if (newSet) assertTrue(e.reply(DirectSplitOutcome.Ok))
            assertTrue(e.messenger.notices.isEmpty())
            assertTrue(e.apps.startAppCalls.isEmpty())
            assertTrue(e.vendor.calls.isEmpty())
            assertEquals(0, e.selector.state.consecutiveFailures)
        }
    }

    @Test fun swapUncertain_bootTimeoutBeforeOrAfterResultDoesNotForceHome() {
        for (timeoutFirst in listOf(false, true)) {
            val e = directEnv(false)
            e.runner.openForBoot(2)
            e.advanceToSwap()
            if (timeoutFirst) {
                e.scheduler.advanceBy(14_000)
                e.runner.abortBootToHome(timedOut = true)
                assertTrue(e.curtain.isShowing)
            }
            assertTrue(e.notRun("idle_timeout_before_split"))
            if (!timeoutFirst) e.runner.abortBootToHome(timedOut = true)
            assertEquals(0, e.startHomeCount)
            assertEquals(2, e.lastIndex.lastSetIndex)
            assertNull(e.runner.opening.value)
            assertEquals(listOf(HideReason.Failed), e.curtainView.hiddenReasons)
            e.runner.abortBootToHome(timedOut = false)
            assertEquals(1, e.startHomeCount)
        }
    }

    @Test fun direct_resultWithoutMonitoring_skipsHistoryEvenAfterThirteenSeconds() {
        for (outcome in listOf(DirectSplitOutcome.Ok, DirectSplitOutcome.Fail)) {
            val e = directEnv(false)
            e.runner.openForBoot(2)
            e.scheduler.advanceBy(14_000)
            assertTrue(e.curtain.isShowing)
            assertTrue(e.events.queries.isEmpty())
            e.reply(outcome)
            val reason = if (outcome == DirectSplitOutcome.Ok) HideReason.Ready else HideReason.Failed
            assertEquals(listOf(reason), e.curtainView.hiddenReasons)
            assertTrue(e.events.queries.isEmpty())
        }
    }

    @Test fun monitoredLaunch_readsHistoryOnceBeforePolling_withOrWithoutCurtain() {
        for (mode in listOf("missing", "leftOnly", "appPair", "vendor")) {
            for (boot in listOf(false, true)) {
                val e = TestEnv()
                when (mode) {
                    "missing" -> e.installed.remove("applemusic")
                    "leftOnly" -> e.selector.onBoot(false)
                    "appPair" -> { e.dReady = true; e.selector.onBoot(false) }
                }
                e.scheduler.advanceBy(50)
                if (boot) e.runner.openForBoot(2) else e.runner.open(2)
                assertEquals(mode, listOf(50L), e.events.queries)
                finishApps(e)
                assertEquals(mode, 1, e.runner.readyCount)
            }
        }
    }

    private fun TestEnv.failPreviousQuery() {
        events.queryFails = true
        watcher.foregroundPkgsSince(scheduler.nowMs())
        assertFalse(watcher.available())
        events.queryFails = false
        events.queries.clear()
    }

    @Test fun direct_notRun_recoversPreviousQueryFailureBeforeVendorWarmupOrSplit() {
        for (cold in listOf(false, true)) {
            val e = directEnv(false)
            if (cold) e.stockState.warmedBootId = null
            e.failPreviousQuery()
            e.scheduler.advanceBy(50)
            e.runner.open(2)
            e.reply(DirectSplitOutcome.NotRun)
            e.scheduler.advanceBy(100)
            assertTrue(e.events.queries.isEmpty())
            e.reply(DirectSplitOutcome.NotRun)
            assertEquals(listOf(50L), e.events.queries)
            assertTrue(e.watcher.available())
            if (cold) {
                e.events.events.add(ResumeEvent(SetRunner.STOCK_LAUNCHER_PKG, 351))
                e.scheduler.advanceBy(600)
                assertEquals(listOf(50L, 350L), e.events.queries)
            }
            assertEquals(1, e.vendor.calls.size)
            finishApps(e)
            assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        }
    }

    @Test fun direct_withoutUsageAccess_okCompletesAndVendorFallbackUsesTimedCurtain() {
        val e = TestEnv(watcherAvailable = false).apply { directAvailable = true }
        e.runner.open(2)
        e.reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        e.runner.open(3)
        repeat(2) { e.reply(DirectSplitOutcome.NotRun) }
        e.scheduler.advanceBy(WarmTracker.COLD_MS)
        assertEquals(listOf(HideReason.Ready, HideReason.Timed), e.curtainView.hiddenReasons)
        assertEquals(1, e.vendor.calls.size)
        assertTrue(e.events.queries.isEmpty())
        assertEquals(0, e.selector.state.consecutiveFailures)
    }

    @Test fun direct_cancelAfterQueryFailure_stillGuardsAgainstLateResult() {
        val e = directEnv(false)
        e.failPreviousQuery()
        e.runner.open(2)
        assertTrue(e.events.queries.isEmpty())
        e.runner.cancelOpening()
        assertEquals(listOf(0L), e.events.queries)
        assertTrue(e.reply(DirectSplitOutcome.Ok))
        assertEquals(2, e.startHomeCount)
        assertEquals(0, e.runner.readyCount)
    }

    @Test fun direct_coldMaps_readsHistoryOnlyWhenDelayedRedirectIsDue() {
        val e = mapsEnv(panel = false).apply { directAvailable = true }
        e.failPreviousQuery()
        e.runner.open(1)
        e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, 100))
        e.scheduler.advanceBy(200)
        e.reply(DirectSplitOutcome.Ok)
        e.scheduler.advanceBy(2499)
        assertTrue(e.events.queries.isEmpty())
        e.scheduler.advanceBy(1)
        assertEquals(listOf(0L), e.events.queries)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
    }

    @Test fun direct_coldMaps_rechecksPlacementDeadlineAndCancellationAfterRead() {
        for (change in listOf("placement", "deadline", "cancel", "none")) {
            val poll = DelayedHistory()
            val e = mapsEnv(poll = poll).apply { directAvailable = true }
            e.runner.open(1)
            e.runner.panelPlacementChanged(PanelPlacement.Right)
            e.events.events.add(ResumeEvent(Defaults.PKG_MAPS, 100))
            e.scheduler.advanceBy(200)
            e.reply(DirectSplitOutcome.Ok)
            e.scheduler.advanceBy(2500)
            assertEquals(1, poll.count)
            assertTrue(e.events.queries.isEmpty())
            when (change) {
                "placement" -> e.runner.panelPlacementChanged(null)
                "deadline" -> e.scheduler.advanceBy(3001)
                "cancel" -> e.runner.cancelOpening()
            }
            poll.complete()
            assertEquals(if (change == "none") listOf(mapsFreeDriveCall()) else emptyList(), e.apps.redirectCalls)
        }
    }

    @Test fun direct_cancelGuardsLateResultEvenWhileRecoveryReadIsPending() {
        val poll = DelayedHistory()
        val e = TestEnv(poll = poll).apply { directAvailable = true }
        e.failPreviousQuery()
        e.runner.open(2)
        e.runner.cancelOpening()
        assertEquals(1, poll.count)
        assertTrue(e.reply(DirectSplitOutcome.Ok))
        assertEquals(2, e.startHomeCount)
        poll.complete()
        assertFalse(e.watcher.available())
        e.scheduler.advanceBy(1000)
        assertEquals(0, poll.count)
    }

    @Test fun direct_safetyAfterQueryFailure_allowsLateRedirectOnProgress() {
        val e = TestEnv(directScheduler = FakeScheduler()).apply { directAvailable = true }
        val redirect = mapsFreeDriveCall().first
        e.redirects = SplitRedirects { if (it == "youtube") redirect else null }
        e.warm.markForeground(redirect.targetPkg)
        e.failPreviousQuery()
        e.runner.open(2)
        e.events.events.add(ResumeEvent(redirect.targetPkg, 100))
        e.scheduler.advanceBy(DirectSplitScript.DIRECT_CURTAIN_SAFETY_MS)
        assertEquals(listOf(HideReason.Safety), e.curtainView.hiddenReasons)
        assertEquals(listOf(0L), e.events.queries)
        assertTrue(e.apps.redirectCalls.isEmpty())
        e.events.events.add(ResumeEvent("applemusic", e.scheduler.nowMs()))
        e.scheduler.advanceBy(SetRunner.POLL_MS)
        assertEquals(listOf(mapsFreeDriveCall()), e.apps.redirectCalls)
    }

    @Test fun direct_holdsCurtainUntilOk_withoutVendorOrWarmup() {
        val e = TestEnv().apply { directAvailable = true; stockState.warmedBootId = null }
        e.runner.open(2)
        assertEquals(1, e.directClient.scripts.size)
        assertTrue(e.directClient.scripts[0].contains("RecentsActivity"))
        assertTrue(e.vendor.calls.isEmpty())
        assertEquals(0, e.stockStarts)
        e.scheduler.advanceBy(5000)
        assertTrue(e.curtain.isShowing)
        assertTrue(e.curtainView.hiddenReasons.isEmpty())
        e.reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertNull(e.runner.opening.value)
        assertNotNull(e.runner.lastReadyAtMs)
        assertEquals(0, e.selector.state.consecutiveFailures)
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun direct_curtainSurvivesPast5500msUntilOk() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        e.scheduler.advanceBy(11_000)
        assertTrue(e.curtain.isShowing)
        assertTrue(e.curtainView.hiddenReasons.isEmpty())
        e.reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
    }

    @Test fun direct_bootPathAlsoUsesCurtain() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.openForBoot(2)
        assertEquals(1, e.curtainView.shownTargets.size)
        e.reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(HideReason.Ready), e.curtainView.hiddenReasons)
        assertNull(e.runner.opening.value)
    }

    @Test fun direct_notRunTwice_fallsBackToVendorOnce() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        e.reply(DirectSplitOutcome.NotRun)
        assertEquals(2, e.directClient.scripts.size)
        assertTrue(e.vendor.calls.isEmpty())
        e.reply(DirectSplitOutcome.NotRun)
        assertEquals(2, e.directClient.scripts.size)
        assertEquals(1, e.vendor.calls.size)
        assertTrue(e.curtain.isShowing)
    }

    @Test fun direct_fail_opensFullscreenWithoutVendorOrNextMethod() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        e.reply(DirectSplitOutcome.Fail)
        assertEquals(1, e.directClient.scripts.size)
        assertTrue(e.vendor.calls.isEmpty())
        assertEquals(listOf(HideReason.Failed), e.curtainView.hiddenReasons)
        assertEquals(1, e.selector.state.consecutiveFailures)
        assertTrue(e.messenger.notices.any { it is Notice.SplitFailed })
        // 失敗の記録は1回だけ(直接分割の失敗と launch failure が60秒内で重ならない)
        assertEquals(1, e.diagClient.scripts.size)
        assertTrue(e.diagClient.scripts[0].contains("screencap -p"))
        e.scheduler.advanceBy(60_000)
        assertEquals(1, e.directClient.scripts.size)
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun direct_cancelOpening_ignoresLateResult() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        val id = e.directClient.lastId()
        e.runner.cancelOpening()
        // 追加6: 取消後の遅着の結果は cancel guard へ回る(ホームへ戻すだけで、完了扱いや Vendor はしない)
        assertTrue(DirectSplitPending.deliver(id, DirectSplitResult(DirectSplitOutcome.Ok, "x", 960)))
        assertEquals(listOf(HideReason.Cancelled), e.curtainView.hiddenReasons)
        assertTrue(e.vendor.calls.isEmpty())
        assertNull(e.runner.lastReadyAtMs)
    }

    private fun late(e: TestEnv, id: String) =
        DirectSplitPending.deliver(id, DirectSplitResult(DirectSplitOutcome.Ok, "x", 960))

    @Test fun direct_cancelThenLateOk_returnsHomeOnce() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        val id = e.directClient.lastId()
        e.scheduler.advanceBy(1000)
        e.runner.cancelOpening()
        e.scheduler.advanceBy(6000)
        val homes = e.startHomeCount
        assertTrue(late(e, id))
        assertEquals(homes + 1, e.startHomeCount)
        assertFalse(late(e, id))
        assertEquals(homes + 1, e.startHomeCount)
        assertTrue(e.vendor.calls.isEmpty())
    }

    @Test fun direct_cancelThenOpenOther_lateResultDoesNothing() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        val id = e.directClient.lastId()
        e.runner.cancelOpening()
        e.runner.open(3)
        val homes = e.startHomeCount
        late(e, id)
        assertEquals(homes, e.startHomeCount)
        assertNotNull(e.runner.opening.value)
    }

    @Test fun direct_cancelThenNoResult_guardEndsAtDeadline() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(2)
        val id = e.directClient.lastId()
        e.runner.cancelOpening()
        e.scheduler.advanceBy(41_000)
        val homes = e.startHomeCount
        late(e, id)
        assertEquals(homes, e.startHomeCount)
    }

    @Test fun direct_afterTwoGuardReturns_ignoresLateOkAtAndAfterDeadline() {
        for (arrivalMs in listOf(40_000L, 41_000L)) {
            // 保留登録の削除を遅らせ、SetRunner 自身の期限を確かめる。
            val e = TestEnv(directScheduler = FakeScheduler()).apply { directAvailable = true }
            e.runner.open(2)
            val id = e.directClient.lastId()
            e.scheduler.schedule(arrivalMs) { assertTrue(late(e, id)) }
            e.runner.cancelOpening()
            e.events.events.add(ResumeEvent("youtube", 100))
            e.events.events.add(ResumeEvent("applemusic", 300))
            e.scheduler.advanceBy(400)
            assertEquals(3, e.startHomeCount)
            e.scheduler.advanceBy(arrivalMs - 400)
            assertEquals(3, e.startHomeCount)
            assertEquals(0, e.runner.readyCount)
        }
    }

    @Test fun direct_panelSet_usesRecents() {
        val e = TestEnv().apply { directAvailable = true }
        e.runner.open(1)
        assertEquals(1, e.directClient.scripts.size)
        assertTrue(e.directClient.scripts[0].contains("RecentsActivity"))
    }

    @Test
    fun next_showsCurtainAndCallsVendor_withVendorRatio() {
        val env = TestEnv(initialLastSetIndex = 1)
        assertEquals(1, env.runner.currentIndex)

        env.runner.next()

        assertEquals(
            listOf(SplitCall("youtube", "applemusic", SplitRatio.R6_4)),
            env.vendor.calls,
        )
        assertEquals(2, env.lastIndex.lastSetIndex)
        assertEquals(2, env.runner.currentIndex)
        assertTrue(env.curtain.isShowing)
        assertEquals(1, env.curtainView.shownTargets.size)
    }

    @Test
    fun panelSet_passesOwnPkgAsRight() {
        val env = TestEnv()

        env.runner.open(1)

        assertEquals(
            listOf(SplitCall("youtube", "com.gt8d.launcher.panel", SplitRatio.R6_4)),
            env.vendor.calls,
        )
    }

    @Test
    fun rapidSwipes_onlyLastTargetLaunched_noOverlap() {
        val env = TestEnv()

        env.runner.open(1)
        assertEquals(1, env.vendor.calls.size)

        env.runner.next() // -> 2
        env.runner.next() // -> 3
        env.runner.prev() // -> 2

        assertEquals(1, env.vendor.calls.size)
        assertEquals(3, env.curtainView.updatedTargets.size)
        assertEquals(2, env.curtainView.updatedTargets[0].position)
        assertEquals(3, env.curtainView.updatedTargets[1].position)
        assertEquals(2, env.curtainView.updatedTargets[2].position)

        env.events.events.add(ResumeEvent("youtube", 100L))
        env.runner.panelResumedInSplit()
        env.scheduler.advanceBy(200L)

        assertEquals(
            listOf(
                SplitCall("youtube", "com.gt8d.launcher.panel", SplitRatio.R6_4),
                SplitCall("youtube", "applemusic", SplitRatio.R6_4),
            ),
            env.vendor.calls,
        )
    }

    @Test
    fun entryMissing_opensLeftOnlyAndShowsMessage() {
        val env = TestEnv()
        env.vendor.result = LaunchResult.Failed(FailReason.EntryMissing)

        env.runner.open(2)

        assertEquals(listOf(StartAppCall("youtube", false)), env.apps.startAppCalls)
        assertEquals(1, env.messenger.splitUnavailableCount)
        assertEquals(listOf(Notice.SplitFailed("youtube")), env.messenger.notices)
        assertEquals(SplitMode.LeftOnly, env.selector.current())
        assertNull(env.runner.opening.value)
        assertFalse(env.curtain.isShowing)
    }

    @Test
    fun leftUninstalled_opensRightAlone() {
        val env = TestEnv()
        env.installed.remove("youtube")

        env.runner.open(2)

        assertEquals(0, env.vendor.calls.size)
        assertEquals(listOf(StartAppCall("applemusic", false)), env.apps.startAppCalls)
    }

    @Test
    fun rightUninstalled_opensLeftAlone() {
        val env = TestEnv()
        env.installed.remove("applemusic")

        env.runner.open(2)

        assertEquals(0, env.vendor.calls.size)
        assertEquals(listOf(StartAppCall("youtube", false)), env.apps.startAppCalls)
    }

    @Test
    fun unresizeableApp_opensLeftOnly() {
        val env = TestEnv()
        env.apps.unresizeablePkgs.add("applemusic")

        env.runner.open(2)

        assertEquals(0, env.vendor.calls.size)
        assertEquals(listOf(StartAppCall("youtube", false)), env.apps.startAppCalls)
        assertEquals(1, env.messenger.splitUnavailableCount)
        assertEquals(listOf(Notice.SplitUnsupported("applemusic")), env.messenger.notices)
    }

    @Test
    fun bothResumed_hidesCurtain_andRecordsSuccess() {
        val env = TestEnv()
        env.selector.onFailure(FailReason.Timeout, countable = true)
        assertEquals(1, env.selector.state.consecutiveFailures)

        env.runner.open(2)
        env.scheduler.advanceBy(300L)
        assertTrue(env.curtain.isShowing)

        env.events.events.add(ResumeEvent("youtube", 250L))
        env.events.events.add(ResumeEvent("applemusic", 280L))
        env.scheduler.advanceBy(200L)

        assertFalse(env.curtain.isShowing)
        assertEquals(listOf(HideReason.Ready), env.curtainView.hiddenReasons)
        assertNull(env.runner.opening.value)
        assertEquals(0, env.selector.state.consecutiveFailures)
    }

    @Test
    fun notReady_retriesOnceAt3000_noCurtainExtension() {
        val env = TestEnv()

        env.runner.open(2)
        assertEquals(1, env.vendor.calls.size)

        env.scheduler.advanceBy(2999L)
        assertEquals(1, env.vendor.calls.size)
        assertTrue(env.curtain.isShowing)

        env.scheduler.advanceBy(1L) // 3000ms
        assertEquals(2, env.vendor.calls.size)
        assertTrue(env.curtain.isShowing)

        env.scheduler.advanceBy(999L) // 3999ms
        assertTrue(env.curtain.isShowing)

        env.scheduler.advanceBy(1L) // 4000ms
        assertFalse(env.curtain.isShowing)
        assertEquals(listOf(HideReason.Safety), env.curtainView.hiddenReasons)

        env.scheduler.advanceBy(5000L)
        assertEquals(2, env.vendor.calls.size)
    }

    @Test
    fun safety_recordsCountableFailureOnlyWhenWatcherAvailable() {
        val envAvailable = TestEnv(watcherAvailable = true)
        envAvailable.runner.open(2)
        envAvailable.scheduler.advanceBy(4000L)
        assertEquals(listOf(HideReason.Safety), envAvailable.curtainView.hiddenReasons)
        assertEquals(1, envAvailable.selector.state.consecutiveFailures)
        assertEquals(1, envAvailable.messenger.switchFailedCount)
        assertEquals(listOf(Notice.Slow), envAvailable.messenger.notices)

        val envUnavailable = TestEnv(watcherAvailable = false)
        envUnavailable.runner.open(2)
        envUnavailable.scheduler.advanceBy(3500L)
        assertFalse(envUnavailable.curtain.isShowing)
        assertEquals(listOf(HideReason.Timed), envUnavailable.curtainView.hiddenReasons)
        assertEquals(0, envUnavailable.selector.state.consecutiveFailures)
        assertEquals(0, envUnavailable.messenger.switchFailedCount)
    }

    @Test
    fun safety_withOneSideResumed_doesNotCountFailureAndShowsNotice() {
        for (pkg in listOf("youtube", "applemusic")) {
            val env = TestEnv()
            env.selector.onFailure(FailReason.Timeout, countable = true)
            env.runner.open(2)
            env.events.events.add(ResumeEvent(pkg, 250L))
            env.scheduler.advanceBy(4000L)
            assertEquals(listOf(HideReason.Safety), env.curtainView.hiddenReasons)
            assertEquals(1, env.selector.state.consecutiveFailures)
            assertEquals(listOf(Notice.Slow), env.messenger.notices)
        }
    }

    @Test
    fun watcherUnavailable_timedHide_clearsOpening_andRunsPendingTarget() {
        val env = TestEnv(watcherAvailable = false)
        env.warm.markForeground("youtube")
        env.warm.markForeground("applemusic")
        env.warm.markForeground("maps")

        env.runner.open(2)
        assertEquals(1, env.vendor.calls.size)
        assertNotNull(env.runner.opening.value)

        env.runner.next() // -> pending = 3
        assertEquals(1, env.vendor.calls.size)

        env.scheduler.advanceBy(800L)
        assertEquals(
            listOf(
                SplitCall("youtube", "applemusic", SplitRatio.R6_4),
                SplitCall("youtube", "maps", SplitRatio.R5_5),
            ),
            env.vendor.calls,
        )
        assertEquals(0, env.selector.state.consecutiveFailures)

        env.scheduler.advanceBy(800L)
        assertNull(env.runner.opening.value)
        assertEquals(0, env.selector.state.consecutiveFailures)
    }

    @Test
    fun openingFlag_setDuringOpen_clearedAfter() {
        val env = TestEnv()
        assertNull(env.runner.opening.value)

        env.runner.open(2)
        assertEquals(Opening("youtube", "applemusic", 0L), env.runner.opening.value)

        env.events.events.add(ResumeEvent("youtube", 100L))
        env.events.events.add(ResumeEvent("applemusic", 120L))
        env.scheduler.advanceBy(200L)

        assertNull(env.runner.opening.value)
    }

    @Test
    fun home_startsHome_andHidesCurtain() {
        val env = TestEnv(initialLastSetIndex = 2)

        env.runner.home()

        assertEquals(1, env.startHomeCount)
        assertEquals(listOf(HideReason.Ready), env.curtainView.hiddenReasons)
        assertFalse(env.curtain.isShowing)
        assertEquals(0, env.lastIndex.lastSetIndex)
        assertEquals(0, env.runner.currentIndex)
        assertNull(env.runner.lastOpenedPair)
    }

    @Test
    fun openForBoot_doesNotShowCurtain() {
        val env = TestEnv()

        env.runner.openForBoot(2)

        assertEquals(0, env.curtainView.shownTargets.size)
        assertFalse(env.curtain.isShowing)
        assertEquals(
            listOf(SplitCall("youtube", "applemusic", SplitRatio.R6_4)),
            env.vendor.calls,
        )
        assertNotNull(env.runner.opening.value)

        env.scheduler.advanceBy(9999L)
        assertNotNull(env.runner.opening.value)

        env.scheduler.advanceBy(1L) // 10000ms
        assertNull(env.runner.opening.value)
        assertEquals(0, env.selector.state.consecutiveFailures)
    }

    @Test
    fun readyCount_incrementsWhenSplitReady() {
        val env = TestEnv()
        assertEquals(0, env.runner.readyCount)

        env.runner.open(2)
        assertEquals(0, env.runner.readyCount)

        env.events.events.add(ResumeEvent("youtube", 250L))
        env.events.events.add(ResumeEvent("applemusic", 280L))
        env.scheduler.advanceBy(200L)

        assertEquals(0, env.runner.readyCount)
        assertNotNull(env.runner.opening.value)
        env.scheduler.advanceBy(199L)
        assertEquals(0, env.runner.readyCount)
        env.scheduler.advanceBy(1L)
        assertEquals(1, env.runner.readyCount)
        assertNull(env.runner.opening.value)
    }

    @Test
    fun lastReadyAt_setOnReady_clearedOnNextOpen() {
        val env = TestEnv()
        assertNull(env.runner.lastReadyAtMs)
        env.runner.open(2)
        env.events.events.add(ResumeEvent("youtube", 100L))
        env.events.events.add(ResumeEvent("applemusic", 120L))
        env.scheduler.advanceBy(200L)
        assertEquals(200L, env.runner.lastReadyAtMs)

        env.runner.open(1)
        assertNull(env.runner.lastReadyAtMs)
        resumePanelApp(env, "youtube")
        assertEquals(400L, env.runner.lastReadyAtMs)
    }
}
