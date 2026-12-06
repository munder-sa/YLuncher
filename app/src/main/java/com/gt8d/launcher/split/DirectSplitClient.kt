package com.gt8d.launcher.split

import android.content.Context
import android.content.Intent
import com.gt8d.launcher.diag.DiagLog

/** system シェルへシェル文字列を送る口。将来の常駐補助プロセスも、これを実装して差し替える。 */
interface DirectSplitClient {
    fun isAvailable(): Boolean
    fun send(script: String): Boolean
}

class BroadcastDirectSplitClient(private val context: Context) : DirectSplitClient {
    companion object {
        const val CAR_PKG = "com.carsyso.main"
        const val ACTION_EXECUTE_SH = "com.suding.main.ACTION_EXECUTE_SH"
        const val EXTRA_CMD = "cmd"
    }

    @Suppress("DEPRECATION")
    override fun isAvailable(): Boolean = try {
        context.packageManager.getPackageInfo(CAR_PKG, 0)
        true
    } catch (e: Exception) {
        false
    }

    override fun send(script: String): Boolean = try {
        context.sendBroadcast(Intent(ACTION_EXECUTE_SH).setPackage(CAR_PKG).putExtra(EXTRA_CMD, script))
        true
    } catch (e: Exception) {
        DiagLog.d("DirectSplit", "send failed: ${e.javaClass.simpleName}")
        false
    }
}
