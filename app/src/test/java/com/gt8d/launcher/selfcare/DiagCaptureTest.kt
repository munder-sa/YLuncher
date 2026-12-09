package com.gt8d.launcher.selfcare

import com.gt8d.launcher.split.DirectSplitClient
import com.gt8d.launcher.time.Clock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagCaptureTest {
    private class FakeClient(var available: Boolean = true) : DirectSplitClient {
        val scripts = mutableListOf<String>()
        override fun isAvailable() = available
        override fun send(script: String): Boolean { scripts.add(script); return true }
    }

    private var now = 0L
    private val client = FakeClient()
    private val diag = DiagCapture(client, Clock { now })
    private val savePid = "LP=\$(pidof com.android.launcher3)"
    private val killSamePid = "[ -n \"\$LP\" ] && [ \"\$(pidof com.android.launcher3)\" = \"\$LP\" ] && kill \$LP"

    @Test fun capture_script_has_dir_files_and_keeps_10() {
        val s = DiagCapture.script("recents_timeout", capture = true, kill = false)!!
        assertTrue(s.contains("O=/data/system/yl_diag/\$D-recents_timeout"))
        assertTrue(s.contains("logcat -d -b main,system,crash -t 4000 > \$O/logcat.txt"))
        assertTrue(s.contains("am stack list > \$O/stack.txt"))
        assertTrue(s.contains("dumpsys activity service com.android.systemui/.SystemUIService WMShell > \$O/wmshell.txt"))
        assertTrue(s.contains("screencap -p > \$O/screen.png"))
        assertTrue(s.contains("ls -1 /data/system/yl_diag | sort -r | tail -n +11"))
        assertTrue(s.endsWith("&") && !s.contains("kill") && !s.contains("§"))
        assertTrue(!s.contains("pidof com.android.launcher3"))
    }

    @Test fun reason_is_restricted_to_lowercase_and_underscore() {
        assertEquals("a_b__c_", DiagCapture.safeReason("A_b; c/"))
        assertEquals("unknown", DiagCapture.safeReason(""))
        assertTrue(DiagCapture.script("x\$(reboot)", true, false)!!.contains("-x__reboot_; mkdir"))
    }

    @Test fun capture_limited_to_once_per_60s() {
        diag.capture("a")
        now = 59_999; diag.capture("b")
        assertEquals(1, client.scripts.size)
        now = 60_000; diag.capture("c")
        assertEquals(2, client.scripts.size)
    }

    @Test fun kill_follows_capture_and_is_limited_to_once_per_10min() {
        diag.capture("launcher_stuck", recoverLauncher = true)
        val s = client.scripts[0]
        assertTrue(s.startsWith("(\n$savePid\nD="))
        assertTrue(s.indexOf("screencap") in 0 until s.indexOf(killSamePid))
        now = 120_000; diag.capture("launcher_stuck", recoverLauncher = true)
        assertTrue(!client.scripts[1].contains("kill") && client.scripts[1].contains("screencap"))
        now = 100_000; diag.capture("launcher_stuck", recoverLauncher = true)   // capture 間隔内・kill 間隔内: 何も送らない
        assertEquals(2, client.scripts.size)
        now = 600_000; diag.capture("launcher_stuck", recoverLauncher = true)
        assertTrue(client.scripts[2].contains(killSamePid))
    }

    @Test fun kill_alone_when_capture_is_rate_limited() {
        diag.capture("a")
        now = 1_000; diag.capture("launcher_stuck", recoverLauncher = true)
        assertEquals("(\n$savePid\n$killSamePid\n) >/dev/null 2>&1 &", client.scripts[1])
    }

    @Test fun unavailable_sends_nothing() {
        client.available = false
        diag.capture("a", recoverLauncher = true)
        assertTrue(client.scripts.isEmpty())
    }
}
