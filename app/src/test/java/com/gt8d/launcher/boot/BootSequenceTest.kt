package com.gt8d.launcher.boot

import com.gt8d.launcher.time.FakeScheduler
import org.junit.Assert.assertEquals
import org.junit.Test

class BootSequenceTest {

    @Test
    fun timeout_withoutCancel_requestsHomeOnce() {
        val env = TestEnv()
        env.boot.start()
        env.boot.openNow()
        env.scheduler.advanceBy(13000L)
        assertEquals(1, env.homed)
        assertEquals(listOf("boot_timeout"), env.records)
        assertEquals(BootPhase.Done, env.boot.phase.value)
        env.scheduler.advanceBy(20000L)
        assertEquals(1, env.homed)
        assertEquals(listOf("boot_timeout"), env.records)
        assertEquals(1, env.opened)
    }

    @Test
    fun countdown_timeoutAt13000FromStart() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(3000L)
        assertEquals(1, env.opened)
        env.scheduler.advanceBy(9999L)
        assertEquals(BootPhase.Opening, env.boot.phase.value)
        env.scheduler.advanceBy(1L)
        assertEquals(BootPhase.Done, env.boot.phase.value)
        assertEquals(1, env.homed)
    }

    @Test
    fun openNow_doesNotResetStartDeadline() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(500L)
        env.boot.openNow()
        env.scheduler.advanceBy(12499L)
        assertEquals(BootPhase.Opening, env.boot.phase.value)
        env.scheduler.advanceBy(1L)
        assertEquals(BootPhase.Done, env.boot.phase.value)
    }

    @Test
    fun cancelDuringOpening_usesOriginalDeadline() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(3000L)
        env.boot.stayHome()
        env.scheduler.advanceBy(9999L)
        assertEquals(0, env.homed)
        env.scheduler.advanceBy(1L)
        assertEquals(1, env.homed)
        assertEquals(BootPhase.StayedHome, env.boot.phase.value)
        assertEquals(listOf("boot_cancel"), env.records)
    }

    @Test
    fun timeout_passesTimedOutToGoHomeOnlyWhenOpeningWasNotCancelled() {
        for (cancelDuringOpening in listOf(false, true)) {
            val scheduler = FakeScheduler()
            val homeTimeouts = mutableListOf<Boolean>()
            val boot = BootSequence(
                scheduler = scheduler,
                safetyActive = { false },
                openLast = {},
                splitAppeared = { false },
                goHome = { homeTimeouts.add(it) },
                record = {},
                stayedHomeThisBoot = { false },
                rememberStayHome = {},
            )
            boot.start()
            boot.openNow()
            if (cancelDuringOpening) boot.stayHome()
            scheduler.advanceBy(BootSequence.BOOT_LIMIT_MS)
            assertEquals(listOf(!cancelDuringOpening), homeTimeouts)
        }
    }

    private class TestEnv(
        var safety: Boolean = false,
        var appeared: Boolean = false,
    ) {
        val scheduler = FakeScheduler()
        var opened = 0
        var homed = 0
        var stayHomeWrites = 0
        val records = mutableListOf<String>()

        val boot = BootSequence(
            scheduler = scheduler,
            safetyActive = { safety },
            openLast = { opened++ },
            splitAppeared = { appeared },
            goHome = { homed++ },
            record = { records.add(it) },
            stayedHomeThisBoot = { stayHomeWrites > 0 },
            rememberStayHome = { stayHomeWrites++ },
        )
    }

    @Test
    fun countdown_opensAfter3000() {
        val env = TestEnv()
        env.boot.start()
        assertEquals(3, env.boot.secondsLeft.value)

        env.scheduler.advanceBy(1000L)
        assertEquals(2, env.boot.secondsLeft.value)

        env.scheduler.advanceBy(1000L)
        assertEquals(1, env.boot.secondsLeft.value)

        env.scheduler.advanceBy(999L)
        assertEquals(0, env.opened)

        env.scheduler.advanceBy(1L)
        assertEquals(1, env.opened)
        assertEquals(BootPhase.Opening, env.boot.phase.value)
    }

    @Test
    fun openNow_opensImmediately() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(500L)

        env.boot.openNow()
        assertEquals(1, env.opened)
        assertEquals(BootPhase.Opening, env.boot.phase.value)

        env.scheduler.advanceBy(5000L)
        assertEquals(1, env.opened)
    }

    @Test
    fun stayHomeDuringCountdown_neverOpens() {
        val env = TestEnv()
        env.boot.stayHome()
        assertEquals(0, env.stayHomeWrites)
        env.boot.start()
        env.scheduler.advanceBy(1000L)

        env.boot.stayHome()
        env.boot.stayHome()
        assertEquals(1, env.stayHomeWrites)
        env.scheduler.advanceBy(20000L)

        assertEquals(0, env.opened)
        assertEquals(0, env.homed)
        assertEquals(BootPhase.StayedHome, env.boot.phase.value)
        assertEquals(listOf("boot_stay_home"), env.records)
    }

    @Test
    fun stayHomeAfterOpen_goesHomeWhenSplitAppears() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(3000L)

        env.boot.stayHome()
        env.boot.stayHome()
        assertEquals(1, env.stayHomeWrites)
        env.scheduler.advanceBy(1000L)
        assertEquals(0, env.homed)

        env.appeared = true
        env.scheduler.advanceBy(200L)
        assertEquals(1, env.homed)
        assertEquals(BootPhase.StayedHome, env.boot.phase.value)
        assertEquals(listOf("boot_cancel"), env.records)

        env.scheduler.advanceBy(20000L)
        assertEquals(1, env.homed)
    }

    @Test
    fun stayHomeAfterOpen_goesHomeAt13000() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(3000L)

        env.boot.stayHome()
        env.scheduler.advanceBy(9999L)
        assertEquals(0, env.homed)

        env.scheduler.advanceBy(1L)
        assertEquals(1, env.homed)
        assertEquals(BootPhase.StayedHome, env.boot.phase.value)
        assertEquals(listOf("boot_cancel"), env.records)
    }

    @Test
    fun bootTimeout_recordsAndStops_withoutFailureCount() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(3000L)

        env.scheduler.advanceBy(9999L)
        assertEquals(emptyList<String>(), env.records)
        assertEquals(BootPhase.Opening, env.boot.phase.value)

        env.scheduler.advanceBy(1L)
        assertEquals(listOf("boot_timeout"), env.records)
        assertEquals(BootPhase.Done, env.boot.phase.value)
        assertEquals(1, env.homed)
        env.boot.stayHome()
        assertEquals(0, env.stayHomeWrites)
    }

    @Test
    fun splitAppears_done() {
        val env = TestEnv()
        env.boot.start()
        env.scheduler.advanceBy(3000L)

        env.appeared = true
        env.scheduler.advanceBy(200L)

        assertEquals(BootPhase.Done, env.boot.phase.value)
        assertEquals(emptyList<String>(), env.records)
        assertEquals(0, env.homed)
    }

    @Test
    fun safetyActive_doesNothing() {
        val env = TestEnv(safety = true)
        env.boot.start()
        env.scheduler.advanceBy(20000L)

        assertEquals(0, env.opened)
        assertEquals(BootPhase.StayedHome, env.boot.phase.value)
        assertEquals(listOf("boot_skipped_safety"), env.records)
        env.boot.stayHome()
        assertEquals(0, env.stayHomeWrites)
    }

    @Test
    fun start_twice_opensOnce() {
        val env = TestEnv()
        env.boot.start()
        env.boot.start()
        env.scheduler.advanceBy(3000L)

        assertEquals(1, env.opened)
    }
}
