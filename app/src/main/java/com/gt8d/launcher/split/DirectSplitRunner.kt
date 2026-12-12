package com.gt8d.launcher.split

import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.config.SplitRatio
import com.gt8d.launcher.diag.DiagLog
import com.gt8d.launcher.selfcare.DiagCapture
import com.gt8d.launcher.time.Cancellable
import com.gt8d.launcher.time.Scheduler

/** NotRun だけ Vendor に回せる。Uncertain は S の解除・起動指示後で、画面遷移が続く可能性がある。 */
enum class DirectOutcome { Ok, Fail, NotRun, Uncertain }

/** 直接分割を R → S の順に試す。R の not_run では S に進み、fail と期限切れでは止まる。 */
class DirectSplitRunner(
    private val client: DirectSplitClient,
    private val scheduler: Scheduler,
    private val launchComponent: (String) -> String?,   // "パッケージ/クラス"(LAUNCHER の Activity)
    private val isInstalled: (String) -> Boolean,
    private val diag: DiagCapture? = null,
) {
    companion object {
        const val LATE_RESULT_WINDOW_MS = DirectSplitScript.RECENTS_DEADLINE_MS + DirectSplitScript.SWAP_DEADLINE_MS

        // シェルの not_run のうち、既に exitSplitScreen または am start を呼んだもの。
        private val SWAP_STARTED_REASONS = setOf(
            "exit_not_idle", "split_still_active", "start_right", "start_left",
            "targets_not_fullscreen", "idle_timeout_before_split", "task_unknown_to_shell",
        )
    }

    // SystemUI を落とした方式は、プロセスが生きている間は使わない(保存しない)
    private var recentsStopped = false
    private var swapStopped = false

    /** onDone は1回だけ(同期で呼ぶこともある)。取消後、期限内に届いた結果は onLate に渡す。 */
    fun run(
        left: String, right: String, ratio: SplitRatio,
        onLate: ((DirectSplitResult) -> Unit)? = null,
        onDone: (DirectOutcome) -> Unit,
    ): Cancellable {
        val lc = launchComponent(left)
        val rc = launchComponent(right)
        // R は LAUNCHER の入口が無い組を渡すと純正ランチャーが落ちる。本体(MAIN)は専用 Activity で開くので S。パネルホストは LAUNCHER の Activity が1つなので R
        val recentsOk = lc != null && rc != null && left != OwnPackages.MAIN && right != OwnPackages.MAIN &&
            isInstalled(DirectSplitScript.LAUNCHER3_PKG) && !recentsStopped
        var done = false
        var timer: Cancellable? = null
        var pendingId: String? = null
        var pendingRecents = recentsOk

        fun finish(o: DirectOutcome) {
            if (done) return
            done = true
            timer?.cancel()
            pendingId?.let(DirectSplitPending::cancel)
            onDone(o)
        }

        fun attempt(recents: Boolean) {
            fun next() { if (recents) attempt(false) else finish(DirectOutcome.NotRun) }
            if (!recents && swapStopped) { finish(DirectOutcome.NotRun); return }
            pendingRecents = recents
            val id = DirectSplitPending.register { r ->
                if (done) return@register
                timer?.cancel()
                stopIfSysuiRestarted(recents, r)
                when (r.outcome) {
                    DirectSplitOutcome.Ok -> finish(DirectOutcome.Ok)
                    DirectSplitOutcome.Fail -> {
                        // 記録(と launcher3 の回復)は裏のシェルに任せ、分割の流れは待たせない
                        diag?.capture(r.reason, recoverLauncher = r.reason == "launcher_stuck")
                        finish(DirectOutcome.Fail)
                    }
                    DirectSplitOutcome.NotRun -> {
                        if (!recents && r.reason in SWAP_STARTED_REASONS) finish(DirectOutcome.Uncertain)
                        else next()
                    }
                }
            }
            pendingId = id
            val script = if (recents) DirectSplitScript.buildRecents(left, right, ratio, id)
            else if (lc != null && rc != null) DirectSplitScript.build(lc, rc, ratio, id) else null
            if (script == null || !client.send(script)) {
                DirectSplitPending.cancel(id)
                next()
                return
            }
            timer = scheduler.schedule(if (recents) DirectSplitScript.RECENTS_DEADLINE_MS else DirectSplitScript.SWAP_DEADLINE_MS) {
                if (!done) diag?.capture("deadline")
                finish(DirectOutcome.Fail)
            }
        }

        attempt(recentsOk)
        return Cancellable {
            if (!done) {
                done = true
                timer?.cancel()
                pendingId?.let { id ->
                    if (onLate == null) {
                        DirectSplitPending.cancel(id)
                    } else {
                        DirectSplitPending.replace(id) { r ->
                            stopIfSysuiRestarted(pendingRecents, r)
                            onLate(r)
                        }
                        scheduler.schedule(LATE_RESULT_WINDOW_MS) { DirectSplitPending.cancel(id) }
                    }
                }
            }
        }
    }

    private fun stopIfSysuiRestarted(recents: Boolean, r: DirectSplitResult) {
        if (r.outcome == DirectSplitOutcome.Fail && r.reason.startsWith("sysui_restarted")) {
            if (recents) recentsStopped = true else swapStopped = true
            DiagLog.d("DirectSplit", "stopped method=${if (recents) "R" else "S"} reason=${r.reason}")
        }
    }
}
