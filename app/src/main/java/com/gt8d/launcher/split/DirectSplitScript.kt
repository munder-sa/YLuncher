package com.gt8d.launcher.split

import com.gt8d.launcher.config.SplitRatio

/** 直接分割(WMShell splitscreen)を system シェルで行う文字列を作る。純粋関数。 */
object DirectSplitScript {
    const val SCREEN_W = 1920            // GT8D の画面幅(実測)
    const val SCREEN_H = 954             // GT8D の画面高さ(実測。全画面の bounds 判定に使う)
    const val DIVIDER_MIDDLE = 953       // 仕切りの窓は比率に関係なく中央に残る(実測)
    const val HANDLE_X = 960             // つまみの x = 中央 + 7(実測)
    const val HANDLE_Y = 477             // つまみの y = 高さの半分(実測)
    const val SLOP_MOVE = 20             // 最初の MOVE がドラッグの起点になるため、タッチスロップ分ずらす
    const val FIX_DELAY = "0.3"         // 実機で、幅が揃った直後は仕切りの窓がタッチを受けない(2026-12-07)
    const val DIVIDER_FRAME_OFFSET = 28  // 実測: 仕切りの窓の frame 左端 = 左の幅 - 28
    const val RESULT_RECEIVER = "com.gt8d.launcher/.split.DirectSplitResultReceiver"

    private val SAFE_COMPONENT = Regex("[A-Za-z0-9._\$/]+")
    private val SAFE_ID = Regex("[A-Za-z0-9-]+")

    /** 左の幅(px)。比率は vendorValue("2:3" など)の 左:右。 */
    fun targetLeftWidth(ratio: SplitRatio): Int {
        val (l, r) = ratio.vendorValue.split(":").map { it.toInt() }
        return SCREEN_W * l / (l + r)
    }

    /** つまみ補正の motionevent 4つ。目標が中央なら空。 */
    fun dividerFix(target: Int): List<String> {
        if (target == DIVIDER_MIDDLE) return emptyList()
        val s = if (target > DIVIDER_MIDDLE) 1 else -1
        val first = HANDLE_X + SLOP_MOVE * s
        val last = first + (target - DIVIDER_MIDDLE)
        return listOf(
            "input motionevent DOWN $HANDLE_X $HANDLE_Y",
            "input motionevent MOVE $first $HANDLE_Y",
            "input motionevent MOVE $last $HANDLE_Y",
            "input motionevent UP $last $HANDLE_Y",
        )
    }

    /** left/right は "パッケージ/クラス"。許可外の文字があれば null(シェル注入よけ)。 */
    fun build(left: String, right: String, ratio: SplitRatio, requestId: String): String? {
        if (!SAFE_ID.matches(requestId)) return null
        for (c in listOf(left, right)) {
            if (!SAFE_COMPONENT.matches(c) || c.count { it == '/' } != 1) return null
            if (c.startsWith("/") || c.endsWith("/")) return null
        }
        val lp = left.substringBefore('/')
        val rp = right.substringBefore('/')
        val t = targetLeftWidth(ratio)
        val motions = dividerFix(t)
        val d = t - DIVIDER_FRAME_OFFSET
        // 補正は関数にして、確認に失敗したときだけもう1回(合計2回まで)送る
        val fix = if (motions.isEmpty()) "" else """
dv(){ dumpsys input | grep -E "StageCoordinatorSplitDivider\}, id=[0-9]+, displayId=0" | head -1 | sed -E 's/.*frame=\[([0-9]+),.*/\1/'; }
fixh(){
sleep $FIX_DELAY
${motions.joinToString("\n")}
j=0; while [ ${'$'}j -lt 10 ]; do [ "${'$'}(dv)" = "$d" ] && return 0; sleep 0.1; j=${'$'}((j+1)); done; return 1; }
fixh || { fixh || { rep fail handle_not_fixed "${'$'}(lw ${'$'}L)"; exit 0; }; }"""
        val full = "\\[0,0\\]\\[$SCREEN_W,$SCREEN_H\\]"
        return """
W="dumpsys activity service com.android.systemui/.SystemUIService WMShell splitscreen"
rep(){ am broadcast -n $RESULT_RECEIVER --es id $requestId --es result "${'$'}1" --es reason "${'$'}2" --ei left "${'$'}3" >/dev/null 2>&1; }
row(){ am stack list | grep -E "taskId=[0-9]+: ${'$'}1/" | head -1; }
tid(){ row "${'$'}1" | sed -E 's/.*taskId=([0-9]+).*/\1/'; }
full(){ row "${'$'}1" | grep -q "bounds=$full"; }
lw(){ am stack list | grep -E "taskId=${'$'}1:" | head -1 | grep -oE 'bounds=\[0,0\]\[[0-9]+' | sed 's/.*\[//'; }
for p in ${'$'}(am stack list | grep -E "taskId=.*visible=true" | grep -v "$full" | sed -E 's/.*taskId=([0-9]+).*/\1/' | head -1); do ${'$'}W exitSplitScreen ${'$'}p >/dev/null 2>&1; sleep 1.5; done
out=${'$'}(am start -n $left 2>&1); case "${'$'}out" in *Error*|*Exception*) rep not_run start_left 0; exit 0;; esac
out=${'$'}(am start -n $right 2>&1); case "${'$'}out" in *Error*|*Exception*) rep not_run start_right 0; exit 0;; esac
L=""; i=0
while [ ${'$'}i -lt 40 ]; do L=${'$'}(tid $lp); if [ -n "${'$'}L" ] && full $lp && full $rp; then break; fi; L=""; sleep 0.1; i=${'$'}((i+1)); done
[ -z "${'$'}L" ] && { rep not_run targets_not_fullscreen 0; exit 0; }
setprop persist.splitscreen.percent ${ratio.vendorValue}
${'$'}W moveToSideStage ${'$'}L 0 >/dev/null 2>&1
w=""; i=0
while [ ${'$'}i -lt 40 ]; do w=${'$'}(lw ${'$'}L); [ "${'$'}w" = "$t" ] && break; sleep 0.1; i=${'$'}((i+1)); done
[ "${'$'}w" = "$t" ] || { rep fail left_width_timeout "${'$'}{w:-0}"; exit 0; }
$fix
w=${'$'}(lw ${'$'}L)
[ "${'$'}w" = "$t" ] && rep ok done "${'$'}w" || rep fail width_after_fix "${'$'}{w:-0}"
""".trim()
    }
}
