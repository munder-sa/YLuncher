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

    // 純正 RecentsActivity 経路(R)。値はすべて実機(GT8D)で確認したもの。
    const val LAUNCHER3_PKG = "com.android.launcher3"                                              // 純正ランチャー
    const val RECENTS_COMPONENT = "$LAUNCHER3_PKG/com.android.quickstep.RecentsActivity"           // R の入口(非 exported・uid 1000 から起動可)
    const val RECENTS_FLAGS = "0x10008000"                                                         // NEW_TASK|CLEAR_TASK。無いと前回の依頼が再実行される
    const val RECENTS_EXTRA_LEFT = "setting_key_split_screen_l"
    const val RECENTS_EXTRA_RIGHT = "setting_key_split_screen_r"
    const val RECENTS_WAIT_SEC = 8                                                                 // 待ちは時間で区切る(mksh の SECONDS)。冷えた Chrome で 4.2 秒
    const val RECENTS_DEADLINE_MS = 25_000L                                                        // Kotlin 側の期限(R)。待ち 8 秒 + waitidle(最大 6 秒)より長く。実機で 12 秒では早すぎた
    const val SWAP_DEADLINE_MS = 15_000L                                                           // Kotlin 側の期限(S)。1回あたり約 6 秒の 2 倍強

    // 幕の安全タイマー(Direct 用): R の期限 + S の期限 + 余裕 1 秒
    const val DIRECT_CURTAIN_SAFETY_MS = RECENTS_DEADLINE_MS + SWAP_DEADLINE_MS + 1000L

    // 同時に1本だけ走らせるロック。mkdir は原子的、uid 1000 が書ける場所
    const val LOCK_DIR = "/data/system/yl_split.lock"

    private val SAFE_PKG = Regex("[A-Za-z0-9._]+")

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
            .replace("{RECV}", RESULT_RECEIVER).replace("{LOCK}", LOCK_DIR)
            .replace("{ID}", requestId)
            .replace("{LC}", left).replace("{RC}", right)
            .replace("{LP}", left.substringBefore('/').replace("$", "\\$"))
            .replace("{RP}", right.substringBefore('/').replace("$", "\\$"))
            .replace("{FULL}", "\\[0,0\\]\\[$SCREEN_W,$SCREEN_H\\]")
            .replace("{T}", t.toString())
            .replace("{RIGHT_X}", (t + DIVIDER_W).toString())
            .replace("{D}", (t - DIVIDER_FRAME_OFFSET).toString())
            .replace("{RV}", reverseLeftWidth(ratio).toString())
            .replace("{RVP}", reversePercent(ratio))
            .replace("{ORIG}", ratio.vendorValue)
            .replace('§', '$')
            .trim()
    }

    /** R: 純正の RecentsActivity に左右のパッケージを渡す。パッケージ名だけ(Activity なし)。許可外の文字があれば null。 */
    fun buildRecents(leftPkg: String, rightPkg: String, ratio: SplitRatio, requestId: String): String? {
        if (!SAFE_ID.matches(requestId)) return null
        if (!SAFE_PKG.matches(leftPkg) || !SAFE_PKG.matches(rightPkg)) return null
        val t = targetLeftWidth(ratio)
        return (RECENTS_HELPERS + RECENTS_BODY)
            .replace("{RECV}", RESULT_RECEIVER).replace("{LOCK}", LOCK_DIR)
            .replace("{ID}", requestId)
            .replace("{LP}", leftPkg).replace("{RP}", rightPkg)
            .replace("{FULL}", "\\[0,0\\]\\[$SCREEN_W,$SCREEN_H\\]")
            .replace("{T}", t.toString())
            .replace("{RIGHT_X}", (t + DIVIDER_W).toString())
            .replace("{D}", (t - DIVIDER_FRAME_OFFSET).toString())
            .replace("{ORIG}", ratio.vendorValue)
            .replace("{RECENTS}", RECENTS_COMPONENT).replace("{FLAGS}", RECENTS_FLAGS)
            .replace("{XL}", RECENTS_EXTRA_LEFT).replace("{XR}", RECENTS_EXTRA_RIGHT)
            .replace("{WAITSEC}", RECENTS_WAIT_SEC.toString())
            .replace('§', '$')
            .trim()
    }

    private const val LOCK_HELPERS = """
ws(){ dumpsys activity service com.android.systemui/.SystemUIService WMShell "§@"; }
rep(){ [ "§HAVE" = 1 ] && setprop persist.splitscreen.percent "{ORIG}"; rp_r="§1"; rp_w="§2"; if [ "§rp_r" != ok ] && [ "§(pidof com.android.systemui)" != "§P0" ]; then rp_r=fail; rp_w=sysui_restarted; fi; am broadcast -n {RECV} --es id {ID} --es result "§rp_r" --es reason "§rp_w" --ei left "§{3:-0}" >/dev/null 2>&1; unlock; }
LK={LOCK}; HAVE=0
BID=§(cat /proc/sys/kernel/random/boot_id)
unlock(){ if [ "§HAVE" = 1 ]; then rm -f "§LK/pid"; rmdir "§LK" 2>/dev/null; HAVE=0; fi; }
trap '[ "§HAVE" = 1 ] && setprop persist.splitscreen.percent "{ORIG}"; unlock; exit 1' INT TERM
trap unlock EXIT
getlock(){ gl_n=0; gl_k=0; while [ §gl_n -lt 15 ]; do if mkdir "§LK" 2>/dev/null; then echo "§§ §BID" > "§LK/pid"; HAVE=1; return 0; fi; gl_p=; gl_b=; read -r gl_p gl_b 2>/dev/null < "§LK/pid"; if [ -n "§gl_b" ] && [ "§gl_b" = "§BID" ] && kill -0 "§gl_p" 2>/dev/null; then if [ §gl_k = 0 ]; then kill "§gl_p" 2>/dev/null; gl_k=1; fi; elif [ -n "§gl_p" ] || [ §gl_n -ge 3 ]; then rm -f "§LK/pid"; rmdir "§LK" 2>/dev/null; fi; sleep 0.1; gl_n=§((gl_n+1)); done; return 1; }"""

    private const val WIDTH_HELPERS = """
dv(){ dumpsys input | grep -E "StageCoordinatorSplitDivider\}, id=[0-9]+, displayId=0" | head -1 | sed -E 's/.*frame=\[([0-9]+),.*/\1/'; }
lw(){ am stack list | grep -E "taskId=.*visible=true" | grep -E "bounds=\[0,0\]" | grep -vE "1920,954\]" | head -1 | sed -E 's/.*bounds=\[0,0\]\[([0-9]+),.*/\1/'; }"""

    private const val IDLE_HELPERS = """
idle(){ id_d=§(ws | grep -A1 -E "Pending Transitions:|Ready-during-sync Transitions:|Track #"); [ "§(echo "§id_d" | grep -c ' none§')" -ge 2 ] || return 1; echo "§id_d" | grep "active=" | grep -vq "active=null" && return 1; [ "§(dumpsys SurfaceFlinger --list | grep -c ScreenshotUtils)" = "0" ]; }
waitidle(){ wi_n=0; wi_ok=0; while [ §wi_n -lt 60 ]; do if idle; then wi_ok=§((wi_ok+1)); [ §wi_ok -ge 2 ] && return 0; else wi_ok=0; fi; sleep 0.1; wi_n=§((wi_n+1)); done; return 1; }
"""

    // R の生成文字列をそのまま保つため、旧ヘルパーの定義は R だけに含める。
    private const val RECENTS_HELPERS = LOCK_HELPERS + """
row(){ am stack list | grep -E "taskId=[0-9]+: §1/" | head -1; }
vrow(){ am stack list | grep -E "taskId=[0-9]+: §1/" | grep "visible=true" | head -1; }
rightok(){ vrow "§1" | grep -F 'bounds=[' | grep -Fvq 'bounds=[0,0]'; }
tid(){ row "§1" | sed -E 's/.*taskId=([0-9]+).*/\1/'; }
full(){ row "§1" | grep -q "bounds={FULL}"; }""" + WIDTH_HELPERS + """
lpk(){ am stack list | grep -E "taskId=.*visible=true" | grep -E "bounds=\[0,0\]" | grep -vE "1920,954\]" | head -1 | sed -E 's/.*: ([^/]+)\/.*/\1/'; }""" + IDLE_HELPERS

    private const val RC_TASK = """^ *taskId=[0-9]+: ([A-Za-z0-9._]+)/[^ ]+ bounds="""
    private const val RC_VISIBLE = """ userId=[0-9]+ visible=true( .*)?§"""

    // L/R は要求枠の全行を見て、一度でも別アプリがあれば bad を保つ。W は幅不一致の報告用。
    private const val SNAPSHOT = """rc_snapshot(){
  w=; rc_l=; rc_r=
  rc_list=§(am stack list) || return 1
  rc_rows=§(printf '%s\n' "§rc_list" | sed -nE '
s@$RC_TASK\[0,0\]\[{T},$SCREEN_H\]$RC_VISIBLE@L:\1@p
s@$RC_TASK\[{RIGHT_X},0\]\[$SCREEN_W,$SCREEN_H\]$RC_VISIBLE@R:\1@p
s@$RC_TASK\[0,0\]\[([0-9]+),$SCREEN_H\]$RC_VISIBLE@W:\2@p') || return 1
  for rc_row in §rc_rows; do
    case "§rc_row" in
      L:{LP}) w={T}; rc_l=§{rc_l:-ok};;
      L:*) w={T}; rc_l=bad;;
      R:{RP}) rc_r=§{rc_r:-ok};;
      R:*) rc_r=bad;;
      W:$SCREEN_W) ;;
      W:*) [ -n "§w" ] || w=§{rc_row#W:};;
    esac
  done
}"""

    private const val FINAL_CHECK = """rc_snapshot
[ "§(pidof com.android.systemui)" = "§P0" ] || { rep fail sysui_restarted "§{w:-0}"; exit 0; }
[ "§w" = "{T}" ] || { rep fail left_width_mismatch "§{w:-0}"; exit 0; }
[ "§(dv)" = "{D}" ] || { rep fail divider_mismatch "§w"; exit 0; }
[ "§rc_l" = ok ] || { rep fail left_package_mismatch "§w"; exit 0; }
[ "§rc_r" = ok ] || { rep fail right_package_mismatch "§w"; exit 0; }
rep ok done "§w"
"""

    // 右は左の背面でもよい。全画面の行を F、残りを X とし、対象の重複や全画面以外の行は拒否する。
    private val TEMPLATE = LOCK_HELPERS + WIDTH_HELPERS + IDLE_HELPERS + """
fl_snapshot(){
  R=; fl_l=; fl_r=
  fl_list=§(am stack list) || return 1
  fl_rows=§(printf '%s\n' "§fl_list" | sed -nE '
s@^ *taskId=([0-9]+): ([A-Za-z0-9._]+)/[^ ]+ bounds={FULL} userId=[0-9]+ visible=(true|false)( .*)?§@F:\2:\1@p
s@^ *taskId=[^:]*: ([A-Za-z0-9._]+)/.*§@X:\1@p') || return 1
  for fl_row in §fl_rows; do
    case "§fl_row" in
      F:{RP}:*) [ -z "§fl_r" ] || return 1; fl_r=§{fl_row##*:};;
      F:{LP}:*) [ -z "§fl_l" ] || return 1; fl_l=§{fl_row##*:};;
      X:{LP}|X:{RP}) return 1;;
    esac
  done
  [ -n "§fl_l" ] && [ -n "§fl_r" ] && [ "§fl_l" != "§fl_r" ] || return 1
  R=§fl_r
}
$SNAPSHOT
P0=§(pidof com.android.systemui)
getlock || { rep fail busy 0; exit 0; }
if ws | grep -q "isSplitActive=true"; then
  ex_t=§(am stack list | grep -E "taskId=[0-9]+" | grep -v "{FULL}" | grep -v "\[0,0\]\[0,0\]" | sed -E 's/.*taskId=([0-9]+).*/\1/' | head -1)
  [ -n "§ex_t" ] && ws splitscreen exitSplitScreen §ex_t >/dev/null 2>&1
  waitidle || {
    if [ -n "§ex_t" ]; then rep not_run exit_not_idle 0; else rep not_run exit_not_idle_no_task 0; fi
    exit 0
  }
  sleep 0.5
  ws | grep -q "isSplitActive=true" && {
    if [ -n "§ex_t" ]; then rep not_run split_still_active 0; else rep not_run split_still_active_no_task 0; fi
    exit 0
  }
fi
setprop persist.splitscreen.percent "{RVP}"
out=§(am start -n {RC} 2>&1); case "§out" in *Error*|*Exception*) rep not_run start_right 0; exit 0;; esac
out=§(am start -n {LC} 2>&1); case "§out" in *Error*|*Exception*) rep not_run start_left 0; exit 0;; esac
fl_n=0
while [ §fl_n -lt 40 ]; do
  fl_snapshot && break
  sleep 0.1
  fl_n=§((fl_n+1))
done
[ -z "§R" ] && { rep not_run targets_not_fullscreen 0; exit 0; }
waitidle || { rep not_run idle_timeout_before_split 0; exit 0; }
ws | grep -qE "task=§R listener=" || { rep not_run task_unknown_to_shell 0; exit 0; }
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
$FINAL_CHECK"""

    // 分割中でも解除しない(純正が組み替える)。比率は純正と同じ vendorValue(逆向きにしない)。
    private val RECENTS_BODY = """
fixbase(){ for fx_t in §(am stack list | grep -E "taskId=[0-9]+: §1/" | sed -E 's/.*taskId=([0-9]+):.*/\1/'); do fx_p=§(echo "§AD" | grep -E "Hist +#0: ActivityRecord\{[^ ]+ u[0-9]+ [^ ]+ t§fx_t\}" | head -1 | sed -E 's/.*ActivityRecord\{[^ ]+ u[0-9]+ ([^\/ ]+)\/.*/\1/'); if [ -n "§fx_p" ] && [ "§fx_p" != "§1" ]; then am stack remove §fx_t >/dev/null 2>&1; fi; done; }
$SNAPSHOT
P0=§(pidof com.android.systemui)
getlock || { rep fail busy 0; exit 0; }
AD=§(dumpsys activity activities); fixbase {LP}; fixbase {RP}
waitidle || { rep not_run idle_timeout_start 0; exit 0; }
setprop persist.splitscreen.percent "{ORIG}"
rc_ts=§(date '+%m-%d %H:%M:%S.000')
out=§(am start -f {FLAGS} -n {RECENTS} --es {XL} {LP} --es {XR} {RP} 2>&1); case "§out" in *Error*|*Exception*) rep not_run recents_start_error 0; exit 0;; esac
rc_ok=0; rc_s=§SECONDS
while [ §((SECONDS-rc_s)) -lt {WAITSEC} ]; do
  rc_snapshot
  if [ "§rc_l" = ok ] && [ "§rc_r" = ok ]; then rc_ok=1; break; fi
  sleep 0.1
done
[ §rc_ok = 1 ] || {
  if rc_log=§(logcat -d -T "§rc_ts" -s RecentsActivity:D); then
    case "§rc_log" in *toggleSplitScreen*) ;; *) rep fail launcher_stuck "§(lw)"; exit 0;; esac
  fi
  rep fail recents_timeout "§(lw)"; exit 0
}
waitidle || { rep fail idle_timeout_recents "§(lw)"; exit 0; }
$FINAL_CHECK"""
}
