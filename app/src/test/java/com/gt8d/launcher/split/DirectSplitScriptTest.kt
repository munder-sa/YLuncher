package com.gt8d.launcher.split

import com.gt8d.launcher.config.SplitRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectSplitScriptTest {
    private val l = "com.a/.Main"
    private val r = "com.b/com.b.Main"

    private fun count(s: String, sub: String) = Regex(Regex.escape(sub)).findAll(s).count()

    @Test fun reverse_widths_and_percent() {
        val cases = listOf(
            Triple(SplitRatio.R4_6, 768, "1137:783"),
            Triple(SplitRatio.R6_4, 1152, "753:1167"),
            Triple(SplitRatio.R5_5, 960, "945:975"),
            Triple(SplitRatio.R3_7, 576, "1329:591"),
            Triple(SplitRatio.R7_3, 1344, "561:1359"),
        )
        for ((ratio, t, pct) in cases) {
            assertEquals(t, DirectSplitScript.targetLeftWidth(ratio))
            assertEquals(pct, DirectSplitScript.reversePercent(ratio))
            val s = DirectSplitScript.build(l, r, ratio, "id-1")!!
            assertTrue(s.contains("setprop persist.splitscreen.percent \"$pct\""))
            assertTrue(s.contains("mDividePosition=$t("))
            assertTrue(s.contains("\"\$(dv)\" = \"${t - 28}\""))
            assertTrue(s.contains("\"\$w\" = \"$t\""))
            // 最後に元の比率へ戻す(vendorValue)
            assertTrue(s.contains("setprop persist.splitscreen.percent \"${ratio.vendorValue}\""))
        }
    }

    @Test fun order_right_first_then_move_right_task_then_switch_once() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        val setRv = s.indexOf("setprop persist.splitscreen.percent \"1137:783\"")
        val startR = s.indexOf("am start -n $r")
        val startL = s.indexOf("am start -n $l")
        val verify = s.indexOf("targets_not_fullscreen")
        val move = s.indexOf("moveToSideStage")
        val sw = s.indexOf("switchSplitPosition")
        val restore = s.indexOf("setprop persist.splitscreen.percent \"2:3\"", sw)
        val ok = s.indexOf("rep ok")
        assertTrue(s.indexOf("exitSplitScreen") in 0 until setRv)
        assertTrue(s.contains("ws | grep -q \"isSplitActive=true\""))
        assertTrue(s.contains("rep not_run split_still_active 0"))
        assertTrue(s.indexOf("idle_timeout_before_split") in s.indexOf("targets_not_fullscreen") until s.indexOf("moveToSideStage"))
        assertTrue(setRv in 0 until startR)
        assertTrue(startR in 0 until startL)
        assertTrue(startL in 0 until verify)
        assertTrue(verify in 0 until move)
        assertTrue(move in 0 until sw)
        assertTrue(sw in 0 until restore)
        assertTrue(restore in 0 until ok)
        // 右のアプリの taskId を左へ(tid は右のパッケージ)
        assertTrue(s.contains("R=§".replace('§', '$') + "(tid com.b)"))
        assertTrue(s.contains("moveToSideStage \$R 0"))
        assertEquals(1, count(s, "moveToSideStage"))
        assertEquals(1, count(s, "ws splitscreen switchSplitPosition"))
    }

    @Test fun idle_check_pid_and_no_touch_no_retry() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        assertTrue(s.contains("waitidle(){"))
        assertTrue(s.contains("ScreenshotUtils"))
        assertTrue(s.contains("active=null"))
        assertTrue(s.contains("pidof com.android.systemui"))
        assertTrue(!s.contains("motionevent"))
        assertTrue(!s.contains("input swipe") && !s.contains("input tap"))
        assertTrue(!s.contains("\\s"))
        assertEquals(1, count(s, "am start -n $l"))
        assertEquals(1, count(s, "am start -n $r"))
        assertTrue(s.contains("rep not_run") && s.contains("rep fail") && s.contains("rep ok"))
        assertTrue(s.contains("am broadcast -n com.gt8d.launcher/.split.DirectSplitResultReceiver --es id id-1"))
    }

    @Test fun invalid_names_return_null() {
        for (bad in listOf("com.a/.Main;reboot", "com.a/.M ain", "com.a/\$(id)", "com.a", "a/b/c", "/x", "x/", "")) {
            assertNull(bad, DirectSplitScript.build(bad, r, SplitRatio.R5_5, "id"))
            assertNull(bad, DirectSplitScript.build(l, bad, SplitRatio.R5_5, "id"))
        }
        assertNull(DirectSplitScript.build(l, r, SplitRatio.R5_5, "id;x"))
    }

    @Test fun dollar_in_class_is_allowed() {
        assertTrue(DirectSplitScript.build("com.a/com.a.Main\$Inner", r, SplitRatio.R5_5, "id") != null)
    }

    @Test fun recents_values_per_ratio_and_restore_before_report() {
        for ((ratio, t) in listOf(SplitRatio.R4_6 to 768, SplitRatio.R6_4 to 1152, SplitRatio.R5_5 to 960, SplitRatio.R3_7 to 576, SplitRatio.R7_3 to 1344)) {
            val s = DirectSplitScript.buildRecents("com.a", "com.b", ratio, "id-1")!!
            // R は逆向きにしない: 比率は vendorValue のまま
            assertTrue(s.contains("setprop persist.splitscreen.percent \"${ratio.vendorValue}\""))
            assertTrue(!s.contains("\"${DirectSplitScript.reversePercent(ratio)}\""))
            assertTrue(s.contains("bounds=\\[0,0\\]\\[$t,"))
            assertTrue(s.contains("bounds=\\[${t + 15},0\\]\\[1920,954\\]"))
            assertTrue(s.contains("\"\$w\" = \"$t\""))
            assertTrue(s.contains("\"\$(dv)\" = \"${t - 28}\""))
        }
    }

    @Test fun recents_command_flags_extras_and_no_unsplit() {
        val s = DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R4_6, "id-1")!!
        assertTrue(s.contains(
            "am start -f 0x10008000 -n com.android.launcher3/com.android.quickstep.RecentsActivity " +
                "--es setting_key_split_screen_l com.a --es setting_key_split_screen_r com.b",
        ))
        assertTrue(!s.contains("exitSplitScreen") && !s.contains("switchSplitPosition") && !s.contains("moveToSideStage"))
        assertTrue(s.contains("rep not_run recents_start_error 0"))
        assertTrue(s.contains("rep fail recents_timeout") && s.contains("rep fail idle_timeout_recents"))
        assertTrue(s.contains("\$((SECONDS-rc_s)) -lt 8 ]") && s.contains("vrow(){") && s.contains("grep \"visible=true\""))
        assertTrue(s.contains("am broadcast -n com.gt8d.launcher/.split.DirectSplitResultReceiver --es id id-1"))
        // 報告(rep)は prop を戻してから送る
        val repDef = s.indexOf("rep(){ [ \"\$HAVE\" = 1 ] && setprop persist.splitscreen.percent \"2:3\"; rp_r=")
        assertTrue(repDef >= 0)
        assertTrue(s.indexOf("rep ok done") > s.indexOf("waitidle ||"))
        assertEquals(0, s.count { it == '§' })
    }

    @Test fun recents_timeout_becomes_launcher_stuck_without_toggle_log() {
        val s = DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R4_6, "id-1")!!
        assertTrue(s.indexOf("rc_ts=\$(date ") in 0 until s.indexOf("am start -f"))
        assertTrue(s.contains(
            "if rc_log=\$(logcat -d -T \"\$rc_ts\" -s RecentsActivity:D); then\n" +
                "    case \"\$rc_log\" in *toggleSplitScreen*) ;; *) rep fail launcher_stuck \"\$(lw)\"; exit 0;; esac\n" +
                "  fi\n  rep fail recents_timeout \"\$(lw)\"; exit 0",
        ))
    }

    @Test fun bothMethods_requireVisibleRightPackageOnRightBeforeSuccess() {
        val swap = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        val recents = DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R4_6, "id-1")!!
        for (s in listOf(swap, recents)) {
            assertEquals(1, count(s, "vrow(){"))
            assertTrue(s.indexOf("vrow(){") in 0 until s.indexOf("getlock ||"))
            assertTrue(s.contains("vrow(){ am stack list | grep -E \"taskId=[0-9]+: \$1/\" | grep \"visible=true\" | head -1; }"))
            assertTrue(s.contains("rightok(){ vrow \"\$1\" | grep -F 'bounds=[' | grep -Fvq 'bounds=[0,0]'; }"))
        }
        assertTrue(swap.contains("rightok com.b || { rep fail right_package_mismatch \"\$w\"; exit 0; }\nrep ok done \"\$w\""))

        val snapshot = recents.substringAfter("rc_snapshot(){").substringBefore("\n}")
        assertEquals(1, count(snapshot, "am stack list"))
        assertTrue(snapshot.startsWith("\n  w=; rc_l=; rc_r=\n  rc_list=\$(am stack list) || return 1\n"))
        assertTrue(snapshot.contains("printf '%s\\n' \"\$rc_list\" | sed -nE"))
        assertTrue(snapshot.contains("') || return 1\n  for rc_row in \$rc_rows; do\n    case \"\$rc_row\" in"))
        assertTrue(snapshot.contains("L:com.a) w=768; rc_l=\${rc_l:-ok};;\n      L:*) w=768; rc_l=bad;;"))
        assertTrue(snapshot.contains("R:com.b) rc_r=\${rc_r:-ok};;\n      R:*) rc_r=bad;;"))
        assertTrue(snapshot.contains("W:1920) ;;\n      W:*) [ -n \"\$w\" ] || w=\${rc_row#W:};;"))

        assertEquals(2, recents.lineSequence().count { it.trim() == "rc_snapshot" })
        assertTrue(recents.contains(
            "while [ \$((SECONDS-rc_s)) -lt 8 ]; do\n  rc_snapshot\n" +
                "  if [ \"\$rc_l\" = ok ] && [ \"\$rc_r\" = ok ]; then rc_ok=1; break; fi\n  sleep 0.1\ndone",
        ))
        assertEquals(
            "rc_snapshot\n" +
                "[ \"\$(pidof com.android.systemui)\" = \"\$P0\" ] || { rep fail sysui_restarted \"\${w:-0}\"; exit 0; }\n" +
                "[ \"\$w\" = \"768\" ] || { rep fail left_width_mismatch \"\${w:-0}\"; exit 0; }\n" +
                "[ \"\$(dv)\" = \"740\" ] || { rep fail divider_mismatch \"\$w\"; exit 0; }\n" +
                "[ \"\$rc_l\" = ok ] || { rep fail left_package_mismatch \"\$w\"; exit 0; }\n" +
                "[ \"\$rc_r\" = ok ] || { rep fail right_package_mismatch \"\$w\"; exit 0; }\nrep ok done \"\$w\"",
            recents.substringAfter("waitidle || { rep fail idle_timeout_recents \"\$(lw)\"; exit 0; }\n"),
        )
    }

    @Test fun recents_snapshot_matches_only_unambiguous_visible_packages_in_requested_frames() {
        val maps = "com.google.android.apps.maps"
        val panel = "com.gt8d.launcher.panel"
        val script = DirectSplitScript.buildRecents(maps, panel, SplitRatio.R6_4, "id-1")!!
        assertTrue(script.contains("L:$maps) w=1152;") && script.contains("R:$panel) rc_r="))
        val left = "  taskId=5165: $maps/com.google.android.maps.MapsActivity bounds=[0,0][1152,954] userId=0 visible=true"
        val right = "  taskId=5161: $panel/com.gt8d.launcher.panelhost.PanelHostActivity bounds=[1167,0][1920,954] userId=0 visible=true"
        val settings = left.replace(maps, "com.android.settings")
        val other = right.replace(panel, "com.other")

        // 生成した sed の抽出式を JVM で使い、枠ごとのパッケージ集合を確認する。
        fun pattern(side: String) = Regex(script.lineSequence().single { it.endsWith("@$side:\\1@p") }.split('@')[1])
        val lPattern = pattern("L")
        val rPattern = pattern("R")
        fun checkRows(expectedLeft: Set<String>, expectedRight: Set<String>, vararg rows: String) {
            fun packages(pattern: Regex) = rows.mapNotNull { pattern.find(it)?.groupValues?.get(1) }.toSet()
            assertEquals(expectedLeft, packages(lPattern))
            assertEquals(expectedRight, packages(rPattern))
        }
        val lOnly = setOf(maps)
        val rOnly = setOf(panel)
        checkRows(lOnly, rOnly, right, "", left, left.replace("5165", "5166"), settings.replace("true", "false"))
        checkRows(setOf("com.android.settings"), rOnly, settings, right)
        checkRows(lOnly, emptySet(), left)
        checkRows(emptySet(), rOnly, right)
        checkRows(emptySet(), emptySet(), "")
        checkRows(lOnly + "com.android.settings" + "com.other", rOnly + "com.other",
            left, settings, left.replace(maps, "com.other"), other, right)
        checkRows(emptySet(), emptySet(), left.replace("true", "false"), right.replace("true", "false"))
        checkRows(emptySet(), emptySet(), left.replace("1152", "1920"), right.replace("1167", "0"))
        checkRows(emptySet(), emptySet(), left.replace("1152", "960"), right.replace("1167", "975"))
        checkRows(setOf("comXgoogle.android.apps.maps"), setOf("$panel.extra"),
            left.replace("com.google", "comXgoogle"), right.replace(panel, "$panel.extra"))
    }

    @Test fun rep_turns_empty_left_width_into_zero() {
        val sh = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        val rc = DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R4_6, "id-1")!!
        for (s in listOf(sh, rc)) assertTrue(s.contains("--ei left \"\${3:-0}\""))
    }

    @Test fun recents_removes_tasks_whose_base_package_differs() {
        val rc = DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R4_6, "id-1")!!
        assertTrue(rc.contains("Hist +#0: ActivityRecord"))
        assertTrue(rc.contains("am stack remove \$fx_t"))
        assertTrue(rc.contains("t\$fx_t\\}"))
        assertTrue(rc.contains("AD=\$(dumpsys activity activities); fixbase com.a; fixbase com.b"))
        assertTrue(rc.indexOf("fixbase com.a;") < rc.indexOf("waitidle || { rep not_run idle_timeout_start"))
        assertTrue(rc.indexOf("getlock ||") < rc.indexOf("fixbase com.a;"))
        assertEquals(0, rc.count { it == '§' })
    }

    @Test fun recents_invalid_names_return_null() {
        for (bad in listOf("com.a;reboot", "com.a b", "com.a/.Main", "\$(id)", "")) {
            assertNull(bad, DirectSplitScript.buildRecents(bad, "com.b", SplitRatio.R5_5, "id"))
            assertNull(bad, DirectSplitScript.buildRecents("com.a", bad, SplitRatio.R5_5, "id"))
        }
        assertNull(DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R5_5, "id;x"))
    }

    @Test fun guards_lock_trap_task_check_and_sysui_replacement() {
        val sh = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        val rc = DirectSplitScript.buildRecents("com.a", "com.b", SplitRatio.R4_6, "id-1")!!
        for (s in listOf(sh, rc)) {
            assertTrue(s.contains("LK=/data/system/yl_split.lock"))
            assertTrue(s.indexOf("BID=\$(cat /proc/sys/kernel/random/boot_id)") in 0 until s.indexOf("getlock(){"))
            assertTrue(s.contains("mkdir \"\$LK\"") && s.contains("echo \"\$\$ \$BID\" > \"\$LK/pid\""))
            assertTrue(s.contains("read -r gl_p gl_b 2>/dev/null < \"\$LK/pid\""))
            assertTrue(s.contains("if [ -n \"\$gl_b\" ] && [ \"\$gl_b\" = \"\$BID\" ] && kill -0 \"\$gl_p\" 2>/dev/null; " +
                "then if [ \$gl_k = 0 ]; then kill \"\$gl_p\" 2>/dev/null; gl_k=1; fi"))
            assertTrue(s.contains("elif [ -n \"\$gl_p\" ] || [ \$gl_n -ge 3 ]; then rm -f \"\$LK/pid\"; rmdir \"\$LK\""))
            val restore = "[ \"\$HAVE\" = 1 ] && setprop persist.splitscreen.percent \"2:3\""
            assertTrue(s.contains("trap '$restore; unlock; exit 1' INT TERM") && s.contains("trap unlock EXIT"))
            val rep = s.lineSequence().single { it.startsWith("rep(){") }
            assertTrue(rep.indexOf(restore) in 0 until rep.indexOf("am broadcast"))
            assertTrue(rep.endsWith("; unlock; }"))
            assertTrue(s.contains("getlock || { rep fail busy 0; exit 0; }"))
            // rep: ok 以外で pid が P0 と違えば fail/sysui_restarted に置き換え、最後にロックを消す
            assertTrue(s.contains("rp_r=fail; rp_w=sysui_restarted"))
            assertTrue(s.contains("--es result \"\$rp_r\" --es reason \"\$rp_w\""))
            assertTrue(s.indexOf("P0=") < s.indexOf("getlock ||"))
        }
        assertTrue(sh.contains("grep -qE \"task=\$R listener=\""))
        assertTrue(sh.indexOf("task_unknown_to_shell") in sh.indexOf("idle_timeout_before_split") until sh.indexOf("moveToSideStage"))
        assertTrue(rc.indexOf("idle_timeout_start") > rc.indexOf("getlock ||") && rc.indexOf("idle_timeout_start") < rc.indexOf("am start -f"))
    }
}
