package com.gt8d.launcher.split

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DirectSplitResultReceiverTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun send(id: String?, result: String?, left: Int? = 768) {
        val i = Intent()
        id?.let { i.putExtra("id", it) }
        result?.let { i.putExtra("result", it) }
        i.putExtra("reason", "done")
        left?.let { i.putExtra("left", it) }
        DirectSplitResultReceiver().onReceive(ctx, i)
    }

    @Test fun matching_id_is_delivered_once() {
        var got: DirectSplitResult? = null
        var count = 0
        val id = DirectSplitPending.register { got = it; count++ }
        send(id, "ok")
        send(id, "ok")
        assertEquals(DirectSplitResult(DirectSplitOutcome.Ok, "done", 768), got)
        assertEquals(1, count)
    }

    @Test fun unknown_id_is_ignored() {
        var got: DirectSplitResult? = null
        val id = DirectSplitPending.register { got = it }
        send("other", "ok")
        assertNull(got)
        DirectSplitPending.cancel(id)
    }

    @Test fun malformed_is_ignored_and_stays_pending() {
        var got: DirectSplitResult? = null
        val id = DirectSplitPending.register { got = it }
        send(null, "ok")
        send(id, null)
        send(id, "bogus")
        assertNull(got)
        send(id, "not_run", left = null)
        assertEquals(DirectSplitResult(DirectSplitOutcome.NotRun, "done", -1), got)
    }

    @Test fun ids_are_unique() {
        val a = DirectSplitPending.register { }
        val b = DirectSplitPending.register { }
        assert(a != b)
        DirectSplitPending.cancel(a); DirectSplitPending.cancel(b)
    }
}
