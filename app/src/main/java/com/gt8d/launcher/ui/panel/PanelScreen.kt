package com.gt8d.launcher.ui.panel

import android.content.ComponentName
import android.os.SystemClock
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.config.MAX_PANEL_APPS
import com.gt8d.launcher.config.PanelView
import com.gt8d.launcher.ui.home.HomeClockHeader
import com.gt8d.launcher.ui.home.HomeMiniPlayer
import com.gt8d.launcher.ui.home.HomeSetCards
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.ui.layout.PanelLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gt8d.launcher.ui.lifecycle.VisibleUiEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.HiddenApps
import com.gt8d.launcher.media.BoardPlaybackMemory
import com.gt8d.launcher.media.MediaWatcher
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.weather.WeatherState
import com.gt8d.launcher.split.AndroidActivityLauncher
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.ui.apps.AppListScreen
import com.gt8d.launcher.ui.apps.AppListEntry
import com.gt8d.launcher.ui.apps.seedAppList
import com.gt8d.launcher.ui.apps.toggleRegistered
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.compose.runtime.rememberCoroutineScope
import com.gt8d.launcher.diag.DiagLog

@Composable
internal fun PanelScreen(
    inSplit: Boolean,
    onLaunchComponent: ((ComponentName) -> Unit)? = null,
    onOpenSettings: () -> Unit = {},
    onNewSet: () -> Unit = {},
    onEditLists: () -> Unit = {},
    homeWide: Boolean = false,
    homeConfig: LauncherConfig? = null,
    placement: PanelPlacement? = null,
    onOpenPermissionSettings: () -> Unit = {},
    nowPlaying: StateFlow<NowPlaying?> = MediaWatcher.nowPlaying,
    elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
    fromPanelActivity: Boolean = false,
    splitPlaybackMemory: BoardPlaybackMemory? = null,
    splitDisplayMode: BoardDisplayMode? = null,
    onLaunchApp: (String) -> Unit,
) {
    val context = LocalContext.current
    val latestConfig by AppGraph.latestConfig.collectAsStateWithLifecycle()
    val catalog = AppGraph.appCatalogState
    val apps by key(catalog) { catalog.snapshot.collectAsStateWithLifecycle() }
    val environment = rememberPanelEnvironment(catalog)
    val config = homeConfig ?: latestConfig ?: return
    val board = if (fromPanelActivity && inSplit && config.boardEnabled) {
        rememberBoardTabSelection(config.boardTab)
    } else null
    // 設定で旧パネルに戻した場合は、アプリ一覧やアイコン待ちでも選択を解除する。
    if (!config.boardEnabled && splitDisplayMode?.expandedPackage != null) {
        SideEffect { splitDisplayMode.collapse() }
    }
    val displayMode = if (board != null) {
        splitDisplayMode ?: remember(splitPlaybackMemory) { BoardDisplayMode() }
    } else null
    var pending by rememberSaveable { mutableStateOf<PanelView?>(null) }
    val scope = rememberCoroutineScope()
    val viewSaveMutex = remember { Mutex() }
    LaunchedEffect(config.panelView, pending) {
        if (pending == config.panelView) pending = null
    }
    var showAppList by rememberSaveable { mutableStateOf(false) }
    val homeBoard = homeWide && config.boardEnabled
    val legacyPlayer = board == null && !homeBoard && !showAppList
    val now = if (legacyPlayer) nowPlaying.collectAsStateWithLifecycle().value else null
    val lyrics = if (legacyPlayer && config.lyricsEnabled) {
        AppGraph.lyrics.results.collectAsStateWithLifecycle().value.forTrack(now)
    } else LyricsState.Off
    val iconPage = rememberSaveable { mutableIntStateOf(0) }
    val frequent by AppGraph.frequentApps.collectAsStateWithLifecycle()
    val settings = apps.settings
    val settingsApp = remember(catalog, settings, apps.appRevision) {
        settings?.let { AppInfo(it.packageName, "設定", apps.info(it.packageName).icon, true) }
    }
    val view = pending ?: config.panelView
    val tab = board?.selected
    val iconPkg = if (legacyPlayer) now?.pkg else nowPlaying.value?.pkg
    val launchable = remember(environment.appListEntries) {
        environment.appListEntries.mapTo(mutableSetOf()) { it.pkg }
    }
    val boardPackages = if (tab == BoardTab.Apps && !showAppList) launchable else emptySet()
    val iconPlan = remember(config, view, homeWide, iconPkg, frequent, apps.installed, settings, tab, boardPackages) {
        initialIconPlan(config, view, homeWide, iconPkg, frequent, apps.installed, settings?.packageName,
            tab, boardPackages)
    }
    LaunchedEffect(catalog, iconPlan.foreground) { catalog.request(iconPlan.foreground) }
    val foregroundReady = apps.ready && apps.infos.keys.containsAll(iconPlan.foreground)
    var prepared by remember(catalog) { mutableStateOf(foregroundReady) }
    LaunchedEffect(catalog, foregroundReady) {
        if (foregroundReady) prepared = true
    }
    if (!apps.ready || !prepared) return

    LaunchedEffect(catalog, iconPlan) {
        // Frame callbacks precede drawing. Leave a whole frame for the visible content
        // before starting background work, including when this is the first composition.
        withFrameNanos { }
        withFrameNanos { }
        catalog.request(iconPlan.background)
    }

    val appListGridState = rememberLazyGridState()
    val boardAppsGridState = rememberLazyGridState()
    val homeAppRowState = rememberLazyListState()
    val launchEntry: (AppListEntry) -> Unit = { entry ->
        val component = ComponentName(entry.pkg, entry.cls)
        if (onLaunchComponent != null) onLaunchComponent(component)
        else AndroidActivityLauncher(context).startComponent(component, adjacent = inSplit)
    }

    val seed = seedAppList(config, emptySet(), launchable)
    val registered: Set<String> = (config.appListPkgs ?: seed).toSet()
    LaunchedEffect(homeConfig != null || latestConfig != null, config.appListPkgs, apps.ready) {
        if (apps.ready && (homeConfig != null || latestConfig != null) && config.appListPkgs == null) {
            try {
                val recent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.gt8d.launcher.apps.UsageHistory(context)
                        .launchesSince(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
                        ?.map { it.pkg }?.toSet().orEmpty() - setOf(context.packageName,
                        com.gt8d.launcher.apps.OwnPackages.PANEL_HOST) - HiddenApps.packages
                }
                AppGraph.config.update { cur ->
                    if (cur.appListPkgs != null) cur
                    else cur.copy(appListPkgs = seedAppList(cur, recent, launchable))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DiagLog.d("Panel", "app list seed save failed: $e")
            }
        }
    }

    if (showAppList) {
        LaunchedEffect(catalog, apps.entries) { catalog.request(apps.entries.map { it.pkg }.toSet()) }
        AppListScreen(
            registered = registered,
            onToggle = { pkg ->
                scope.launch {
                    try {
                        AppGraph.config.update { it.copy(appListPkgs = toggleRegistered(it.appListPkgs ?: seed, pkg)) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        DiagLog.d("Panel", "app list toggle save failed: $e")
                    }
                }
            },
            gridState = appListGridState,
            iconRevision = environment.appRevision.toInt(),
            entries = environment.appListEntries,
            iconFor = { pkg -> apps.info(pkg).icon },
            onLaunch = { entry ->
                launchEntry(entry)
                showAppList = false
            },
            onClose = { showAppList = false },
            onOpenSettings = { showAppList = false; onOpenSettings() },
        )
        return
    }

    val currentIndex by AppGraph.runner.currentIndexFlow.collectAsStateWithLifecycle()
    val installedPkgs = environment.installedPkgs
    val idleApp = remember(catalog, config.idleApp, installedPkgs, environment.appRevision) {
        apps.info(config.idleApp)
    }
    val panelApps = remember(catalog, config.panelApps, installedPkgs, environment.appRevision) {
        config.panelApps.map { apps.info(it) }
    }
    val dockApps = remember(catalog, iconPlan.dockPackages, environment.appRevision) {
        iconPlan.dockPackages.map { apps.info(it) }
    }

    val positionState = if (legacyPlayer) rememberPanelPlaybackPosition(now, elapsedRealtime) else null
    val weather = if (board == null) {
        val weatherRepository = AppGraph.weather
        VisibleUiEffect(weatherRepository) { weatherRepository.whileVisible() }
        weatherRepository.state.collectAsStateWithLifecycle().value
    } else WeatherState()
    val state = PanelState(
        weather = weather,
        placement = placement,
        now = now,
        idleApp = idleApp,
        position = { positionState?.longValue ?: 0L },
        panelApps = panelApps,
        dockApps = dockApps,
        dockStatus = environment.dockStatus,
        showCar = AppGraph.bridge.carHomeAvailable,
        needsPermission = environment.needsPermission,
        missingPermissions = environment.missingPermissions,
        settingsApp = settingsApp,
        lyrics = lyrics,
        lyricsEnabled = config.lyricsEnabled,
        boardReduceMotion = config.boardReduceMotion,
        boardArtworkColor = config.boardArtworkColor,
    )

    val actions = PanelActions(
        onMediaAction = { action ->
            when (action) {
                MediaAction.Play -> MediaWatcher.play()
                MediaAction.Pause -> MediaWatcher.pause()
                MediaAction.Next -> MediaWatcher.next()
                MediaAction.Prev -> MediaWatcher.previous()
                MediaAction.Favorite -> MediaWatcher.favorite()
            }
        },
        onSeek = { ms -> MediaWatcher.seekTo(ms) },
        onToggleLyrics = {
            scope.launch {
                try {
                    AppGraph.config.update { it.copy(lyricsEnabled = !it.lyricsEnabled) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    DiagLog.d("Panel", "lyrics toggle save failed: $e")
                }
            }
        },
        onLaunch = onLaunchApp,
        onAdd = onEditLists,
        onHome = { AppGraph.runner.home() },
        onCar = { AppGraph.bridge.switchToCarScreen() },
        onAppList = { showAppList = true },
        onAppListLongPress = onOpenSettings,
        onOpenPermissions = onOpenPermissionSettings,
        onSettings = {
            settings?.let { component ->
                if (onLaunchComponent != null) onLaunchComponent(component)
                else AndroidActivityLauncher(context).startComponent(component, adjacent = inSplit)
            }
        },
    )

    if (homeWide) {
        val appInfo: (String) -> AppInfo = { apps.info(it) }
        val playback = if (homeBoard) rememberBoardBinding(splitMemory = null) else null
        val boardContent: (@Composable () -> Unit)? = if (playback == null) null else {
            {
                BoundMusicBoard(state, actions, elapsedRealtime,
                    playback = playback, homeAppInfo = appInfo)
            }
        }
        HomeWideContent(state, actions, config, appInfo, currentIndex,
            onOpen = { AppGraph.runner.open(it) }, onNewSet = onNewSet, homeAppRowState = homeAppRowState,
            quick = if (homeBoard) quickSource(playback, null) else null,
            boardContent = boardContent)
    } else {
        val panelState = state.copy(view = view,
            sets = config.screenSets, currentSetIndex = currentIndex,
            setAppInfo = { apps.info(it) })
        val panelActions = actions.copy(
            onOpenSet = { if (AppGraph.runner.opening.value == null) AppGraph.runner.open(it) },
            onNewSet = { if (AppGraph.runner.opening.value == null) onNewSet() },
        )
        if (board != null) {
            // 編集中も再生の保留・復元判定を継続し、操作と位置の更新はボード表示時だけにする。
            val playback = if (board.selected == BoardTab.Board) {
                rememberBoardBinding(splitPlaybackMemory ?: board.playbackMemory)
            } else null
            EditableBoardPanel(
                panelState, panelActions, board.selected, board::select, layout = config.boardLayout,
                onSave = ::saveBoardLayout,
                apps = {
                    BoardAppsGrid(environment.appListEntries, config.panelApps, boardAppsGridState,
                        iconFor = { pkg -> apps.info(pkg).icon }, onLaunch = launchEntry)
                },
                canEditLower = { playback?.value?.let { it.now == null } == true },
                quick = quickSource(playback, displayMode) { board.selected == tab && !showAppList },
            ) { onEdit ->
                if (playback != null) {
                    BoundMusicBoard(panelState, panelActions, elapsedRealtime, config.boardLayout, onEdit, playback,
                        displayMode = displayMode)
                }
            }
            return
        }
        PanelContent(iconPage = iconPage, state = panelState,
            actions = panelActions.copy(onSelectView = { view ->
                pending = view
                scope.launch {
                    try {
                        viewSaveMutex.withLock {
                            AppGraph.config.update { it.copy(panelView = view) }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        DiagLog.d("Panel", "panel view save failed: $e")
                    }
                }
            }))
    }
}

private fun quickSource(
    playback: androidx.compose.runtime.State<BoardPanelBinding?>?,
    displayMode: BoardDisplayMode?,
    available: () -> Boolean = { true },
) = BoardQuickSource(
    config = { AppGraph.latestConfig.value },
    playback = playback,
    displayMode = displayMode,
    phase = AppGraph.boot.phase,
    opening = AppGraph.runner.opening,
    save = { AppGraph.config.update(it) },
    available = available,
)

private suspend fun saveBoardLayout(layout: BoardLayout) {
    AppGraph.config.update { it.copy(boardLayout = layout) }
}

internal val LocalClockCompositionObserver = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal fun HomeWideContent(
    state: PanelState,
    actions: PanelActions,
    config: LauncherConfig,
    appInfo: (String) -> AppInfo,
    currentIndex: Int,
    onOpen: (Int) -> Unit,
    onNewSet: () -> Unit,
    homeAppRowState: LazyListState = rememberLazyListState(),
    quick: BoardQuickSource? = null,
    boardContent: (@Composable () -> Unit)? = null,
) {
    val source = quick?.takeIf { config.boardEnabled && boardContent != null }
    BoardQuickHost(source, BoardTab.Board, false, state.boardReduceMotion, actions.onAppListLongPress) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val playerWidth = PanelLayout.homePlayerWidthDp(maxWidth.value)
            Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                BoardQuickBackground(Modifier.weight(1f).fillMaxHeight()) { left ->
                    BoxWithConstraints(left) {
                        val clockHeight = maxHeight * 0.22f
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (state.needsPermission) {
                                PermissionBanner(state.missingPermissions, actions.onOpenPermissions)
                            }
                            val clockCompositionObserver = LocalClockCompositionObserver.current
                            androidx.compose.runtime.SideEffect { clockCompositionObserver() }
                            HomeClockHeader(clockHeight, weather = state.weather)
                            HomeSetCards(config.screenSets, appInfo, currentIndex, onOpen, onNewSet,
                                Modifier.fillMaxWidth().weight(1f),
                                selectedBackground = if (config.boardEnabled && boardContent != null) {
                                    Color(0xFF353535)
                                } else Palette.Background1)
                            com.gt8d.launcher.ui.home.HomeAppRow(
                                state.panelApps.take(MAX_PANEL_APPS), actions.onLaunch, actions.onAdd,
                                Modifier.fillMaxWidth(), state = homeAppRowState)
                        }
                    }
                }
                val player = Modifier.width(playerWidth.dp).fillMaxHeight()
                if (boardContent != null) {
                    Box(player.testTag("home_player")) { BoardQuickBody(boardContent) }
                } else {
                    HomeMiniPlayer(state.now, state.idleApp, state.position, appInfo, actions.onMediaAction,
                        actions.onSeek, actions.onLaunch, player, lyrics = state.lyrics,
                        lyricsEnabled = state.lyricsEnabled, onToggleLyrics = actions.onToggleLyrics)
                }
                BoardDock(state, actions, showHome = false)
            }
        }
    }
}
