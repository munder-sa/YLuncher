package com.gt8d.launcher.sets

import com.gt8d.launcher.apps.MapsFreeDrive
import com.gt8d.launcher.apps.OneShotApps
import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.apps.SplitRedirect
import com.gt8d.launcher.apps.SplitRedirects
import com.gt8d.launcher.notice.Notice
import com.gt8d.launcher.pip.PipDetector
import com.gt8d.launcher.ui.home.numberedSetLabel
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.config.ScreenSet
import com.gt8d.launcher.config.Side
import com.gt8d.launcher.config.appPkgAt
import com.gt8d.launcher.config.panelSide
import com.gt8d.launcher.config.slotAt
import com.gt8d.launcher.config.Slot
import com.gt8d.launcher.config.SplitRatio
import com.gt8d.launcher.curtain.CurtainController
import com.gt8d.launcher.curtain.CurtainTarget
import com.gt8d.launcher.curtain.HideReason
import com.gt8d.launcher.curtain.SlotPreview
import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.foreground.ForegroundWatcher
import com.gt8d.launcher.foreground.ForegroundPoll
import com.gt8d.launcher.foreground.WarmTracker
import com.gt8d.launcher.split.ActivityLauncher
import com.gt8d.launcher.selfcare.DiagCapture
import com.gt8d.launcher.split.DirectOutcome
import com.gt8d.launcher.split.DirectSplitResult
import com.gt8d.launcher.split.DirectSplitRunner
import com.gt8d.launcher.split.DirectSplitScript
import com.gt8d.launcher.split.FailReason
import com.gt8d.launcher.split.LaunchResult
import com.gt8d.launcher.split.SplitLauncher
import com.gt8d.launcher.split.SplitMode
import com.gt8d.launcher.split.SplitModeSelector
import com.gt8d.launcher.split.VendorBridge
import com.gt8d.launcher.split.StockLauncherWarmup
import com.gt8d.launcher.time.Cancellable
import com.gt8d.launcher.time.Clock
import com.gt8d.launcher.time.Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CoroutineScope
import com.gt8d.launcher.split.PanelPlacement
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Opening(val left: String, val right: String, val startedAtMs: Long)

interface LastIndexStore {
    var lastSetIndex: Int
}

interface Messenger {
    fun show(notice: Notice)
}

data class SetRunnerDeps(
    val config: () -> LauncherConfig?,
    val installed: () -> Set<String>,
    val lastIndex: LastIndexStore,
    val selector: SplitModeSelector,
    val vendor: SplitLauncher,
    val appPair: SplitLauncher?,
    val apps: ActivityLauncher,
    val watcher: ForegroundWatcher,
    val warm: WarmTracker,
    val stockLauncherWarmup: StockLauncherWarmup,
    val curtain: CurtainController,
    val scheduler: Scheduler,
    val clock: Clock,
    val ownPkg: String,
    val labelFor: (String) -> String,
    val startHome: () -> Unit,
    val messenger: Messenger,
    val panelHostPkg: String = OwnPackages.PANEL_HOST,
    val updateConfig: suspend ((LauncherConfig) -> LauncherConfig) -> Unit = {},
    val scope: CoroutineScope? = null,
    val homeVisible: () -> Boolean = { false },
    val redirects: SplitRedirects = SplitRedirects { null },
    // A supplied executor controls delayed tests; otherwise use the executor
    // bound to the watcher, including when dependencies replace that watcher.
    val foregroundPoll: ForegroundPoll? = null,
    val pip: PipDetector = PipDetector { false },
    val direct: DirectSplitRunner? = null,
    val diag: DiagCapture? = null,
    val pauseIfPlaying: (String) -> Boolean = { false },
    val playPackage: (String) -> Unit = {},
)

class SetRunner(private val d: SetRunnerDeps) {
    private val saver = d.scope?.let { scope ->
        PanelSwapSaver(scope, d.config, d.updateConfig, {
            lastOpenedPair = lastOpenedPair?.let { it.second to it.first }
        })
    }

    fun onPanelPlacementChanged(p: PanelPlacement?) { saver?.placementChanged(p) }
    private enum class WaitKind {
        None,
        Single,
        Direct,
        Both,
        LateRedirect,
        MapsRedirectDelay,
    }

    private val _opening = MutableStateFlow<Opening?>(null)
    val opening: StateFlow<Opening?> = _opening.asStateFlow()

    var currentIndex: Int = d.config()?.let {
        SetNavigator.clamp(d.lastIndex.lastSetIndex, it.screenSets.size)
    } ?: d.lastIndex.lastSetIndex
        private set(value) {
            field = value
            _currentIndex.value = value
            try {
                d.lastIndex.lastSetIndex = value
            } catch (e: Exception) {
                DiagLog.d("SetRunner", "last index save failed: ${e.javaClass.simpleName}")
            }
        }

    private val _currentIndex = MutableStateFlow(currentIndex)
    val currentIndexFlow: StateFlow<Int> = _currentIndex.asStateFlow()

    // lastOpenedPair には起動要求も入るため、パネルの分割成功後だけ相手を公開する。
    private val _panelPartner = MutableStateFlow<String?>(null)
    val panelPartner: StateFlow<String?> = _panelPartner.asStateFlow()

    var lastOpenedPair: Pair<String, String>? = null
        private set

    var lastOpenedAtMs: Long? = null
        private set

    var lastReadyAtMs: Long? = null
        private set

    private var linkFallback: (() -> Unit)? = null
    private var linkReady: (() -> Unit)? = null
    private var linkWaitBoth = false

    private fun cancelLinkCallbacks() {
        linkFallback = null
        linkReady = null
        linkWaitBoth = false
    }

    var readyCount: Int = 0
        private set

    private data class PendingOpen(val index: Int, val forBoot: Boolean)
    private var pending: PendingOpen? = null
    private var waitKind: WaitKind = WaitKind.None
    private var panelResumed: Boolean = false
    private var panelPlacement: PanelPlacement? = null
    private var panelSessionReady = false
    private var ownScreenSeen: Boolean = false
    private var bothSinceMs = 0L
    private var hasProgress: ((Set<String>) -> Boolean)? = null
    private var startLateRedirect: ((Long) -> Unit)? = null
    private var openingForBoot = false // 完了直後にも起動の期限が来るので、次の操作か取消まで起動元を保つ
    private var bootSwapUncertain = false
    private var monitoringAvailable: Boolean = true
    private var expectedDelayMs: Long = WarmTracker.COLD_MS
    private val activeTimers = mutableListOf<Cancellable>()
    private var cancelGuard: Cancellable? = null
    private var guardExpiryTimer: Cancellable? = null
    private var guardDeadlineMs: Long? = null
    private var guardReturns = 0
    private var guardSince = 0L
    private var guardWatchesPanel = false
    private var guardLastPanelHomeMs: Long? = null
    private var directOpId: Long? = null      // Direct の依頼中の操作 id(結果が届くまで)
    private var guardDirectId: Long? = null   // 取消した Direct の依頼。結果が届くか期限まで guard を続ける
    private var warmupTimer: Cancellable? = null
    private var preparing = false
    private var waitingBeforeLaunch: ScreenSet? = null
    private var vendorWaiting = false
    private var operationGeneration = 0L
    private var pollGeneration = 0L
    private var initialPending = false
    private var checkingRetry = false
    // Keep the slot occupied until the actual worker completion, even when the
    // opening is cancelled. Binder cancellation cannot release this slot safely.
    private var pollInFlight = false
    private var pollWhenIdle: (() -> Unit)? = null
    private var guardGeneration = 0L

    private fun stopCancelGuard() {
        guardGeneration++
        cancelGuard?.cancel()
        cancelGuard = null
        guardExpiryTimer?.cancel()
        guardExpiryTimer = null
        guardDeadlineMs = null
        guardReturns = 0
        guardSince = 0L
        guardWatchesPanel = false
        guardLastPanelHomeMs = null
        guardDirectId = null
    }

    private fun startCancelGuard(opening: Opening?, cancelledAtMs: Long, directId: Long?, direct: Boolean) {
        stopCancelGuard()
        if (opening == null || !d.watcher.permitted() || (!direct && !d.watcher.available())) return
        val generation = guardGeneration
        val packages = setOf(opening.left, opening.right, VendorBridge.VENDOR_PKG, STOCK_LAUNCHER_PKG)
        guardDirectId = directId
        val deadline = cancelledAtMs + if (directId != null) DirectSplitRunner.LATE_RESULT_WINDOW_MS else CANCEL_GUARD_MS
        guardDeadlineMs = deadline
        guardExpiryTimer = d.scheduler.schedule((deadline - d.clock.nowMs()).coerceAtLeast(0L)) {
            if (generation == guardGeneration) stopCancelGuard()
        }
        guardSince = cancelledAtMs
        guardWatchesPanel = opening.left == d.panelHostPkg || opening.right == d.panelHostPkg
        fun current() = generation == guardGeneration && guardReturns < 2 && d.clock.nowMs() < deadline
        fun watch() {
            if (!current()) return
            pollHistory({ guardSince }, ::current, canPoll = {
                if (!d.watcher.available()) stopCancelGuard()
                current()
            }, guard = true) { result ->
                if (result.latest in packages) {
                    DiagLog.d("SetRunner", "cancel guard home pkg=${result.latest}")
                    guardSince = d.clock.nowMs() + 1L
                    guardReturns++
                    startHomeSelf()
                }
            }
        }
        // Install the late Direct callback before probing, even after a previous failure.
        if (direct) d.watcher.readAsync(opening.startedAtMs, valid = ::current) { watch() }
        else watch()
    }

    private fun onDirectLateResult(id: Long, r: DirectSplitResult) {
        if (guardDirectId != id) return
        val deadline = guardDeadlineMs ?: return
        if (d.clock.nowMs() >= deadline) return
        val homeVisible = d.homeVisible()
        DiagLog.d("SetRunner", "cancel guard direct result=${r.outcome.wire} home=$homeVisible")
        if (!homeVisible) startHomeSelf()
        stopCancelGuard()
    }

    private var lastSelfHomeMs: Long? = null

    private fun startHomeSelf() {
        lastSelfHomeMs = d.clock.nowMs()
        d.startHome()
    }

    private var homeNoted = false   // 開いている途中に(自前以外の)HOME が来た。新しいセットを開くたびに消す

    /** 分割できなかった道(全画面の開き直し・通知・失敗の数え)の入口で1か所だけ判定する。真なら取消と同じ扱いにして呼び出し側は何もしない。 */
    private fun failureAfterHomeStaysHome(): Boolean {
        if (!homeNoted || !d.homeVisible()) return false
        DiagLog.d("SetRunner", "failure after home -> stay home")
        cancelOpening()
        return true
    }

    /** HOME intent reached HomeActivity: 純正ランチャー自身も HOME を送るため取消にはせず、開いている途中なら印だけ付ける。 */
    fun onHomeIntent() {
        if (!d.curtain.isShowing && _opening.value == null) return
        val self = lastSelfHomeMs
        if (self != null && d.clock.nowMs() - self <= SELF_HOME_IGNORE_MS) {
            DiagLog.d("SetRunner", "home intent ignored self")
            return
        }
        DiagLog.d("SetRunner", "home intent noted")
        homeNoted = true
    }

    fun cancelOpening() {
        stopRedirectWait("cancel")
        if (d.curtain.isShowing) {
            d.curtain.cancel()
        } else if (_opening.value != null) {
            onCurtainHidden(HideReason.Cancelled)
        }
    }

    init {
        d.curtain.onHidden = ::onCurtainHidden
    }

    private fun configForOperation(): LauncherConfig? = d.config()

    fun next() {
        stopCancelGuard()
        val cfg = configForOperation() ?: return
        val base = pending?.index ?: currentIndex
        val setCount = cfg.screenSets.size
        val target = SetNavigator.next(base, setCount)
        DiagLog.d("SetRunner", "next base=$base -> $target")
        open(target, cfg)
    }

    // 設定でセットの並びが変わったとき、番号だけを付け替える(画面は切り替えない)。
    fun followIndex(index: Int) { currentIndex = index }

    fun prev() {
        stopCancelGuard()
        val cfg = configForOperation() ?: return
        val base = pending?.index ?: currentIndex
        val setCount = cfg.screenSets.size
        val target = SetNavigator.prev(base, setCount)
        DiagLog.d("SetRunner", "prev base=$base -> $target")
        open(target, cfg)
    }

    fun home() {
        open(SetNavigator.HOME)
    }

    private fun home(cfg: LauncherConfig, useCurtain: Boolean) {
        panelSessionReady = false
        onSetEnded(if (useCurtain) "home" else "boot home")
        openingForBoot = false
        currentIndex = SetNavigator.HOME
        lastOpenedPair = null
        lastOpenedAtMs = null
        lastReadyAtMs = null
        if (useCurtain) {
            d.curtain.show(targetFor(SetNavigator.HOME, cfg), WarmTracker.WARM_MS, d.watcher.available())
        } else {
            _opening.value = null
        }
        startHomeSelf()
        if (useCurtain) d.curtain.ready()
    }

    fun open(index: Int) {
        stopCancelGuard()
        val cfg = configForOperation() ?: return
        open(index, cfg)
    }

    private fun open(index: Int, cfg: LauncherConfig, useCurtain: Boolean = true) {
        cancelLinkCallbacks()
        DiagLog.d("SetRunner", when {
            index == SetNavigator.HOME && useCurtain -> "home"
            useCurtain -> "open index=$index"
            else -> "openForBoot index=$index"
        })
        val waitingSet = waitingBeforeLaunch
        if (waitingSet != null) {
            if (index == currentIndex && waitingSet === cfg.screenSets.getOrNull(index - 1) &&
                openingForBoot == !useCurtain) return
            cancelTimers()
        } else if (_opening.value != null) {
            pollGeneration++
            pending = PendingOpen(index, !useCurtain)
            if (useCurtain) d.curtain.update(targetFor(index, cfg))
            DiagLog.d("SetRunner", "open deferred pending=$index")
            return
        }
        openInternal(index, cfg, useCurtain)
    }

    fun openForBoot(index: Int) {
        stopCancelGuard()
        val cfg = configForOperation() ?: return
        open(index, cfg, useCurtain = false)
    }

    fun abortBootToHome(timedOut: Boolean = false) {
        if (operationGeneration != 0L && !openingForBoot) return
        if (timedOut && (directOpId == operationGeneration || bootSwapUncertain)) return
        if (timedOut) requestRewarmOnTimeout()
        if (_opening.value != null && d.curtain.isShowing) {
            cancelOpening()
            return
        }
        panelSessionReady = false
        onSetEnded("abort boot")
        cancelTimers()
        pending = null
        cancelLinkCallbacks()
        waitKind = WaitKind.None
        panelResumed = false
        openingForBoot = false
        currentIndex = SetNavigator.HOME
        lastOpenedPair = null
        lastOpenedAtMs = null
        lastReadyAtMs = null
        _opening.value = null
        startHomeSelf()
    }

    fun ownScreenResumed() {
        if (_opening.value != null && !preparing) ownScreenSeen = true
    }

    fun panelResumedInSplit() {
        DiagLog.d("SetRunner", "panelResumedInSplit")
        if (!preparing) panelResumed = true
        cancelGuardPanelSignal()
    }

    fun panelPlacementChanged(p: PanelPlacement?) {
        panelPlacement = p
        if (p == PanelPlacement.Left || p == PanelPlacement.Right) cancelGuardPanelSignal()
    }

    private fun cancelGuardPanelSignal() {
        val deadline = guardDeadlineMs ?: return
        val now = d.clock.nowMs()
        if (now >= deadline || guardReturns >= 2 || !guardWatchesPanel) return
        val lastHome = guardLastPanelHomeMs
        if (lastHome != null && now - lastHome < CANCEL_GUARD_PANEL_DEBOUNCE_MS) return
        DiagLog.d("SetRunner", "cancel guard home panel")
        startHomeSelf()
        guardReturns++
        guardSince = now + 1L
        guardLastPanelHomeMs = now
        if (guardReturns >= 2) {
            cancelGuard?.cancel()
            cancelGuard = null
        }
    }

    fun panelLaunched(pkg: String) {
        if (OneShotApps.contains(pkg)) {
            DiagLog.d("SetRunner", "panelLaunched skipped oneShot pkg=$pkg")
            return
        }
        if (!panelSessionReady) return
        val pair = lastOpenedPair ?: return
        lastOpenedPair = when (d.panelHostPkg) {
            pair.first -> pair.first to pkg
            pair.second -> pkg to pair.second
            else -> return
        }
        DiagLog.d("SetRunner", "panelLaunched pkg=$pkg pair=$lastOpenedPair")
        saver?.partnerChanged(pkg)
        _panelPartner.value = validPanelPartner(pkg)
    }

    private fun validPanelPartner(pkg: String): String? = pkg.takeUnless {
        it.isBlank() || it == d.ownPkg || it == d.panelHostPkg || OneShotApps.contains(it)
    }

    private fun onSetReady(set: ScreenSet, partner: String) {
        val side = set.panelSide
        if (side != null) {
            saver?.begin(set, partner)
            _panelPartner.value = validPanelPartner(partner)
        }
        DiagLog.d("SetRunner", "session ready id=${set.id}")
    }

    private fun onSetEnded(reason: String) {
        _panelPartner.value = null
        stopRedirectWait(reason)
        saver?.end(reason)
        DiagLog.d("SetRunner", "session ended reason=$reason")
    }

    fun openForLink(left: String, right: String, onReady: () -> Unit, onNotSplit: () -> Unit): Boolean {
        stopCancelGuard()
        cancelLinkCallbacks()
        val cfg = configForOperation() ?: return false
        if (_opening.value != null) return false
        linkFallback = onNotSplit
        linkReady = onReady
        openSet(
            ScreenSet("link", Slot.App(left), Slot.App(right), SplitRatio.R5_5),
            CurtainTarget(
                setName = "リンクを開く",
                left = SlotPreview.App(left, d.labelFor(left)),
                right = SlotPreview.App(right, d.labelFor(right)),
                ratio = SplitRatio.R5_5,
                position = currentIndex,
                count = cfg.screenSets.size + 1,
            ),
            useCurtain = true,
        )
        return true
    }

    fun reopenWithApp(pkg: String, panelSide: Side): Boolean {
        stopCancelGuard()
        cancelLinkCallbacks()
        val cfg = configForOperation() ?: return false
        if (_opening.value != null) return false
        val current = cfg.screenSets.getOrNull(currentIndex - 1)
        val ratio = current?.takeIf { it.panelSide == panelSide }?.ratio
            ?: if (panelSide == Side.Right) SplitRatio.R6_4 else SplitRatio.R4_6
        val left = if (panelSide == Side.Left) Slot.Panel else Slot.App(pkg)
        val right = if (panelSide == Side.Right) Slot.Panel else Slot.App(pkg)
        val appPreview = SlotPreview.App(pkg, d.labelFor(pkg))
        DiagLog.d("SetRunner", "reopenWithApp pkg=$pkg panelSide=$panelSide ratio=$ratio")
        openSet(
            ScreenSet("pip", left, right, ratio),
            CurtainTarget(
                setName = "PiP から戻す",
                left = if (panelSide == Side.Left) SlotPreview.Panel else appPreview,
                right = if (panelSide == Side.Right) SlotPreview.Panel else appPreview,
                ratio = ratio,
                position = currentIndex,
                count = cfg.screenSets.size + 1,
            ),
            useCurtain = true,
        )
        return true
    }

    private fun notifyLinkNotSplit() {
        val fallback = linkFallback
        cancelLinkCallbacks()
        fallback?.invoke()
    }

    private fun openInternal(index: Int, cfg: LauncherConfig, useCurtain: Boolean) {
        linkFallback = null
        val set = cfg.screenSets.getOrNull(index - 1)
        if (set == null) {
            home(cfg, useCurtain)
            return
        }

        currentIndex = index

        openSet(set, targetFor(index, cfg), useCurtain, registeredSet = true)
    }

    private fun pausePip(pkg: String): Boolean = try {
        d.pauseIfPlaying(pkg)
    } catch (e: Exception) {
        DiagLog.d("SetRunner", "pip pause failed pkg=$pkg error=${e.javaClass.simpleName}")
        false
    }

    private fun openSet(set: ScreenSet, target: CurtainTarget, useCurtain: Boolean, registeredSet: Boolean = false) {
        homeNoted = false
        bootSwapUncertain = false
        panelSessionReady = false
        onSetEnded("open ${set.id}")
        val forLink = linkFallback != null
        val leftApp = set.appPkgAt(Side.Left)
        val rightApp = set.appPkgAt(Side.Right)
        val originalLeft = leftApp ?: d.panelHostPkg
        val originalRight = rightApp ?: d.panelHostPkg
        var leftRedirect = if (forLink) null else leftApp?.let(d.redirects::forPackage)
        var rightRedirect = if (forLink) null else rightApp?.let(d.redirects::forPackage)
        if ((leftRedirect?.targetPkg ?: originalLeft) == (rightRedirect?.targetPkg ?: originalRight)) {
            leftRedirect = null
            rightRedirect = null
        }
        val coldMapsRedirect = listOfNotNull(leftRedirect, rightRedirect).firstOrNull {
            it.component == null && it.uri != null && MapsFreeDrive.isMaps(it.targetPkg) && !d.warm.isWarm(it.targetPkg)
        }
        val pinned = listOfNotNull(leftApp, leftRedirect?.targetPkg, rightApp, rightRedirect?.targetPkg)
            .distinct().filter(d.pip::isInPip)
        fun launch(pausedPip: List<String> = emptyList()) {
            waitingBeforeLaunch = null
            launchSet(set, target, useCurtain || (d.direct != null && d.selector.directUsable()),
                forBoot = !useCurtain, forLink, leftRedirect, rightRedirect, coldMapsRedirect, pausedPip)
        }
        if (pinned.isEmpty()) {
            launch()
            return
        }

        val id = ++operationGeneration
        directOpId = null
        val startedAt = d.clock.nowMs()
        waitingBeforeLaunch = set
        openingForBoot = !useCurtain
        _opening.value = Opening(
            leftRedirect?.targetPkg ?: originalLeft, rightRedirect?.targetPkg ?: originalRight, startedAt,
        )
        val pausedPip = mutableListOf<String>()
        for (pkg in pinned) {
            if (id != operationGeneration) return
            val paused = registeredSet && pausePip(pkg)
            if (id != operationGeneration) return
            if (paused) pausedPip.add(pkg)
            val sent = d.pip.expand(pkg)
            val playback = if (registeredSet) " paused=$paused" else ""
            DiagLog.d("SetRunner", "pip expand pkg=$pkg sent=$sent$playback")
        }
        fun poll() {
            if (id != operationGeneration) return
            val remaining = (startedAt + PIP_TIMEOUT_MS - d.clock.nowMs()).coerceAtLeast(0L)
            activeTimers.add(d.scheduler.schedule(minOf(PIP_POLL_MS, remaining)) {
                if (id != operationGeneration) return@schedule
                val stillPinned = pinned.filter(d.pip::isInPip)
                val waited = d.clock.nowMs() - startedAt
                if (stillPinned.isNotEmpty() && waited < PIP_TIMEOUT_MS) {
                    poll()
                    return@schedule
                }
                for (pkg in stillPinned) {
                    DiagLog.d("SetRunner", "pip still pinned pkg=$pkg waited=$waited")
                }
                if (id == operationGeneration) launch(pausedPip)
            })
        }
        poll()
    }

    private fun launchSet(
        set: ScreenSet, target: CurtainTarget, useCurtain: Boolean, forBoot: Boolean, forLink: Boolean,
        leftRedirect: SplitRedirect?, rightRedirect: SplitRedirect?, coldMapsRedirect: SplitRedirect?,
        pausedPip: List<String>,
    ) {
        val panelSide = set.panelSide
        val originalLeft = set.appPkgAt(Side.Left) ?: d.panelHostPkg
        val originalRight = set.appPkgAt(Side.Right) ?: d.panelHostPkg
        val left = leftRedirect?.targetPkg ?: originalLeft
        val right = rightRedirect?.targetPkg ?: originalRight
        val appPkg = if (panelSide == Side.Left) originalRight else originalLeft
        val waitPkg = if (panelSide == Side.Left) right else left
        val redirects = listOfNotNull(leftRedirect, rightRedirect)

        val startMs = d.clock.nowMs()
        monitoringAvailable = false
        expectedDelayMs = d.warm.expectedDelayMs(left, right)
        panelResumed = false
        ownScreenSeen = false
        openingForBoot = forBoot
        _opening.value = Opening(left, right, startMs)
        lastOpenedPair = left to right
        lastOpenedAtMs = startMs
        lastReadyAtMs = null

        operationGeneration++
        vendorWaiting = false
        fun prepareMonitoring() {
            // Launch and arm the original deadlines without waiting for IO. The
            // first read can repair a previous failure before regular polling.
            val id = operationGeneration
            val generation = pollGeneration
            monitoringAvailable = d.watcher.permitted()
            if (!monitoringAvailable) return
            initialPending = true
            fun current() = id == operationGeneration && _opening.value != null && initialPending
            d.watcher.readAsync(startMs, valid = { current() && generation == pollGeneration }) {
                if (!current()) return@readAsync
                initialPending = false
                if (waitKind == WaitKind.Single || (vendorWaiting && !preparing) ||
                    (waitKind == WaitKind.Both && !preparing)) {
                    stopMonitoringIfUnavailable(if (vendorWaiting) bothSinceMs else startMs, useCurtain)
                } else {
                    monitoringAvailable = d.watcher.available()
                }
            }
        }
        fun beginMonitoredLaunch() {
            prepareMonitoring()
            if (useCurtain) d.curtain.show(target, expectedDelayMs, monitoringAvailable)
        }

        val installedPkgs = d.installed()
        if (panelSide == Side.Left) {
            if (appPkg !in installedPkgs) {
                beginMonitoredLaunch()
                d.messenger.show(Notice.AppMissing(appLabel(appPkg)))
                DiagLog.d("SetRunner", "right uninstalled: $appPkg")
                fallbackHome(startMs, useCurtain)
                return
            }
            if (d.panelHostPkg !in installedPkgs) {
                beginMonitoredLaunch()
                d.messenger.show(Notice.AppMissing("YLuncher パネル"))
                DiagLog.d("SetRunner", "panel host missing")
                d.warm.recordAppLaunch(appPkg, d.apps.startApp(appPkg, false))
                waitSingle(waitPkg, startMs, useCurtain)
                return
            }
        }
        if (originalLeft !in installedPkgs) {
            beginMonitoredLaunch()
            d.messenger.show(Notice.AppMissing(appLabel(originalLeft)))
            DiagLog.d("SetRunner", "left uninstalled: $originalLeft")
            if (panelSide == null && (forLink || originalRight in installedPkgs)) {
                d.warm.recordAppLaunch(originalRight, d.apps.startApp(originalRight, false))
                waitSingle(right, startMs, useCurtain)
            } else {
                fallbackHome(startMs, useCurtain)
            }
            notifyLinkNotSplit()
            return
        }

        if (!forLink && originalRight !in installedPkgs) {
            beginMonitoredLaunch()
            d.messenger.show(Notice.AppMissing(if (panelSide == Side.Right) "YLuncher パネル" else appLabel(originalRight)))
            DiagLog.d("SetRunner", if (panelSide != null) "panel host missing" else "right uninstalled: $originalRight")
            d.warm.recordAppLaunch(originalLeft, d.apps.startApp(originalLeft, false))
            waitSingle(left, startMs, useCurtain)
            notifyLinkNotSplit()
            return
        }

        val leftResizeable = panelSide == Side.Left || d.apps.isResizeable(left)
        val rightResizeable = panelSide == Side.Right || d.apps.isResizeable(right)
        if (!leftResizeable || !rightResizeable) {
            beginMonitoredLaunch()
            DiagLog.d("SetRunner", "unresizeable left=$leftResizeable right=$rightResizeable")
            fullscreen(appPkg, waitPkg, Notice.SplitUnsupported(appLabel(if (!leftResizeable) originalLeft else originalRight)), startMs, useCurtain)
            notifyLinkNotSplit()
            return
        }

        val mode = d.selector.current()
        val direct = d.direct?.takeIf { d.selector.directUsable() }
        val launcher: SplitLauncher? = if (direct != null) d.vendor else when (mode) {
            SplitMode.Vendor -> d.vendor
            SplitMode.AppPair -> d.appPair
            SplitMode.LeftOnly -> null
        }

        if (launcher == null) {
            beginMonitoredLaunch()
            DiagLog.d("SetRunner", "leftOnly mode=$mode")
            fullscreen(appPkg, waitPkg, Notice.SplitFailed(appLabel(appPkg)), startMs, useCurtain)
            notifyLinkNotSplit()
            return
        }

        if (direct != null || mode == SplitMode.Vendor) {
            val id = operationGeneration
            fun requestSplit() {
                if (id != operationGeneration || _opening.value == null) return
                val wasPreparing = preparing
                preparing = false
                monitoringAvailable = if (initialPending) d.watcher.permitted() else d.watcher.available()
                val splitStartMs = d.clock.nowMs()
                ownScreenSeen = false
                panelResumed = false
                hasProgress = null
                vendorWaiting = true
                if (useCurtain) {
                    if (wasPreparing) d.curtain.beginWaiting(expectedDelayMs, monitoringAvailable)
                    else d.curtain.show(target, expectedDelayMs, monitoringAvailable)
                }
                if (id != operationGeneration || _opening.value == null) return
                waitBoth(left, right, panelSide, set, set.ratio, launcher, splitStartMs,
                    useCurtain, appPkg, redirects, coldMapsRedirect, pausedPip, vendor = true,
                    initialRequest = { launcher.open(left, right, set.ratio) })
            }
            fun startVendor() {
                waitKind = WaitKind.None
                prepareMonitoring()
                if (d.stockLauncherWarmup.needsWarmup()) {
                    preparing = true
                    if (useCurtain) d.curtain.showPreparing(target)
                    if (id != operationGeneration || _opening.value == null) return
                    warmupTimer = if (useCurtain) {
                        d.stockLauncherWarmup.start(coverDelayMs = 200L, onFinished = ::requestSplit)
                    } else {
                        d.stockLauncherWarmup.start(
                            coverDelayMs = 0L,
                            settleMs = StockLauncherWarmup.BOOT_SETTLE_MS,
                            limitMs = StockLauncherWarmup.BOOT_LIMIT_MS,
                            onFinished = ::requestSplit,
                        )
                    }
                } else {
                    requestSplit()
                }
            }
            if (direct != null) {
                // 結果(ok)が届くまで幕を外さない。幕の安全タイマー(4 秒)を避けるため準備中の幕にする。暖機はしない。
                waitKind = WaitKind.Direct
                preparing = true
                d.curtain.showPreparing(target, DirectSplitScript.DIRECT_CURTAIN_SAFETY_MS)
                if (id != operationGeneration || _opening.value == null) return
                waitBoth(left, right, panelSide, set, set.ratio, launcher, d.clock.nowMs(),
                    useCurtain, appPkg, redirects, coldMapsRedirect, pausedPip,
                    directStart = { onOk, onFail ->
                        directOpId = id
                        val handle = direct.run(left, right, set.ratio, onLate = { onDirectLateResult(id, it) }) { outcome ->
                            directOpId = null
                            if (id != operationGeneration || _opening.value == null) return@run
                            DiagLog.d("SetRunner", "direct outcome=$outcome")
                            when (outcome) {
                                DirectOutcome.Ok -> onOk()
                                DirectOutcome.Fail -> onFail()
                                DirectOutcome.NotRun -> startVendor()
                                DirectOutcome.Uncertain -> {
                                    if (failureAfterHomeStaysHome()) return@run
                                    // 自動オープンの期限が後から来ても、明示取消以外でホームへ戻さない。
                                    bootSwapUncertain = forBoot
                                    d.messenger.show(Notice.SplitUncertain)
                                    // Direct は起動時も幕あり。待機解除・リンク・次の要求は onCurtainHidden に任せる。
                                    d.curtain.fail()
                                }
                            }
                        }
                        activeTimers.add(handle)
                    })
            } else {
                startVendor()
            }
            return
        }

        beginMonitoredLaunch()
        val result = launcher.open(left, right, set.ratio)
        DiagLog.d("SetRunner", "open result=$result mode=$mode")

        when (result) {
            is LaunchResult.Failed -> {
                handleLaunchFailure(result.reason, appPkg, waitPkg, useCurtain)
            }
            is LaunchResult.Started -> {
                waitBoth(
                    left = left,
                    right = right,
                    panelSide = panelSide,
                    set = set,
                    ratio = set.ratio,
                    launcher = launcher,
                    startMs = startMs,
                    useCurtain = useCurtain,
                    originalAppPkg = appPkg,
                    redirects = redirects,
                    coldMapsRedirect = coldMapsRedirect,
                    pausedPip = pausedPip,
                )
            }
        }
    }

    private fun fallbackHome(startMs: Long, useCurtain: Boolean) {
        val homeVisible = d.homeVisible()
        startHomeSelf()
        if (homeVisible) {
            if (useCurtain) d.curtain.ready() else finishWithoutCurtain()
        } else {
            waitSingle(d.ownPkg, startMs, useCurtain)
        }
    }

    private fun handleLaunchFailure(reason: FailReason, original: String, waitPkg: String, useCurtain: Boolean) {
        if (failureAfterHomeStaysHome()) return
        panelSessionReady = false
        onSetEnded("launch failure")
        waitKind = WaitKind.None
        cancelTimers()
        d.selector.onFailure(reason, countable = true)
        d.diag?.capture("launch_failure")
        DiagLog.d("SetRunner", "launch failure original=$original wait=$waitPkg")
        fullscreen(original, waitPkg, Notice.SplitFailed(appLabel(original)), null, useCurtain)
        notifyLinkNotSplit()
        if (useCurtain) {
            d.curtain.fail()
        } else {
            finishWithoutCurtain()
        }
    }

    private fun appLabel(pkg: String): String = d.labelFor(pkg).ifBlank { pkg }

    private fun fullscreen(pkg: String, waitPkg: String, success: Notice, startMs: Long?, useCurtain: Boolean) {
        val started = d.apps.startApp(pkg, false)
        d.warm.recordAppLaunch(pkg, started)
        d.messenger.show(if (started) success else Notice.OpenFailed(appLabel(pkg)))
        // E の失敗は従来どおり即座に終了し、それ以外の退避では前面化を待つ。
        if (startMs != null) waitSingle(waitPkg, startMs, useCurtain)
    }

    private fun waitBoth(
        left: String,
        right: String,
        panelSide: Side?,
        set: ScreenSet,
        ratio: SplitRatio,
        launcher: SplitLauncher,
        startMs: Long,
        useCurtain: Boolean,
        originalAppPkg: String,
        redirects: List<SplitRedirect>,
        coldMapsRedirect: SplitRedirect?,
        pausedPip: List<String>,
        vendor: Boolean = false,
        initialRequest: (() -> LaunchResult)? = null,
        directStart: ((onOk: () -> Unit, onFail: () -> Unit) -> Unit)? = null,
    ) {
        val id = operationGeneration
        val sinceMs = startMs
        if (directStart == null) waitKind = WaitKind.Both
        linkWaitBoth = linkReady != null
        val appPkg = if (panelSide == Side.Left) right else left

        bothSinceMs = sinceMs
        fun progressed(seen: Set<String>): Boolean =
            appPkg in seen || (panelSide == null && right in seen) || STOCK_LAUNCHER_PKG in seen
        hasProgress = ::progressed

        val sendable = redirects.filter { it.component != null || it.uri != null }
        val immediate = sendable.filterNot { it == coldMapsRedirect }
        var mapsToDelay = coldMapsRedirect
        fun redirectWhenReady(readyAtMs: Long, logLabel: String) {
            mapsToDelay?.let { redirect ->
                mapsToDelay = null
                delayMapsRedirect(redirect, readyAtMs, sinceMs, panelSide != null)
            }
            sendRedirects(immediate, logLabel)
        }
        if (useCurtain && sendable.isNotEmpty()) {
            startLateRedirect = { deadline ->
                waitKind = WaitKind.LateRedirect
                val lateGeneration = operationGeneration
                fun expire() {
                    DiagLog.d("SetRunner", "late redirect expired left=$left right=$right")
                    stopRedirectWait("expired")
                }
                activeTimers.add(d.scheduler.schedule((deadline - d.clock.nowMs()).coerceAtLeast(0L)) {
                    if (lateGeneration == operationGeneration) expire()
                })
                pollUntilBothReady(left, right, panelSide, sinceMs, canPoll = {
                    when {
                        d.clock.nowMs() >= deadline -> { expire(); false }
                        !d.watcher.available() -> { stopRedirectWait("monitoring unavailable"); false }
                        else -> true
                    }
                }) {
                    val readyAtMs = d.clock.nowMs()
                    stopRedirectWait("late ready")
                    redirectWhenReady(readyAtMs, "late redirect")
                }
            }
        }

        if (initialRequest != null) {
            val result = initialRequest()
            DiagLog.d("SetRunner", "open result=$result mode=Vendor")
            if (id != operationGeneration || _opening.value == null) return
            if (result is LaunchResult.Failed) {
                handleLaunchFailure(result.reason, originalAppPkg, appPkg, useCurtain)
                return
            }
        }

        val onBothReady = {
            DiagLog.d("SetRunner", "waitBoth ready left=$left right=$right")
            val readyAtMs = d.clock.nowMs()
            lastReadyAtMs = readyAtMs
            waitKind = WaitKind.None
            cancelTimers()
            readyCount++
            d.selector.onSuccess()
            d.warm.markForeground(left)
            d.warm.markForeground(right)
            if (panelSide != null) {
                panelSessionReady = true
                onSetReady(set, appPkg)
            }
            // runPendingIfNeeded と同じく、同じ番号の再要求では切り替わらない。
            for (pkg in pausedPip) {
                val next = pending
                if (next != null && next.index != currentIndex) break
                try {
                    d.playPackage(pkg)
                    DiagLog.d("SetRunner", "pip resume requested pkg=$pkg")
                } catch (e: Exception) {
                    DiagLog.d("SetRunner", "pip resume failed pkg=$pkg error=${e.javaClass.simpleName}")
                }
            }
            redirectWhenReady(readyAtMs, "redirect")
            if (useCurtain) d.curtain.ready() else finishWithoutCurtain()
        }

        if (directStart != null) {
            // 直接分割: 前面の監視ではなく、結果の ok で完了とする。fail と期限切れは次の方式を動かさず失敗の扱い。
            directStart(
                { if (id == operationGeneration && _opening.value != null) onBothReady() },
                {
                    if (id == operationGeneration && _opening.value != null) {
                        handleLaunchFailure(FailReason.NotReady, originalAppPkg, appPkg, useCurtain)
                    }
                },
            )
            return
        }

        val deadline = startMs + if (useCurtain) CurtainController.SAFETY_MS else BOOT_CLEAR_MS
        if (monitoringAvailable) {
            pollUntilBothReady(left, right, panelSide, sinceMs, canPoll = {
                d.clock.nowMs() < deadline && !stopMonitoringIfUnavailable(startMs, useCurtain)
            }) { onBothReady() }
        }

        val retryTimer = d.scheduler.schedule(if (vendor) (startMs + RETRY_AT_MS - d.clock.nowMs()).coerceAtLeast(0L) else RETRY_AT_MS) {
            val generation = pollGeneration
            fun current() = id == operationGeneration && generation == pollGeneration &&
                waitKind == WaitKind.Both && monitoringAvailable && d.clock.nowMs() < deadline
            if (!current() || initialPending) return@schedule
            // A periodic Binder call may still be pending. Check again just before
            // resending and require positive evidence of no progress on both reads.
            fun checkRetry(confirm: Boolean) {
                checkingRetry = true
                d.watcher.readAsync(sinceMs, valid = ::current) { read ->
                    if (id != operationGeneration) return@readAsync
                    checkingRetry = false
                    if (!current() || stopMonitoringIfUnavailable(startMs, useCurtain) || read == null) return@readAsync
                    if (ownScreenSeen || panelResumed || progressed(read.packages)) {
                        DiagLog.d("SetRunner", "retry skipped: progress left=$left right=$right")
                    } else if (!confirm) {
                        checkRetry(true)
                    } else {
                        DiagLog.d("SetRunner", "retry at $RETRY_AT_MS left=$left right=$right")
                        val result = launcher.open(left, right, ratio)
                        if (id == operationGeneration && _opening.value != null && result is LaunchResult.Failed) {
                            handleLaunchFailure(result.reason, originalAppPkg, appPkg, useCurtain)
                        }
                    }
                }
            }
            checkRetry(false)
        }
        activeTimers.add(retryTimer)

        if (!useCurtain) {
            val bootTimer = d.scheduler.schedule(if (vendor) (startMs + BOOT_CLEAR_MS - d.clock.nowMs()).coerceAtLeast(0L) else BOOT_CLEAR_MS) {
                if (id == operationGeneration && _opening.value != null) {
                    requestRewarmOnTimeout()
                    DiagLog.d("SetRunner", "boot clear at $BOOT_CLEAR_MS")
                    panelSessionReady = false
                    onSetEnded("boot timeout")
                    waitKind = WaitKind.None
                    cancelTimers()
                    finishWithoutCurtain()
                }
            }
            activeTimers.add(bootTimer)
        }
    }

    private fun pollUntilBothReady(
        left: String,
        right: String,
        panelSide: Side?,
        sinceMs: Long,
        canPoll: () -> Boolean,
        onReady: () -> Unit,
    ) {
        val id = operationGeneration
        val kind = waitKind
        val opening = _opening.value
        val appPkg = if (panelSide == Side.Left) right else left
        fun pollingCurrent() = id == operationGeneration && waitKind == kind && monitoringAvailable &&
            (kind == WaitKind.LateRedirect || (opening != null && _opening.value === opening))

        pollHistory({ sinceMs }, ::pollingCurrent, canPoll) { result ->
            val seen = result.packages
            val ready = if (panelSide != null) panelResumed && appPkg in seen
                else left in seen && right in seen
            if (ready) onReady()
        }
    }

    private fun pollHistory(
        since: () -> Long,
        pollingCurrent: () -> Boolean,
        canPoll: () -> Boolean,
        guard: Boolean = false,
        consume: (ForegroundWatcher.ReadResult) -> Unit,
    ) {
        fun schedulePoll() {
            if (!pollingCurrent()) return
            if (pollInFlight) {
                // Wait for the old Binder call to finish before starting another read.
                pollWhenIdle = ::schedulePoll
                return
            }
            val timer = d.scheduler.schedule(POLL_MS) {
                if (!pollingCurrent()) return@schedule
                if (pollInFlight || initialPending || checkingRetry) {
                    schedulePoll()
                    return@schedule
                }
                if (!canPoll()) return@schedule
                val pollId = pollGeneration
                val sinceMs = since()
                pollInFlight = true
                d.watcher.readAsync(sinceMs, executor = d.foregroundPoll ?: d.watcher.poll, valid = {
                    pollingCurrent() && pollId == pollGeneration && sinceMs == since() && canPoll()
                }) { result ->
                    pollInFlight = false
                    val whenIdle = pollWhenIdle
                    pollWhenIdle = null
                    if (pollingCurrent() && canPoll()) {
                        if (result != null) consume(result)
                        schedulePoll()
                    }
                    whenIdle?.invoke()
                }
            }
            if (guard) cancelGuard = timer else activeTimers.add(timer)
        }
        schedulePoll()
    }

    private fun sendRedirects(redirects: List<SplitRedirect>, logLabel: String) {
        for (redirect in redirects) {
            val sent = d.apps.startRedirect(redirect, adjacent = false)
            DiagLog.d("SetRunner", "$logLabel target=${redirect.targetPkg} sent=$sent")
        }
    }

    private fun delayMapsRedirect(redirect: SplitRedirect, readyAtMs: Long, openedAtMs: Long, withPanel: Boolean) {
        waitKind = WaitKind.MapsRedirectDelay
        val id = operationGeneration
        val redirectAtMs = readyAtMs + MAPS_COLD_REDIRECT_DELAY_MS
        val placementDeadlineMs = redirectAtMs + MAPS_PLACEMENT_WAIT_MS

        fun checkAndSend(recheckingPlacement: Boolean) {
            if (id != operationGeneration) return
            val remainingMs = placementDeadlineMs - d.clock.nowMs()
            if (recheckingPlacement && remainingMs < 0) {
                stopRedirectWait("panel placement timeout")
                return
            }
            if (withPanel && panelPlacement != PanelPlacement.Left && panelPlacement != PanelPlacement.Right) {
                if (remainingMs > 0) {
                    activeTimers.add(d.scheduler.schedule(minOf(POLL_MS, remainingMs)) {
                        checkAndSend(recheckingPlacement = true)
                    })
                } else {
                    stopRedirectWait("panel placement=$panelPlacement")
                }
                return
            }
            // マップは ready より前に前面になるため、開き始めからの前面化を見る。
            fun valid() = id == operationGeneration && waitKind == WaitKind.MapsRedirectDelay &&
                d.clock.nowMs() <= placementDeadlineMs && (!withPanel ||
                panelPlacement == PanelPlacement.Left || panelPlacement == PanelPlacement.Right)
            d.watcher.readAsync(openedAtMs, valid = ::valid) { result ->
                if (id != operationGeneration) return@readAsync
                if (result == null || redirect.targetPkg !in result.packages) {
                    stopRedirectWait("maps not foreground")
                    return@readAsync
                }
                waitKind = WaitKind.None
                cancelTimers()
                sendRedirects(listOf(redirect), "maps redirect")
            }
        }

        DiagLog.d("SetRunner", "maps redirect delayed ms=$MAPS_COLD_REDIRECT_DELAY_MS")
        activeTimers.add(d.scheduler.schedule((redirectAtMs - d.clock.nowMs()).coerceAtLeast(0L)) {
            checkAndSend(recheckingPlacement = false)
        })
    }

    private fun stopRedirectWait(reason: String) {
        if (waitKind == WaitKind.MapsRedirectDelay) {
            DiagLog.d("SetRunner", "maps redirect discarded reason=$reason")
        } else if (waitKind != WaitKind.LateRedirect) return
        waitKind = WaitKind.None
        cancelTimers()
    }

    private fun waitSingle(pkg: String, startMs: Long, useCurtain: Boolean) {
        panelSessionReady = false
        onSetEnded("single fallback")
        waitKind = WaitKind.Single

        val id = operationGeneration
        val deadline = startMs + if (useCurtain) CurtainController.SAFETY_MS else BOOT_CLEAR_MS
        pollHistory({ startMs }, pollingCurrent = {
            id == operationGeneration && waitKind == WaitKind.Single && monitoringAvailable &&
                _opening.value != null && d.clock.nowMs() < deadline
        }, canPoll = { !stopMonitoringIfUnavailable(startMs, useCurtain) }) { result ->
            if (result.latest == pkg) {
                DiagLog.d("SetRunner", "waitSingle ready pkg=$pkg")
                waitKind = WaitKind.None
                cancelTimers()
                readyCount++
                d.warm.markForeground(pkg)
                if (useCurtain) d.curtain.ready() else finishWithoutCurtain()
            }
        }

        if (!useCurtain) {
            val bootTimer = d.scheduler.schedule(BOOT_CLEAR_MS) {
                if (_opening.value != null) {
                    DiagLog.d("SetRunner", "boot clear single at $BOOT_CLEAR_MS")
                    waitKind = WaitKind.None
                    cancelTimers()
                    finishWithoutCurtain()
                }
            }
            activeTimers.add(bootTimer)
        }
    }

    private fun stopMonitoringIfUnavailable(startMs: Long, useCurtain: Boolean): Boolean {
        if (!monitoringAvailable) return true
        if (d.watcher.available()) return false
        monitoringAvailable = false
        panelSessionReady = false
        onSetEnded("monitoring unavailable")
        waitKind = WaitKind.None
        if (useCurtain) {
            val remainingMs = startMs + expectedDelayMs - d.clock.nowMs()
            if (remainingMs <= 0) {
                notifyLinkNotSplit()
                d.curtain.ready()
            } else {
                activeTimers.add(d.scheduler.schedule(remainingMs) {
                    waitKind = WaitKind.None
                    notifyLinkNotSplit()
                    d.curtain.ready()
                })
            }
        }
        return true
    }

    private fun onCurtainHidden(reason: HideReason) {
        val directId = directOpId
        directOpId = null
        val hiddenAtMs = d.clock.nowMs()
        val progress = hasProgress?.takeIf {
            reason == HideReason.Safety && (waitKind == WaitKind.Direct ||
                (monitoringAvailable && waitKind == WaitKind.Both))
        }
        val vendor = vendorWaiting
        val signalled = ownScreenSeen || panelResumed
        if (reason != HideReason.Ready) {
            panelSessionReady = false
            onSetEnded("curtain $reason")
        }
        DiagLog.d("SetRunner", "onCurtainHidden reason=$reason waitKind=$waitKind")
        val kind = waitKind
        val fallback = linkFallback
        val ready = linkReady.takeIf { linkWaitBoth }
        val lateRedirect = startLateRedirect
        cancelLinkCallbacks()
        finishOpeningWait()
        val cancelledOpening = _opening.value
        _opening.value = null
        if (progress != null) {
            // The curtain and pending opens never wait for the final observation.
            // Only a new read bounded by the hide time may count a timeout.
            val id = operationGeneration
            val deadline = hiddenAtMs + LATE_REDIRECT_MS
            waitKind = WaitKind.LateRedirect
            fun current() = id == operationGeneration && waitKind == WaitKind.LateRedirect
            val expiry = d.scheduler.schedule(LATE_REDIRECT_MS) {
                if (current()) stopRedirectWait("progress expired")
            }
            activeTimers.add(expiry)
            d.watcher.readAsync(bothSinceMs, hiddenAtMs, valid = {
                current() && d.clock.nowMs() < deadline
            }) { result ->
                if (!current()) return@readAsync
                expiry.cancel()
                waitKind = WaitKind.None
                if (result == null) return@readAsync
                monitoringAvailable = true
                if (vendor) d.stockLauncherWarmup.requestRewarm()
                val progressed = signalled || progress(result.packages)
                if (progressed) lateRedirect?.invoke(deadline)
                if (!homeNoted || !d.homeVisible()) {
                    if (!progressed) d.selector.onFailure(FailReason.Timeout, countable = true)
                    d.messenger.show(Notice.Slow)
                }
            }
        }
        when (reason) {
            HideReason.Cancelled -> {
                openingForBoot = false
                val cancelledAtMs = d.clock.nowMs()
                DiagLog.d("SetRunner", "opening cancelled")
                pending = null
                currentIndex = SetNavigator.HOME
                lastOpenedPair = null
                lastOpenedAtMs = null
                lastReadyAtMs = null
                startHomeSelf()
                startCancelGuard(cancelledOpening, cancelledAtMs, directId, kind == WaitKind.Direct)
                return
            }
            HideReason.Ready, HideReason.Timed -> ready?.invoke()
            HideReason.Failed, HideReason.Safety -> fallback?.invoke()
        }
        runPendingIfNeeded()
    }

    private fun finishWithoutCurtain() {
        finishOpeningWait()
        _opening.value = null
        runPendingIfNeeded()
    }

    private fun finishOpeningWait() {
        // Split ready already cleared the opening timers. Its Maps timer outlives the curtain.
        if (waitKind == WaitKind.MapsRedirectDelay) return
        waitKind = WaitKind.None
        cancelTimers()
    }

    private fun runPendingIfNeeded() {
        val p = pending
        pending = null
        if (p != null && p.index != currentIndex) {
            if (p.forBoot) openForBoot(p.index) else open(p.index)
        }
    }

    private fun cancelTimers() {
        operationGeneration++
        pollGeneration++
        initialPending = false
        checkingRetry = false
        hasProgress = null
        startLateRedirect = null
        pollWhenIdle = null
        warmupTimer?.cancel()
        warmupTimer = null
        waitingBeforeLaunch = null
        preparing = false
        vendorWaiting = false
        activeTimers.forEach { it.cancel() }
        activeTimers.clear()
    }

    private fun requestRewarmOnTimeout() {
        // Boot timeouts request rewarming with or without progress. Never count a failure here.
        if (vendorWaiting && waitKind == WaitKind.Both && monitoringAvailable &&
            !initialPending && d.watcher.available()) d.stockLauncherWarmup.requestRewarm()
    }

    fun targetFor(index: Int): CurtainTarget {
        return targetFor(index, configForOperation())
    }

    private fun targetFor(index: Int, cfg: LauncherConfig?): CurtainTarget {
        val sets = cfg?.screenSets.orEmpty()
        val count = sets.size + 1
        if (index == SetNavigator.HOME) {
            return CurtainTarget(
                setName = "ホーム",
                left = SlotPreview.App("", "ホーム"),
                right = SlotPreview.Panel,
                ratio = SplitRatio.R6_4,
                position = 0,
                count = count,
                cancellable = false,
            )
        }
        val set = sets.getOrNull(index - 1) ?: return CurtainTarget(
            setName = "ホーム",
            left = SlotPreview.App("", "ホーム"),
            right = SlotPreview.Panel,
            ratio = SplitRatio.R6_4,
            position = 0,
            count = count,
            cancellable = false,
        )
        val leftPreview = when (val l = set.slotAt(Side.Left)) {
            is Slot.App -> SlotPreview.App(l.pkg, d.labelFor(l.pkg))
            Slot.Panel -> SlotPreview.Panel
        }
        val rightPreview = when (val r = set.slotAt(Side.Right)) {
            is Slot.Panel -> SlotPreview.Panel
            is Slot.App -> SlotPreview.App(r.pkg, d.labelFor(r.pkg))
        }
        return CurtainTarget(
            setName = numberedSetLabel(index, set, d.labelFor),
            left = leftPreview,
            right = rightPreview,
            ratio = set.ratio,
            position = index,
            count = count,
        )
    }

    companion object {
        const val STOCK_LAUNCHER_PKG = "com.android.launcher3"
        const val POLL_MS = 200L
        private const val PIP_POLL_MS = 100L
        private const val PIP_TIMEOUT_MS = 1500L
        private const val MAPS_COLD_REDIRECT_DELAY_MS = 2500L
        private const val MAPS_PLACEMENT_WAIT_MS = 3000L
        private const val LATE_REDIRECT_MS = 10_000L
        const val RETRY_AT_MS = 3000L
        const val BOOT_CLEAR_MS = 10000L
        const val SELF_HOME_IGNORE_MS = 1500L
        const val CANCEL_GUARD_MS = 5000L
        const val CANCEL_GUARD_PANEL_DEBOUNCE_MS = 500L
    }
}
