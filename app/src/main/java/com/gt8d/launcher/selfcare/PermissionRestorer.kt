package com.gt8d.launcher.selfcare

import android.content.Context
import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.settings.PermissionChecker
import com.gt8d.launcher.settings.PermissionItem
import com.gt8d.launcher.split.DirectSplitClient
import com.gt8d.launcher.time.Scheduler

/** 一度でも付いていた権限の一覧(名前)を覚える。 */
interface RestoreMemory {
    fun load(): Set<String>
    fun save(items: Set<String>)
}

class PrefsRestoreMemory(context: Context) : RestoreMemory {
    private val prefs = context.getSharedPreferences("self_care", Context.MODE_PRIVATE)
    override fun load(): Set<String> = prefs.getStringSet("restore_wanted", emptySet()) ?: emptySet()
    override fun save(items: Set<String>) { prefs.edit().putStringSet("restore_wanted", items).apply() }
}

/** 起動の数秒後に1回、見たことのある権限が外れていれば system シェルで戻す。Home と Browser は対象外。 */
class PermissionRestorer(
    private val client: DirectSplitClient,
    private val checker: PermissionChecker,
    private val memory: RestoreMemory,
    private val scheduler: Scheduler,
    private val secure: SecureListStore? = null,
    private val onOverlayRestored: () -> Unit = {},
) {
    companion object {
        const val START_DELAY_MS = 5_000L
        const val VERIFY_DELAY_MS = 4_000L
        private const val PKG = "com.gt8d.launcher"
        private const val LISTENER = "$PKG/$PKG.media.MediaListenerService"
        private const val ACCESSIBILITY = "$PKG/$PKG.pip.PipWatcherService"
        val TARGETS = listOf(
            PermissionItem.Notification, PermissionItem.Overlay, PermissionItem.UsageAccess,
            PermissionItem.Accessibility, PermissionItem.Bluetooth,
        )

        const val SECURE_DELAY_MS = 2_000L
        private const val GRANT_SECURE = "pm grant $PKG android.permission.WRITE_SECURE_SETTINGS"

        /** 既存の一覧に component が無ければ、`:` でつないだ新しい値を返す。入っていれば null(書かない)。他のアプリの分は残す。 */
        fun mergeList(existing: String?, component: String): String? {
            val cur = existing?.takeIf { it.isNotEmpty() && it != "null" }
            if (cur == null) return component
            return if (cur.split(':').contains(component)) null else "$cur:$component"
        }

        /** settings put は uid 1000 のシェルで失敗するため、通知とユーザー補助は WRITE_SECURE_SETTINGS の付与だけをシェルで行う(書き込みはアプリ内)。 */
        fun script(items: Collection<PermissionItem>): String? {
            val lines = TARGETS.filter { it in items }.mapNotNull {
                when (it) {
                    PermissionItem.Notification, PermissionItem.Accessibility -> GRANT_SECURE
                    PermissionItem.Overlay -> "appops set $PKG SYSTEM_ALERT_WINDOW allow"
                    PermissionItem.UsageAccess -> "appops set $PKG GET_USAGE_STATS allow"
                    else -> "pm grant $PKG android.permission.BLUETOOTH_CONNECT"
                }
            }.distinct()
            return if (lines.isEmpty()) null else lines.joinToString("\n")
        }
    }

    fun start() { scheduler.schedule(START_DELAY_MS) { check() } }

    fun check() {
        if (!client.isAvailable()) return
        val granted = TARGETS.filter { checker.granted(it) }
        val wanted = memory.load() + granted.map { it.name }
        if (wanted != memory.load()) memory.save(wanted)
        val missing = TARGETS.filter { it.name in wanted && it !in granted }
        val s = script(missing) ?: return
        if (!client.send(s)) return
        if (secure != null && (PermissionItem.Notification in missing || PermissionItem.Accessibility in missing)) {
            scheduler.schedule(SECURE_DELAY_MS) { writeSecure(secure, missing) }
        }
        scheduler.schedule(VERIFY_DELAY_MS) {
            val after = missing.filter { !checker.granted(it) }
            DiagLog.d("SelfCare", "restore wanted=${wanted.sorted()} missing=$missing after=$after")
            if (PermissionItem.Overlay in missing && PermissionItem.Overlay !in after) onOverlayRestored()
        }
    }

    private fun writeSecure(s: SecureListStore, missing: List<PermissionItem>) {
        if (!s.canWrite()) { DiagLog.d("SelfCare", "WRITE_SECURE_SETTINGS not granted: skip"); return }
        fun add(key: String, component: String) {
            mergeList(s.get(key), component)?.let { s.put(key, it) }
        }
        if (PermissionItem.Notification in missing) add("enabled_notification_listeners", LISTENER)
        if (PermissionItem.Accessibility in missing) {
            add("enabled_accessibility_services", ACCESSIBILITY)
            s.put("accessibility_enabled", "1")
        }
    }
}

/** Settings.Secure の読み書き(アプリ内。WRITE_SECURE_SETTINGS が付いているときだけ書ける)。 */
interface SecureListStore {
    fun canWrite(): Boolean
    fun get(key: String): String?
    fun put(key: String, value: String)
}

class AndroidSecureListStore(private val context: Context) : SecureListStore {
    override fun canWrite() =
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    override fun get(key: String): String? = android.provider.Settings.Secure.getString(context.contentResolver, key)
    override fun put(key: String, value: String) {
        runCatching { android.provider.Settings.Secure.putString(context.contentResolver, key, value) }
            .onFailure { DiagLog.d("SelfCare", "secure put $key failed: ${it.javaClass.simpleName}") }
    }
}
