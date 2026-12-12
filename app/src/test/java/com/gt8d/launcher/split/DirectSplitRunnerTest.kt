package com.gt8d.launcher.split

import com.gt8d.launcher.config.SplitRatio
import com.gt8d.launcher.time.FakeScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectSplitRunnerTest {
    private class FakeClient(var sendOk: Boolean = true) : DirectSplitClient {
        val scripts = mutableListOf<String>()
        override fun isAvailable() = true
        override fun send(script: String): Boolean { scripts.add(script); return sendOk }
        fun lastId() = Regex("--es id (\\S+)").find(scripts.last())!!.groupValues[1]
    }

    private val sched = FakeScheduler()
    private val client = FakeClient()
    private val diagClient = FakeClient()
    private val diag = com.gt8d.launcher.selfcare.DiagCapture(diagClient, sched)
    private val done = mutableListOf<DirectOutcome>()
    private var installed = setOf(DirectSplitScript.LAUNCHER3_PKG)
    private var components: (String) -> String? = { "$it/.Main" }

    private fun runner() = DirectSplitRunner(client, sched, { components(it) }, { it in installed }, diag)
    private fun start(left: String = "com.a", right: String = "com.b") =
        runner().run(left, right, SplitRatio.R5_5) { done.add(it) }

    private fun reply(outcome: DirectSplitOutcome) =
        DirectSplitPending.deliver(client.lastId(), DirectSplitResult(outcome, "x", 960))

    private fun isRecents(script: String) = script.contains("RecentsActivity")

    @Test fun r_ok_is_success_and_runs_once() {
        start()
        assertEquals(1, client.scripts.size)
        assertTrue(isRecents(client.scripts[0]))
        reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(DirectOutcome.Ok), done)
        sched.advanceBy(60_000)
        assertEquals(1, client.scripts.size)
    }

    @Test fun r_not_run_goes_to_s_then_vendor() {
        start()
        reply(DirectSplitOutcome.NotRun)
        assertEquals(2, client.scripts.size)
        assertTrue(!isRecents(client.scripts[1]) && client.scripts[1].contains("switchSplitPosition"))
        assertTrue(done.isEmpty())
        reply(DirectSplitOutcome.NotRun)
        assertEquals(listOf(DirectOutcome.NotRun), done)
        assertEquals(2, client.scripts.size)
    }

    @Test fun s_ok_after_r_not_run_is_success() {
        start()
        reply(DirectSplitOutcome.NotRun)
        reply(DirectSplitOutcome.Ok)
        assertEquals(listOf(DirectOutcome.Ok), done)
    }

    @Test fun onlySwapNotRunAfterCommand_isUncertainAndFinishesOnce() {
        val reasons = listOf(
            "exit_not_idle", "split_still_active", "start_right", "start_left",
            "targets_not_fullscreen", "idle_timeout_before_split", "task_unknown_to_shell",
        )
        val runner = runner()
        for ((index, reason) in reasons.withIndex()) {
            val result = DirectSplitResult(DirectSplitOutcome.NotRun, reason, 0)
            runner.run("com.a", "com.b", SplitRatio.R5_5) { done.add(it) }
            assertTrue(isRecents(client.scripts.last()))
            // 同じ理由でも R の not_run は従来どおり S に進む。
            assertTrue(DirectSplitPending.deliver(client.lastId(), result))
            assertEquals(index, done.size)
            assertTrue(client.scripts.last().contains("switchSplitPosition"))
            assertTrue(DirectSplitPending.deliver(client.lastId(), result))
            assertEquals(reason, DirectOutcome.Uncertain, done.last())
            assertEquals(false, DirectSplitPending.deliver(client.lastId(), result))
            sched.advanceBy(60_000)
            assertEquals(index + 1, done.size)
            assertEquals(2 * (index + 1), client.scripts.size)
            assertTrue(diagClient.scripts.isEmpty())
        }
    }

    @Test fun swapWithoutExitTask_keepsNotRunButStartCommandIsUncertain() {
        installed = emptySet()
        for (reason in listOf("exit_not_idle_no_task", "split_still_active_no_task", "start_right")) {
            start()
            assertTrue(client.scripts.last().contains("switchSplitPosition"))
            assertTrue(DirectSplitPending.deliver(client.lastId(), DirectSplitResult(DirectSplitOutcome.NotRun, reason, 0)))
        }
        assertEquals(listOf(DirectOutcome.NotRun, DirectOutcome.NotRun, DirectOutcome.Uncertain), done)
        assertEquals(3, client.scripts.size)
    }

    @Test fun swapFailWithSameReason_staysConfirmedFailure() {
        installed = emptySet()
        start()
        assertTrue(DirectSplitPending.deliver(client.lastId(), DirectSplitResult(DirectSplitOutcome.Fail, "start_left", 0)))
        assertEquals(listOf(DirectOutcome.Fail), done)
        assertEquals(1, diagClient.scripts.size)
    }

    @Test fun fail_never_starts_another_method() {
        start()
        reply(DirectSplitOutcome.Fail)
        assertEquals(listOf(DirectOutcome.Fail), done)
        assertEquals(1, client.scripts.size)
        sched.advanceBy(60_000)
        assertEquals(1, client.scripts.size)
        assertEquals(1, done.size)
    }

    @Test fun s_fail_does_not_go_to_vendor() {
        start()
        reply(DirectSplitOutcome.NotRun)
        reply(DirectSplitOutcome.Fail)
        assertEquals(listOf(DirectOutcome.Fail), done)
    }

    @Test fun r_deadline_25s_is_fail_and_late_result_ignored() {
        start()
        val id = client.lastId()
        sched.advanceBy(24_999)
        assertTrue(done.isEmpty())
        sched.advanceBy(1)
        assertEquals(listOf(DirectOutcome.Fail), done)
        assertEquals(false, DirectSplitPending.deliver(id, DirectSplitResult(DirectSplitOutcome.Ok, "x", 960)))
        assertEquals(1, client.scripts.size)
    }

    @Test fun s_deadline_is_15s_from_its_own_send() {
        start()
        sched.advanceBy(5_000)
        reply(DirectSplitOutcome.NotRun)
        sched.advanceBy(14_999)
        assertTrue(done.isEmpty())
        sched.advanceBy(1)
        assertEquals(listOf(DirectOutcome.Fail), done)
    }

    @Test fun cancel_drops_result_and_timer() {
        val handle = start()
        val id = client.lastId()
        handle.cancel()
        assertEquals(false, DirectSplitPending.deliver(id, DirectSplitResult(DirectSplitOutcome.Ok, "x", 960)))
        sched.advanceBy(60_000)
        assertTrue(done.isEmpty())
    }

    @Test fun cancel_withLateReceiver_expiresPendingIdAt40Seconds() {
        val handle = runner().run("com.a", "com.b", SplitRatio.R5_5,
            onLate = { throw AssertionError("expired result") }) { done.add(it) }
        val id = client.lastId()
        sched.advanceBy(5000)
        handle.cancel()
        sched.advanceBy(40_000)
        assertEquals(false, DirectSplitPending.deliver(id, DirectSplitResult(DirectSplitOutcome.Ok, "x", 960)))
        assertTrue(done.isEmpty())
        assertTrue(diagClient.scripts.isEmpty())
    }

    @Test fun lateSysuiRestart_stopsOnlyCancelledMethodBeforeCallingOnLate() {
        val failure = DirectSplitResult(DirectSplitOutcome.Fail, "sysui_restarted_after_cancel", 0)
        for (cancelRecents in listOf(true, false)) {
            val r = runner()
            val late = mutableListOf<DirectSplitResult>()
            val next = mutableListOf<DirectOutcome>()
            val handle = r.run("com.a", "com.b", SplitRatio.R5_5, onLate = {
                late.add(it)
                r.run("com.a", "com.b", SplitRatio.R5_5) { outcome -> next.add(outcome) }
            }) { done.add(it) }
            if (!cancelRecents) reply(DirectSplitOutcome.NotRun)
            assertEquals(cancelRecents, isRecents(client.scripts.last()))
            val id = client.lastId()
            val sent = client.scripts.size
            sched.advanceBy(1000)
            handle.cancel()
            sched.advanceBy(39_999)
            assertTrue(DirectSplitPending.deliver(id, failure))
            assertEquals(false, DirectSplitPending.deliver(id, failure))
            assertEquals(listOf(failure), late)
            assertEquals(sent + 1, client.scripts.size)
            assertEquals(!cancelRecents, isRecents(client.scripts.last()))
            if (cancelRecents) {
                reply(DirectSplitOutcome.Ok)
                assertEquals(listOf(DirectOutcome.Ok), next)
            } else {
                reply(DirectSplitOutcome.NotRun)
                assertEquals(listOf(DirectOutcome.NotRun), next)
            }
            assertTrue(done.isEmpty())
            assertTrue(diagClient.scripts.isEmpty())
        }
    }

    @Test fun no_launcher_component_is_not_run_without_sending() {
        components = { if (it == "com.a") null else "$it/.Main" }
        start()
        assertEquals(0, client.scripts.size)
        assertEquals(listOf(DirectOutcome.NotRun), done)
    }

    @Test fun main_package_and_missing_launcher3_use_s_but_panel_host_uses_r() {
        start(left = "com.gt8d.launcher")
        assertTrue(!isRecents(client.scripts.last()))
        client.scripts.clear()
        start(left = "com.gt8d.launcher.panel")
        assertTrue(isRecents(client.scripts.last()))
        client.scripts.clear()
        installed = emptySet()
        start()
        assertTrue(!isRecents(client.scripts.last()))
    }

    private fun failSysui() = DirectSplitPending.deliver(client.lastId(), DirectSplitResult(DirectSplitOutcome.Fail, "sysui_restarted", 0))

    @Test fun sysui_restarted_stops_r_then_s_then_not_run() {
        val r = runner()
        r.run("com.a", "com.b", SplitRatio.R5_5) { done.add(it) }
        assertTrue(isRecents(client.scripts.last()))
        failSysui()
        assertEquals(listOf(DirectOutcome.Fail), done)
        // 次の依頼は R を飛ばして S から
        r.run("com.a", "com.b", SplitRatio.R5_5) { done.add(it) }
        assertEquals(2, client.scripts.size)
        assertTrue(!isRecents(client.scripts.last()))
        failSysui()
        // R も S も止まった: 何も送らず NotRun(Vendor へ)
        r.run("com.a", "com.b", SplitRatio.R5_5) { done.add(it) }
        assertEquals(2, client.scripts.size)
        assertEquals(listOf(DirectOutcome.Fail, DirectOutcome.Fail, DirectOutcome.NotRun), done)
    }

    @Test fun other_fail_reason_does_not_stop_method() {
        val r = runner()
        r.run("com.a", "com.b", SplitRatio.R5_5) { done.add(it) }
        DirectSplitPending.deliver(client.lastId(), DirectSplitResult(DirectSplitOutcome.Fail, "recents_timeout", 0))
        r.run("com.a", "com.b", SplitRatio.R5_5) { done.add(it) }
        assertTrue(isRecents(client.scripts.last()))
    }

    @Test fun fail_records_diag_with_reason_and_launcher_stuck_also_kills() {
        start()
        DirectSplitPending.deliver(client.lastId(), DirectSplitResult(DirectSplitOutcome.Fail, "recents_timeout", 0))
        assertEquals(1, diagClient.scripts.size)
        assertTrue(diagClient.scripts[0].contains("-recents_timeout") && !diagClient.scripts[0].contains("kill"))
        sched.advanceBy(60_000)
        start()
        DirectSplitPending.deliver(client.lastId(), DirectSplitResult(DirectSplitOutcome.Fail, "launcher_stuck", 0))
        assertEquals(2, diagClient.scripts.size)
        assertTrue(diagClient.scripts[1].contains("-launcher_stuck") &&
            diagClient.scripts[1].contains("[ -n \"\$LP\" ] && [ \"\$(pidof com.android.launcher3)\" = \"\$LP\" ] && kill \$LP"))
        assertEquals(listOf(DirectOutcome.Fail, DirectOutcome.Fail), done)
    }

    @Test fun deadline_records_diag_and_ok_or_not_run_do_not() {
        start()
        sched.advanceBy(25_000)
        assertEquals(listOf(DirectOutcome.Fail), done)
        assertEquals(1, diagClient.scripts.size)
        assertTrue(diagClient.scripts[0].contains("-deadline"))
        sched.advanceBy(60_000)
        start(); reply(DirectSplitOutcome.Ok)
        start(); reply(DirectSplitOutcome.NotRun); reply(DirectSplitOutcome.NotRun)
        assertEquals(1, diagClient.scripts.size)
    }

    @Test fun send_failure_is_not_run() {
        client.sendOk = false
        start()
        assertEquals(2, client.scripts.size)
        assertEquals(listOf(DirectOutcome.NotRun), done)
    }
}
