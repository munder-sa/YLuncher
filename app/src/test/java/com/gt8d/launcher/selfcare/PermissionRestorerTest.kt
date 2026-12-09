package com.gt8d.launcher.selfcare

import com.gt8d.launcher.settings.PermissionChecker
import com.gt8d.launcher.settings.PermissionItem
import com.gt8d.launcher.split.DirectSplitClient
import com.gt8d.launcher.time.FakeScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionRestorerTest {
    private class FakeClient(var available: Boolean = true) : DirectSplitClient {
        val scripts = mutableListOf<String>()
        override fun isAvailable() = available
        override fun send(script: String): Boolean { scripts.add(script); return true }
    }
    private class Mem(var items: Set<String> = emptySet()) : RestoreMemory {
        override fun load() = items
        override fun save(items: Set<String>) { this.items = items }
    }

    private val client = FakeClient()
    private val mem = Mem()
    private val sched = FakeScheduler()
    private var granted = setOf<PermissionItem>()
    private val checker = object : PermissionChecker { override fun granted(item: PermissionItem) = item in granted }
    private var overlayRestorations = 0
    private val restorer = PermissionRestorer(client, checker, mem, sched) { overlayRestorations++ }

    @Test fun restoredOverlay_callsBackOnceAfterVerification() {
        mem.items = setOf("Overlay")
        restorer.check()
        granted = setOf(PermissionItem.Overlay)
        sched.advanceBy(PermissionRestorer.VERIFY_DELAY_MS - 1)
        assertEquals(0, overlayRestorations)
        sched.advanceBy(1)
        assertEquals(1, overlayRestorations)
        sched.advanceBy(PermissionRestorer.VERIFY_DELAY_MS)
        assertEquals(1, overlayRestorations)
    }

    @Test fun stillMissingOverlay_doesNotCallBack() {
        mem.items = setOf("Overlay")
        restorer.check()
        sched.advanceBy(PermissionRestorer.VERIFY_DELAY_MS)
        assertEquals(0, overlayRestorations)
    }

    @Test fun overlayAlreadyGranted_doesNotCallBackWhenAnotherPermissionReturns() {
        mem.items = setOf("Overlay", "Bluetooth")
        granted = setOf(PermissionItem.Overlay)
        restorer.check()
        granted = granted + PermissionItem.Bluetooth
        sched.advanceBy(PermissionRestorer.VERIFY_DELAY_MS)
        assertEquals(0, overlayRestorations)
    }

    @Test fun one_line_per_item() {
        assertEquals("appops set com.gt8d.launcher SYSTEM_ALERT_WINDOW allow", PermissionRestorer.script(listOf(PermissionItem.Overlay)))
        assertEquals("appops set com.gt8d.launcher GET_USAGE_STATS allow", PermissionRestorer.script(listOf(PermissionItem.UsageAccess)))
        assertEquals("pm grant com.gt8d.launcher android.permission.BLUETOOTH_CONNECT", PermissionRestorer.script(listOf(PermissionItem.Bluetooth)))
        assertEquals(null, PermissionRestorer.script(listOf(PermissionItem.Home, PermissionItem.Browser)))
    }

    private val grant = "pm grant com.gt8d.launcher android.permission.WRITE_SECURE_SETTINGS"
    private val nl = "com.gt8d.launcher/com.gt8d.launcher.media.MediaListenerService"

    @Test fun notification_and_accessibility_only_grant_secure_settings_once() {
        assertEquals(grant, PermissionRestorer.script(listOf(PermissionItem.Notification)))
        assertEquals(grant, PermissionRestorer.script(listOf(PermissionItem.Accessibility)))
        assertEquals(grant, PermissionRestorer.script(listOf(PermissionItem.Notification, PermissionItem.Accessibility)))
        assertTrue(!PermissionRestorer.script(PermissionItem.entries)!!.contains("settings put"))
    }

    @Test fun merge_list_keeps_other_values() {
        assertEquals("a/b:$nl", PermissionRestorer.mergeList("a/b", nl))
        assertEquals(nl, PermissionRestorer.mergeList("", nl))
        assertEquals(nl, PermissionRestorer.mergeList(null, nl))
        assertEquals(nl, PermissionRestorer.mergeList("null", nl))
        assertEquals(null, PermissionRestorer.mergeList("a/b:$nl", nl))
        assertEquals("$nl.x:$nl", PermissionRestorer.mergeList("$nl.x", nl))
    }

    private class FakeSecure(var can: Boolean, val map: MutableMap<String, String?>) : SecureListStore {
        val puts = mutableListOf<Pair<String, String>>()
        override fun canWrite() = can
        override fun get(key: String) = map[key]
        override fun put(key: String, value: String) { puts.add(key to value); map[key] = value }
    }

    private fun withSecure(s: FakeSecure) = PermissionRestorer(client, checker, mem, sched, s)

    @Test fun secure_write_after_grant_appends_and_enables_accessibility() {
        val s = FakeSecure(true, mutableMapOf("enabled_accessibility_services" to "x/y", "enabled_notification_listeners" to null))
        mem.items = setOf("Accessibility", "Notification")
        withSecure(s).check()
        sched.advanceBy(PermissionRestorer.SECURE_DELAY_MS - 1)
        assertTrue(s.puts.isEmpty())
        sched.advanceBy(1)
        assertEquals(
            listOf(
                "enabled_notification_listeners" to nl,
                "enabled_accessibility_services" to "x/y:com.gt8d.launcher/com.gt8d.launcher.pip.PipWatcherService",
                "accessibility_enabled" to "1",
            ),
            s.puts,
        )
    }

    @Test fun secure_write_skipped_without_permission() {
        val s = FakeSecure(false, mutableMapOf())
        mem.items = setOf("Accessibility")
        withSecure(s).check()
        sched.advanceBy(10_000)
        assertTrue(s.puts.isEmpty())
    }

    @Test fun only_previously_seen_permissions_are_restored() {
        granted = setOf(PermissionItem.Overlay, PermissionItem.Accessibility)
        restorer.check()
        assertTrue(client.scripts.isEmpty())
        assertEquals(setOf("Overlay", "Accessibility"), mem.items)
        granted = setOf(PermissionItem.Overlay)   // Accessibility が外れた。UsageAccess は一度も見ていない
        restorer.check()
        assertEquals(1, client.scripts.size)
        assertEquals(grant, client.scripts[0])
    }

    @Test fun home_and_browser_are_never_remembered() {
        granted = setOf(PermissionItem.Home, PermissionItem.Browser)
        restorer.check()
        assertTrue(mem.items.isEmpty())
    }

    @Test fun unavailable_does_nothing() {
        client.available = false
        mem.items = setOf("Overlay")
        restorer.check()
        assertTrue(client.scripts.isEmpty())
    }

    @Test fun start_checks_once_after_delay() {
        mem.items = setOf("Bluetooth")
        restorer.start()
        sched.advanceBy(PermissionRestorer.START_DELAY_MS - 1)
        assertTrue(client.scripts.isEmpty())
        sched.advanceBy(1)
        assertEquals(1, client.scripts.size)
        sched.advanceBy(60_000)
        assertEquals(1, client.scripts.size)
    }
}
