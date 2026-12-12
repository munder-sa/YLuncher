package com.gt8d.launcher.panelhost

import android.app.Activity
import android.content.ComponentName
import android.os.Bundle
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PanelHostActivityTest {
    private val panel = ComponentName("com.gt8d.launcher", "com.gt8d.launcher.ui.panel.PanelActivity")

    @Test fun onCreate_startsPanelForResult() {
        val controller = Robolectric.buildActivity(PanelHostActivity::class.java).create()
        val started = shadowOf(controller.get()).nextStartedActivityForResult
        assertEquals(panel, started.intent.component)
        assertEquals(1, started.requestCode)
        assertEquals(0, started.intent.flags)
        controller.destroy()
    }

    @Test fun panelFinishedOk_hostFinishesOnNextResume() {
        val controller = Robolectric.buildActivity(PanelHostActivity::class.java).create().start().resume()
        val activity = controller.get()
        val started = shadowOf(activity).nextStartedActivityForResult
        controller.pause()
        shadowOf(activity).receiveResult(started.intent, Activity.RESULT_OK, null)
        controller.resume()
        assertTrue(activity.isFinishing)
        assertNull(shadowOf(activity).nextStartedActivityForResult)
        controller.pause().stop().destroy()
    }

    @Test fun panelKilled_hostRelaunchesPanelOnNextResume() {
        val controller = Robolectric.buildActivity(PanelHostActivity::class.java).create().start().resume()
        val activity = controller.get()
        val started = shadowOf(activity).nextStartedActivityForResult
        controller.pause()
        shadowOf(activity).receiveResult(started.intent, Activity.RESULT_CANCELED, null)
        controller.resume()
        assertFalse(activity.isFinishing)
        val relaunched = shadowOf(activity).nextStartedActivityForResult
        assertEquals(panel, relaunched.intent.component)
        assertEquals(started.requestCode, relaunched.requestCode)
        controller.pause().stop().destroy()
    }

    @Test fun relaunch_limitedToThree() {
        val controller = Robolectric.buildActivity(PanelHostActivity::class.java).create().start().resume()
        val activity = controller.get()
        repeat(4) { index ->
            val started = shadowOf(activity).nextStartedActivityForResult
            assertNotNull(started)
            assertEquals(panel, started.intent.component)
            controller.pause()
            shadowOf(activity).receiveResult(started.intent, Activity.RESULT_CANCELED, null)
            controller.resume()
            assertEquals(index == 3, activity.isFinishing)
        }
        assertNull(shadowOf(activity).nextStartedActivityForResult)
        controller.pause().stop().destroy()
    }

    @Test fun relaunch_countResetsAfterQuietWindow() {
        val controller = Robolectric.buildActivity(PanelHostActivity::class.java).create().start().resume()
        val activity = controller.get()
        repeat(6) {
            val started = shadowOf(activity).nextStartedActivityForResult
            assertNotNull(started)
            controller.pause()
            shadowOf(activity).receiveResult(started.intent, Activity.RESULT_CANCELED, null)
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(PanelHostActivity.RELAUNCH_WINDOW_MS + 1))
            controller.resume()
            assertFalse(activity.isFinishing)
        }
        controller.pause().stop().destroy()
    }

    @Test fun fourthRelaunch_withoutRecreation_blockedAtTenSeconds() {
        checkFourthRelaunch(recreate = false, elapsedMs = 10_000L, expectRelaunch = false)
    }

    @Test fun fourthRelaunch_afterRecreation_blockedAtTenSeconds() {
        checkFourthRelaunch(recreate = true, elapsedMs = 10_000L, expectRelaunch = false)
    }

    @Test fun fourthRelaunch_withoutRecreation_allowedAfterTenSeconds() {
        checkFourthRelaunch(recreate = false, elapsedMs = 10_001L, expectRelaunch = true)
    }

    @Test fun fourthRelaunch_afterRecreation_allowedAfterTenSeconds() {
        checkFourthRelaunch(recreate = true, elapsedMs = 10_001L, expectRelaunch = true)
    }

    private fun checkFourthRelaunch(recreate: Boolean, elapsedMs: Long, expectRelaunch: Boolean) {
        // 最後の再起動時刻が 0 に戻ると、端末の稼働時間だけで制限が解除される条件にする。
        ShadowSystemClock.advanceBy(Duration.ofMillis(10_001L))
        val controller = Robolectric.buildActivity(PanelHostActivity::class.java).create().start().resume()
        val activity = controller.get()

        fun cancelPanel() {
            val started = shadowOf(activity).nextStartedActivityForResult
            assertNotNull(started)
            assertEquals(panel, started.intent.component)
            assertEquals(1, started.requestCode)
            controller.pause()
            shadowOf(activity).receiveResult(started.intent, Activity.RESULT_CANCELED, null)
        }

        repeat(3) {
            cancelPanel()
            controller.resume()
            assertFalse(activity.isFinishing)
        }
        ShadowSystemClock.advanceBy(Duration.ofMillis(elapsedMs))
        cancelPanel()
        val next = if (recreate) {
            val saved = Bundle()
            controller.saveInstanceState(saved).stop().destroy()
            Robolectric.buildActivity(PanelHostActivity::class.java).create(saved).start()
        } else {
            controller
        }
        val host = next.get()
        assertNull(shadowOf(host).nextStartedActivityForResult)
        next.resume()
        try {
            assertEquals(!expectRelaunch, host.isFinishing)
            if (expectRelaunch) {
                val relaunched = shadowOf(host).nextStartedActivityForResult
                assertNotNull(relaunched)
                assertEquals(panel, relaunched.intent.component)
                assertEquals(1, relaunched.requestCode)
            }
            assertNull(shadowOf(host).nextStartedActivityForResult)
        } finally {
            next.pause().stop().destroy()
        }
    }
}
