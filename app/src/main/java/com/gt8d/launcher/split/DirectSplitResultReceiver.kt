package com.gt8d.launcher.split

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gt8d.launcher.diag.DiagLog
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class DirectSplitOutcome(val wire: String) { Ok("ok"), NotRun("not_run"), Fail("fail") }

data class DirectSplitResult(val outcome: DirectSplitOutcome, val reason: String, val leftWidth: Int)

/** 保留中の要求 ID → 受け取り先。ID は UUID なのでプロセスをまたいでも重ならない。 */
object DirectSplitPending {
    private val pending = ConcurrentHashMap<String, (DirectSplitResult) -> Unit>()

    fun register(onResult: (DirectSplitResult) -> Unit): String =
        UUID.randomUUID().toString().also { pending[it] = onResult }

    fun cancel(id: String) { pending.remove(id) }

    /** 保留中の ID の受け取り先を差し替える(取消後の遅着の結果を別の受け取り先へ回す)。 */
    fun replace(id: String, onResult: (DirectSplitResult) -> Unit) { pending.computeIfPresent(id) { _, _ -> onResult } }

    /** 保留中の ID と一致したときだけ、1回だけ渡す。 */
    fun deliver(id: String, result: DirectSplitResult): Boolean {
        val cb = pending.remove(id) ?: return false
        cb(result)
        return true
    }
}

class DirectSplitResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val outcome = DirectSplitOutcome.values().firstOrNull { it.wire == intent.getStringExtra("result") } ?: return
        val result = DirectSplitResult(outcome, intent.getStringExtra("reason") ?: "", intent.getIntExtra("left", -1))
        val matched = DirectSplitPending.deliver(id, result)
        DiagLog.d("DirectSplit", "result id=$id result=${outcome.wire} reason=${result.reason} left=${result.leftWidth} matched=$matched")
    }
}
