package com.gt8d.launcher.selfcare

import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.split.DirectSplitClient
import com.gt8d.launcher.time.Clock

/**
 * 失敗の記録(B)と純正ランチャーの回復(C)を、system シェルへ裏で行わせる。
 * 記録は 60 秒に1回まで、回復の kill は 10 分に1回まで(プロセスの中で数える)。
 * kill は記録の後に同じ裏のシェルで行う(固まった状態を先に残すため)。
 */
class DiagCapture(private val client: DirectSplitClient, private val clock: Clock) {
    companion object {
        const val DIR = "/data/system/yl_diag"
        const val KEEP = 10
        const val CAPTURE_INTERVAL_MS = 60_000L
        const val KILL_INTERVAL_MS = 10 * 60_000L
        private const val KILL = """[ -n "§LP" ] && [ "§(pidof com.android.launcher3)" = "§LP" ] && kill §LP"""

        /** 理由は [a-z_] だけに直す(シェルへ入れるため)。 */
        fun safeReason(reason: String): String =
            reason.lowercase().replace(Regex("[^a-z_]"), "_").take(40).ifEmpty { "unknown" }

        fun captureScript(reason: String): String = """
D=§(date +%Y%m%d-%H%M%S); O=$DIR/§D-${safeReason(reason)}; mkdir -p §O
logcat -d -b main,system,crash -t 4000 > §O/logcat.txt 2>&1
am stack list > §O/stack.txt 2>&1
dumpsys activity service com.android.systemui/.SystemUIService WMShell > §O/wmshell.txt 2>&1
screencap -p > §O/screen.png 2>/dev/null
for x in §(ls -1 $DIR | sort -r | tail -n +${KEEP + 1}); do rm -rf $DIR/§x; done
""".trim().replace('§', '$')

        fun script(reason: String, capture: Boolean, kill: Boolean): String? {
            if (!capture && !kill) return null
            val body = listOfNotNull(
                if (kill) "LP=§(pidof com.android.launcher3)".replace('§', '$') else null,
                if (capture) captureScript(reason) else null,
                if (kill) KILL.replace('§', '$') else null,
            ).joinToString("\n")
            return "(\n$body\n) >/dev/null 2>&1 &"
        }
    }

    private var lastCaptureMs: Long? = null
    private var lastKillMs: Long? = null

    fun capture(reason: String, recoverLauncher: Boolean = false) {
        if (!client.isAvailable()) return
        val now = clock.nowMs()
        val doCapture = lastCaptureMs?.let { now - it >= CAPTURE_INTERVAL_MS } ?: true
        val doKill = recoverLauncher && (lastKillMs?.let { now - it >= KILL_INTERVAL_MS } ?: true)
        val s = script(reason, doCapture, doKill) ?: return
        if (!client.send(s)) return
        if (doCapture) { lastCaptureMs = now; DiagLog.d("SelfCare", "diag saved reason=${safeReason(reason)}") }
        if (doKill) { lastKillMs = now; DiagLog.d("SelfCare", "launcher3 recovery kill sent") }
    }
}
