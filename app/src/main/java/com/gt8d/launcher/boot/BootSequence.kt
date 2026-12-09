package com.gt8d.launcher.boot

import com.gt8d.launcher.time.Cancellable
import com.gt8d.launcher.time.Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BootPhase { Idle, Countdown, Opening, Done, StayedHome }

class BootSequence(
    private val scheduler: Scheduler,
    private val safetyActive: () -> Boolean,
    private val openLast: () -> Unit,
    private val splitAppeared: () -> Boolean,
    private val goHome: (timedOut: Boolean) -> Unit,
    private val record: (String) -> Unit,
    private val stayedHomeThisBoot: () -> Boolean,
    private val rememberStayHome: () -> Unit,
) {
    companion object {
        const val COUNTDOWN_MS = 3000L
        const val BOOT_LIMIT_MS = 13000L
        const val POLL_MS = 200L
    }

    private val _phase = MutableStateFlow(BootPhase.Idle)
    val phase: StateFlow<BootPhase> = _phase.asStateFlow()

    private val _secondsLeft = MutableStateFlow(3)
    val secondsLeft: StateFlow<Int> = _secondsLeft.asStateFlow()

    private val activeTimers = mutableListOf<Cancellable>()
    private var limitTimer: Cancellable? = null
    private var cancelledDuringOpening = false
    private var goHomeCalled = false

    fun start() {
        if (_phase.value != BootPhase.Idle) return
        if (safetyActive()) {
            record("boot_skipped_safety")
            _phase.value = BootPhase.StayedHome
            return
        }
        if (stayedHomeThisBoot()) {
            _phase.value = BootPhase.StayedHome
            return
        }
        _phase.value = BootPhase.Countdown
        _secondsLeft.value = 3
        limitTimer = scheduler.schedule(BOOT_LIMIT_MS) { onTimeout() }

        activeTimers.add(
            scheduler.schedule(1000L) {
                if (_phase.value == BootPhase.Countdown) {
                    _secondsLeft.value = 2
                }
            },
        )
        activeTimers.add(
            scheduler.schedule(2000L) {
                if (_phase.value == BootPhase.Countdown) {
                    _secondsLeft.value = 1
                }
            },
        )
        activeTimers.add(
            scheduler.schedule(COUNTDOWN_MS) {
                if (_phase.value == BootPhase.Countdown) {
                    performOpen()
                }
            },
        )
    }

    fun openNow() {
        if (_phase.value != BootPhase.Countdown) return
        cancelTimers()
        performOpen()
    }

    fun stayHome() {
        when (_phase.value) {
            BootPhase.Countdown -> {
                cancelAllTimers()
                rememberStayHome()
                record("boot_stay_home")
                _phase.value = BootPhase.StayedHome
            }
            BootPhase.Opening -> {
                if (!cancelledDuringOpening) {
                    cancelledDuringOpening = true
                    rememberStayHome()
                    record("boot_cancel")
                }
            }
            else -> Unit
        }
    }

    private fun performOpen() {
        cancelTimers()
        _phase.value = BootPhase.Opening
        openLast()

        fun schedulePoll() {
            val timer = scheduler.schedule(POLL_MS) {
                if (_phase.value != BootPhase.Opening) return@schedule
                if (splitAppeared()) {
                    onSplitAppeared()
                } else {
                    schedulePoll()
                }
            }
            activeTimers.add(timer)
        }

        schedulePoll()

    }

    private fun onSplitAppeared() {
        cancelAllTimers()
        if (cancelledDuringOpening) {
            callGoHomeOnce(timedOut = false)
            _phase.value = BootPhase.StayedHome
        } else {
            _phase.value = BootPhase.Done
        }
    }

    private fun onTimeout() {
        if (_phase.value == BootPhase.Done || _phase.value == BootPhase.StayedHome) return
        cancelAllTimers()
        val timedOut = !cancelledDuringOpening
        if (timedOut) record("boot_timeout")
        callGoHomeOnce(timedOut)
        _phase.value = if (cancelledDuringOpening) BootPhase.StayedHome else BootPhase.Done
    }

    private fun callGoHomeOnce(timedOut: Boolean) {
        if (!goHomeCalled) {
            goHomeCalled = true
            goHome(timedOut)
        }
    }

    private fun cancelTimers() {
        activeTimers.forEach { it.cancel() }
        activeTimers.clear()
    }

    private fun cancelAllTimers() {
        cancelTimers()
        limitTimer?.cancel()
        limitTimer = null
    }
}
