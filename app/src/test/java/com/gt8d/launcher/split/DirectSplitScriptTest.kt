package com.gt8d.launcher.split

import com.gt8d.launcher.config.SplitRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectSplitScriptTest {
    private val l = "com.a/.Main"
    private val r = "com.b/com.b.Main"

    private fun motions(s: String) = s.lines().filter { it.startsWith("input motionevent") }

    @Test fun ratio_2_3_fix() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        assertEquals(
            listOf(
                "input motionevent DOWN 960 477",
                "input motionevent MOVE 940 477",
                "input motionevent MOVE 755 477",
                "input motionevent UP 755 477",
            ),
            motions(s),
        )
        assertTrue(s.contains("setprop persist.splitscreen.percent 2:3"))
        assertTrue(s.contains("\"${'$'}w\" = \"768\""))
    }

    @Test fun ratio_3_2_fix() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R6_4, "id-1")!!
        // 目標 1152: 960+20=980, 980+(1152-953)=1179
        assertEquals(listOf("960 477", "980 477", "1179 477", "1179 477"), motions(s).map { it.substringAfter("motionevent ").substringAfter(' ') })
    }

    @Test fun ratio_1_1_fixes_from_960() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R5_5, "id-1")!!
        assertEquals(
            listOf("DOWN 960 477", "MOVE 980 477", "MOVE 987 477", "UP 987 477"),
            motions(s).map { it.substringAfter("motionevent ") },
        )
        assertTrue(s.contains("setprop persist.splitscreen.percent 1:1"))
    }

    @Test fun fix_waits_verifies_and_retries_once() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R4_6, "id-1")!!
        val sleep = s.indexOf("sleep 0.3")
        assertTrue(sleep in 0 until s.indexOf("input motionevent DOWN"))
        val call = s.indexOf("fixh ||")
        assertTrue(s.indexOf("\"740\"") in 0 until s.indexOf("rep ok"))
        assertEquals(2, Regex("fixh \\|\\|").findAll(s).count())
        assertTrue(s.contains("rep fail handle_not_fixed"))
        assertTrue(call < s.indexOf("rep ok"))
    }

    @Test fun middle_target_has_no_fix_or_check() {
        // 953 になる比率は無いが、補正なし経路(空)を dividerFix で確かめる
        assertTrue(DirectSplitScript.dividerFix(DirectSplitScript.DIVIDER_MIDDLE).isEmpty())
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

    @Test fun script_guards_and_reports() {
        val s = DirectSplitScript.build(l, r, SplitRatio.R4_6, "req-9")!!
        val exit = s.indexOf("exitSplitScreen")
        val verify = s.indexOf("targets_not_fullscreen")
        val prop = s.indexOf("setprop")
        val move = s.indexOf("moveToSideStage")
        assertTrue(exit in 0 until verify)
        assertTrue(verify in 0 until prop)
        assertTrue(prop in 0 until move)
        assertTrue(s.contains("am broadcast -n com.gt8d.launcher/.split.DirectSplitResultReceiver --es id req-9"))
        assertTrue(s.contains("rep not_run") && s.contains("rep fail") && s.contains("rep ok"))
        assertTrue(!s.contains("\\s"))
    }
}
