package com.gt8d.launcher.split

import com.gt8d.launcher.config.SplitRatio

/**
 * 直接分割(WMShell splitscreen)を system シェルで行う文字列を作る。純粋関数。
 * 方式: 逆向きの幅 RV で右のアプリを左に作り、switchSplitPosition を1回だけ行って入れ替える。
 * (タッチでの仕切り補正は実機で SystemUI が落ちたため使わない)
 */
object DirectSplitScript {
    const val SCREEN_W = 1920            // GT8D の画面幅(実測)
    const val SCREEN_H = 954             // GT8D の画面高さ(実測。全画面の bounds 判定に使う)
    const val DIVIDER_W = 15             // 仕切りの幅(実測)。RV = 画面幅 - 仕切りの幅 - T
    const val DIVIDER_FRAME_OFFSET = 28  // 実測: 仕切りの窓の frame 左端 = 左の幅 - 28
    const val RESULT_RECEIVER = "com.gt8d.launcher/.split.DirectSplitResultReceiver"

    private val SAFE_COMPONENT = Regex("[A-Za-z0-9._\$/]+")
    private val SAFE_ID = Regex("[A-Za-z0-9-]+")

    private fun parts(ratio: SplitRatio): Pair<Int, Int> {
        val (l, r) = ratio.vendorValue.split(":").map { it.toInt() }
        return l to r
    }

    /** 最終的な左の幅(px)。 */
    fun targetLeftWidth(ratio: SplitRatio): Int {
        val (l, r) = parts(ratio)
        return SCREEN_W * l / (l + r)
    }

    /** 入れ替え前の左の幅 RV(右のアプリを左に作る)。 */
    fun reverseLeftWidth(ratio: SplitRatio): Int = SCREEN_W - DIVIDER_W - targetLeftWidth(ratio)

    /** 入れ替え前に設定する persist.splitscreen.percent。合計 1920 にするとメーカーの式で位置がちょうど RV になる。 */
    fun reversePercent(ratio: SplitRatio): String {
        val rv = reverseLeftWidth(ratio)
        return "$rv:${SCREEN_W - rv}"
    }

    /** left/right は "パッケージ/クラス"。許可外の文字があれば null(シェル注入よけ)。 */
    fun build(left: String, right: String, ratio: SplitRatio, requestId: String): String? {
        if (!SAFE_ID.matches(requestId)) return null
        for (c in listOf(left, right)) {
            if (!SAFE_COMPONENT.matches(c) || c.count { it == '/' } != 1) return null
            if (c.startsWith("/") || c.endsWith("/")) return null
        }
        val t = targetLeftWidth(ratio)
        // シェルの '$' は '§' で書いて最後に戻す(Kotlin の文字列補間とぶつけないため)
        return TEMPLATE
            .replace("{RECV}", RESULT_RECEIVER)
            .replace("{ID}", requestId)
            .replace("{LC}", left).replace("{RC}", right)
            .replace("{LP}", left.substringBefore('/')).replace("{RP}", right.substringBefore('/'))
            .replace("{FULL}", "\\[0,0\\]\\[$SCREEN_W,$SCREEN_H\\]")
            .replace("{T}", t.toString())
            .replace("{D}", (t - DIVIDER_FRAME_OFFSET).toString())
            .replace("{RV}", reverseLeftWidth(ratio).toString())
            .replace("{RVP}", reversePercent(ratio))
            .replace("{ORIG}", ratio.vendorValue)
            .replace('§', '$')
            .trim()
    }

    private val TEMPLATE = """
ws(){ dumpsys activity service com.android.systemui/.SystemUIService WMShell "§@"; }
rep(){ setprop persist.splitscreen.percent "{ORIG}"; am broadcast -n {RECV} --es id {ID} --es result "§1" --es reason "§2" --ei left "§3" >/dev/null 2>&1; }
row(){ am stack list | grep -E "taskId=[0-9]+: §1/" | head -1; }
tid(){ row "§1" | sed -E 's/.*taskId=([0-9]+).*/\1/'; }
full(){ row "§1" | grep -q "bounds={FULL}"; }
dv(){ dumpsys input | grep -E "StageCoordinatorSplitDivider\}, id=[0-9]+, displayId=0" | head -1 | sed -E 's/.*frame=\[([0-9]+),.*/\1/'; }
lw(){ am stack list | grep -E "taskId=.*visible=true" | grep -E "bounds=\[0,0\]" | grep -vE "1920,954\]" | head -1 | sed -E 's/.*bounds=\[0,0\]\[([0-9]+),.*/\1/'; }
lpk(){ am stack list | grep -E "taskId=.*visible=true" | grep -E "bounds=\[0,0\]" | grep -vE "1920,954\]" | head -1 | sed -E 's/.*: ([^/]+)\/.*/\1/'; }
idle(){ id_d=§(ws | grep -A1 -E "Pending Transitions:|Ready-during-sync Transitions:|Track #"); [ "§(echo "§id_d" | grep -c ' none§')" -ge 2 ] || return 1; echo "§id_d" | grep "active=" | grep -vq "active=null" && return 1; [ "§(dumpsys SurfaceFlinger --list | grep -c ScreenshotUtils)" = "0" ]; }
waitidle(){ wi_n=0; wi_ok=0; while [ §wi_n -lt 60 ]; do if idle; then wi_ok=§((wi_ok+1)); [ §wi_ok -ge 2 ] && return 0; else wi_ok=0; fi; sleep 0.1; wi_n=§((wi_n+1)); done; return 1; }
P0=§(pidof com.android.systemui)
for ex_t in §(am stack list | grep -E "taskId=.*visible=true" | grep -v "{FULL}" | sed -E 's/.*taskId=([0-9]+).*/\1/' | head -1); do ws splitscreen exitSplitScreen §ex_t >/dev/null 2>&1; waitidle || { rep not_run exit_not_idle 0; exit 0; }; sleep 0.5; done
setprop persist.splitscreen.percent "{RVP}"
out=§(am start -n {RC} 2>&1); case "§out" in *Error*|*Exception*) rep not_run start_right 0; exit 0;; esac
out=§(am start -n {LC} 2>&1); case "§out" in *Error*|*Exception*) rep not_run start_left 0; exit 0;; esac
R=""; fl_n=0
while [ §fl_n -lt 40 ]; do R=§(tid {RP}); if [ -n "§R" ] && full {RP} && full {LP}; then break; fi; R=""; sleep 0.1; fl_n=§((fl_n+1)); done
[ -z "§R" ] && { rep not_run targets_not_fullscreen 0; exit 0; }
ws splitscreen moveToSideStage §R 0 >/dev/null 2>&1
w=""; lw_n=0
while [ §lw_n -lt 40 ]; do w=§(lw); [ "§w" = "{RV}" ] && break; sleep 0.1; lw_n=§((lw_n+1)); done
[ "§w" = "{RV}" ] || { rep fail left_width_timeout "§{w:-0}"; exit 0; }
waitidle || { rep fail idle_timeout_enter "§(lw)"; exit 0; }
[ "§(pidof com.android.systemui)" = "§P0" ] || { rep fail sysui_restarted_before_switch 0; exit 0; }
ts=§(date '+%m-%d %H:%M:%S.000')
ws splitscreen switchSplitPosition >/dev/null 2>&1
sw_n=0; sw_ok=0
while [ §sw_n -lt 30 ]; do if logcat -d -T "§ts" | grep -qE "splitSwitching onAnimationEnd mDividePosition={T}([^0-9]|§)"; then sw_ok=1; break; fi; sleep 0.1; sw_n=§((sw_n+1)); done
[ §sw_ok = 1 ] || { rep fail switch_log_timeout "§(lw)"; exit 0; }
waitidle || { rep fail idle_timeout_switch "§(lw)"; exit 0; }
setprop persist.splitscreen.percent "{ORIG}"
w=§(lw)
[ "§(pidof com.android.systemui)" = "§P0" ] || { rep fail sysui_restarted "§{w:-0}"; exit 0; }
[ "§w" = "{T}" ] || { rep fail left_width_mismatch "§{w:-0}"; exit 0; }
[ "§(dv)" = "{D}" ] || { rep fail divider_mismatch "§w"; exit 0; }
[ "§(lpk)" = "{LP}" ] || { rep fail left_package_mismatch "§w"; exit 0; }
rep ok done "§w"
"""
}
