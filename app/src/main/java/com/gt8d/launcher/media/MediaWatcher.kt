package com.gt8d.launcher.media

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.gt8d.launcher.diag.DiagLog
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.CookieJar
import okhttp3.OkHttpClient

internal class ValidatedNetworkTracker<N>(private val onRetry: () -> Unit) {
    private val validated = mutableSetOf<N>()

    fun onAvailable(network: N) {
        onRetry()
    }

    fun onCapabilitiesChanged(network: N, isValidated: Boolean) {
        if (isValidated) {
            if (validated.add(network)) onRetry()
        } else {
            validated.remove(network)
        }
    }

    fun onLost(network: N) {
        validated.remove(network)
    }

    fun clear() {
        validated.clear()
    }
}

internal class NotificationArtworkDiag(
    private val onLog: (pkg: String, hasLargeIcon: Boolean) -> Unit,
) {
    private val lastLargeIconByPackage = mutableMapOf<String, Boolean>()

    fun onPosted(pkg: String, missingPackages: Set<String>, hasMediaSession: Boolean, hasLargeIcon: Boolean) {
        lastLargeIconByPackage.keys.retainAll(missingPackages)
        if (pkg !in missingPackages || !hasMediaSession) return
        if (lastLargeIconByPackage[pkg] == hasLargeIcon) return
        lastLargeIconByPackage[pkg] = hasLargeIcon
        onLog(pkg, hasLargeIcon)
    }

    fun onRemoved(pkg: String?) {
        if (pkg != null) lastLargeIconByPackage.remove(pkg)
    }

    fun clear() {
        lastLargeIconByPackage.clear()
    }
}

object MediaWatcher {
    private const val TAG = "GT8D"
    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private var appContext: Context? = null
    private var sessionManager: MediaSessionManager? = null
    private var sessionsChangedListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var labelReceiver: BroadcastReceiver? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private val artworkClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .cookieJar(CookieJar.NO_COOKIES)
        .build()
    private val artworkLoader = ArtworkFallbackLoader(
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        fetch = { fetchArtworkBitmap(artworkClient, it) },
    )
    private val validatedNetworkTracker = ValidatedNetworkTracker<Network> { artworkLoader.onNetworkAvailable() }
    private val cache = MediaSessionCache(object : MediaSessionCache.Access<MediaController> {
        override fun packageName(controller: MediaController) = controller.packageName
        override fun sessionKey(controller: MediaController) = controller.sessionToken
        override fun metadata(controller: MediaController) = controller.metadata
        override fun playbackState(controller: MediaController) = controller.playbackState
        override fun appLabel(pkg: String) = resolveAppLabel(pkg)
        override fun register(controller: MediaController, callback: MediaController.Callback) =
            controller.registerCallback(callback)
        override fun unregister(controller: MediaController, callback: MediaController.Callback) =
            controller.unregisterCallback(callback)
    }, onChanged = { _nowPlaying.value = it }, artworkFallback = artworkLoader)

    /** 表示中だけ有効な Main スコープを渡す。相手変更は同じ購読の updatePartner へ。 */
    internal fun boardPlayback(
        scope: CoroutineScope,
        partnerPkg: String?,
        memory: BoardPlaybackMemory = BoardPlaybackMemory(),
    ): BoardPlayback = BoardPlayback(scope, partnerPkg, cache, splitMemory = memory)

    /** ホーム表示中だけ、既存の pickSession の選択に追従する。 */
    internal fun homeBoardPlayback(scope: CoroutineScope): BoardPlayback =
        BoardPlayback(scope, partnerPkg = null, cache = cache, splitMemory = null)

    fun start(context: Context) {
        stop()
        val ctx = context.applicationContext
        appContext = ctx
        val manager = ctx.getSystemService(MediaSessionManager::class.java)
        if (manager == null) {
            Log.w(TAG, "MediaSessionManager is unavailable")
            appContext = null
            return
        }
        sessionManager = manager
        val component = ComponentName(ctx, MediaListenerService::class.java)
        val listener = object : MediaSessionManager.OnActiveSessionsChangedListener {
            override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
                if (sessionsChangedListener !== this) return
                cache.replaceControllers(controllers.orEmpty())
            }
        }
        sessionsChangedListener = listener
        try {
            registerLabelReceiver(ctx)
            registerNetworkCallback(ctx)
            manager.addOnActiveSessionsChangedListener(listener, component)
            val initial = manager.getActiveSessions(component)
            cache.replaceControllers(initial)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start MediaWatcher", e)
            stop()
        }
    }

    fun stop() {
        val listener = sessionsChangedListener
        sessionsChangedListener = null
        val receiver = labelReceiver
        labelReceiver = null
        val callback = networkCallback
        networkCallback = null
        validatedNetworkTracker.clear()
        cache.clear()
        if (callback != null) {
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to remove artwork network callback", e)
            }
        }
        connectivityManager = null
        if (listener != null) {
            try {
                sessionManager?.removeOnActiveSessionsChangedListener(listener)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to remove session listener", e)
            }
        }
        if (receiver != null) {
            try {
                appContext?.unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to remove media label receiver", e)
            }
        }
        sessionManager = null
        appContext = null
    }

    internal fun packagesMissingArtwork(): Set<String> =
        if (sessionsChangedListener == null) emptySet() else cache.activePackagesMissingArtwork()

    // PiP から戻して分割を組み直す間、再生中のアプリが裏に回ったと判断して PiP に入り直すのを防ぐ(実機で確認)。
    fun pauseIfPlaying(pkg: String): Boolean {
        val controller = cache.controllers.firstOrNull {
            it.packageName == pkg && it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: return false
        return try {
            controller.transportControls.pause()
            true
        } catch (e: Exception) {
            Log.w(TAG, "MediaWatcher.pauseIfPlaying failed", e)
            false
        }
    }

    fun playPackage(pkg: String) {
        val controller = cache.controllers.firstOrNull { it.packageName == pkg } ?: return
        try {
            controller.transportControls.play()
        } catch (e: Exception) {
            Log.w(TAG, "MediaWatcher.playPackage failed", e)
        }
    }

    fun play() {
        runTransport("play") { it.transportControls.play() }
    }

    fun pause() {
        runTransport("pause") { it.transportControls.pause() }
    }

    fun next() {
        runTransport("next") { it.transportControls.skipToNext() }
    }

    fun previous() {
        runTransport("previous") { it.transportControls.skipToPrevious() }
    }

    fun seekTo(ms: Long) {
        runTransport("seekTo") { it.transportControls.seekTo(ms) }
    }

    fun favorite() {
        runTransport("favorite") { controller ->
            val customAction = controller.playbackState?.customActions
                ?.firstOrNull { it.action in MediaSessionCache.FAVORITE_ACTION_IDS }
                ?: return@runTransport
            controller.transportControls.sendCustomAction(customAction, customAction.extras)
        }
    }

    private inline fun runTransport(name: String, block: (MediaController) -> Unit) {
        val controller = cache.selectedController ?: return
        try {
            block(controller)
        } catch (e: Exception) {
            Log.w(TAG, "MediaWatcher.$name failed", e)
        }
    }

    private fun registerLabelReceiver(ctx: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (labelReceiver !== this) return
                when (intent.action) {
                    Intent.ACTION_LOCALE_CHANGED, Intent.ACTION_CONFIGURATION_CHANGED -> cache.invalidateLabels()
                    Intent.ACTION_PACKAGE_ADDED, Intent.ACTION_PACKAGE_CHANGED,
                    Intent.ACTION_PACKAGE_REMOVED, Intent.ACTION_PACKAGE_REPLACED -> {
                        intent.data?.schemeSpecificPart?.let { cache.invalidateLabels(it) }
                    }
                }
            }
        }
        ctx.registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
        }, Context.RECEIVER_EXPORTED)
        labelReceiver = receiver
        ctx.registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }, Context.RECEIVER_EXPORTED)
    }

    private fun registerNetworkCallback(ctx: Context) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (networkCallback !== this) return
                validatedNetworkTracker.onAvailable(network)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                if (networkCallback !== this) return
                validatedNetworkTracker.onCapabilitiesChanged(
                    network,
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                )
            }

            override fun onLost(network: Network) {
                if (networkCallback !== this) return
                validatedNetworkTracker.onLost(network)
            }
        }
        try {
            val manager = ctx.getSystemService(ConnectivityManager::class.java) ?: return
            connectivityManager = manager
            networkCallback = callback
            manager.registerNetworkCallback(
                NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
                callback,
                Handler(Looper.getMainLooper()),
            )
        } catch (e: Exception) {
            networkCallback = null
            connectivityManager = null
            Log.w(TAG, "Failed to register artwork network callback", e)
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        val pm = appContext?.packageManager ?: return pkg
        return try {
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString().ifBlank { pkg }
        } catch (_: Exception) {
            pkg
        }
    }
}

class MediaListenerService : NotificationListenerService() {
    private val diag = NotificationArtworkDiag { pkg, hasLargeIcon ->
        DiagLog.d("Artwork", "notif pkg=$pkg hasMediaSession=true largeIcon=$hasLargeIcon")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaWatcher.start(applicationContext)
    }

    override fun onListenerDisconnected() {
        diag.clear()
        MediaWatcher.stop()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // 診断対象のパッケージ名と MediaSession キー・LargeIcon の有無だけを確認する。
        // 通知のタイトル・本文・その他の extras の値は読まない・保存しない。
        if (sbn == null) return
        val pkg = sbn.packageName
        val missing = MediaWatcher.packagesMissingArtwork()
        val hasMediaSession = pkg in missing &&
            sbn.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val hasLargeIcon = hasMediaSession && sbn.notification.getLargeIcon() != null
        diag.onPosted(pkg, missing, hasMediaSession, hasLargeIcon)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // 通知の内容は読まない・保存しない
        diag.onRemoved(sbn?.packageName)
    }
}
