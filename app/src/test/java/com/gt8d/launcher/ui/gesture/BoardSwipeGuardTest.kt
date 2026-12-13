package com.gt8d.launcher.ui.gesture

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.edge.EdgeAction
import com.gt8d.launcher.ui.panel.BoardDraft
import com.gt8d.launcher.ui.panel.BoardEditor
import com.gt8d.launcher.ui.panel.SeekBar
import com.gt8d.launcher.ui.panel.rememberBoardDraft
import com.gt8d.launcher.ui.theme.LauncherTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp")
class BoardSwipeGuardTest {
    @get:Rule(order = 0) val register = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val component = ComponentName(app, ComponentActivity::class.java)
            shadowOf(app.packageManager).addOrUpdateActivity(ActivityInfo().apply {
                name = component.className
                packageName = component.packageName
            })
            shadowOf(app.packageManager).addIntentFilterForActivity(component,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private val actions = mutableListOf<EdgeAction>()
    private var density = 1f
    private var index by mutableIntStateOf(1)
    private val host get() = rule.onNodeWithTag("host")
    private fun point(x: Float, y: Float) = Offset(x * density, y * density)
    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    private fun screen(content: @Composable () -> Unit) {
        rule.setContent {
            LauncherTheme {
                density = LocalDensity.current.density
                Box(Modifier.size(800.dp).testTag("host").twoFingerSwipe {
                    actions += it
                    index++
                }) { content() }
            }
        }
    }

    private fun startSwipe(from: Float, to: Float) {
        host.performTouchInput {
            down(0, point(from, 200f))
            down(1, point(from, 300f))
            moveTo(0, point(to, 200f))
            moveTo(1, point(to, 300f))
        }
    }

    private fun finishSwipe() {
        host.performTouchInput { up(0) }
        rule.runOnIdle { assertEquals(emptyList<EdgeAction>(), actions) }
        host.performTouchInput { up(1) }
    }

    @Test fun verticalMoveOnSeekBar_allowsTwoFingerSwipeWithoutSeeking() {
        val seeks = mutableListOf<Long>()
        screen { SeekBar(120_000L, { 60_000L }, { seeks += it }, showTimes = false) }
        host.performTouchInput {
            down(0, point(200f, 16f))
            down(1, point(600f, 200f))
            // バー内で縦に40dp。2本の平均は横−160dp、縦20dpで「次」の条件を満たす。
            moveTo(0, point(200f, 56f))
            moveTo(1, point(280f, 200f))
        }
        finishSwipe()
        rule.runOnIdle {
            assertEquals(emptyList<Long>(), seeks)
            assertEquals(listOf(EdgeAction.Next), actions)
        }
    }

    @Test fun tapOnSeekBar_allowsTwoFingerSwipeWithoutSeeking() {
        val seeks = mutableListOf<Long>()
        screen { SeekBar(120_000L, { 60_000L }, { seeks += it }, showTimes = false) }
        host.performTouchInput {
            down(0, point(200f, 36f))
            down(1, point(280f, 200f))
            moveTo(1, point(600f, 200f))
            up(1)
            up(0)
        }
        rule.runOnIdle {
            assertEquals(emptyList<Long>(), seeks)
            assertEquals(listOf(EdgeAction.Prev), actions)
        }
    }

    @Test fun horizontalDragAfterVerticalMove_seeksOnceAndBlocksTwoFingerSwipe() {
        val seeks = mutableListOf<Long>()
        screen { SeekBar(120_000L, { 60_000L }, { seeks += it }, showTimes = false) }
        host.performTouchInput {
            down(0, point(400f, 16f))
            moveTo(0, point(400f, 56f))
            down(1, point(600f, 200f))
            moveTo(0, point(376f, 56f))
            moveTo(1, point(280f, 200f))
        }
        rule.runOnIdle { assertEquals(emptyList<Long>(), seeks) }
        finishSwipe()
        rule.runOnIdle {
            assertEquals(1, seeks.size)
            assertTrue(seeks.single() in 1L until 60_000L)
            assertEquals(emptyList<EdgeAction>(), actions)
        }
    }

    @Test fun seekDragWithSecondFinger_seekFingerUpFirst_doesNotSwitchToNext() =
        dragWithSecondFinger(seekUpFirst = true)

    @Test fun seekDragWithSecondFinger_otherFingerUpFirst_doesNotSwitchToPrevious() =
        dragWithSecondFinger(seekUpFirst = false)

    private fun dragWithSecondFinger(seekUpFirst: Boolean) {
        val seeks = mutableListOf<Long>()
        val expected = if (seekUpFirst) 0L else 120_000L
        screen { SeekBar(120_000L, { 60_000L }, { seeks += it }, showTimes = false) }
        host.performTouchInput {
            down(0, point(400f, 36f))
            moveTo(0, point(if (seekUpFirst) 300f else 500f, 36f))
        }
        host.performTouchInput {
            down(1, point(400f, 200f))
            val end = if (seekUpFirst) 1f else width - 1f
            moveTo(0, Offset(end, 36f * density))
            moveTo(1, Offset(end, 200f * density))
        }
        rule.runOnIdle { assertEquals(emptyList<Long>(), seeks) }
        host.performTouchInput { up(if (seekUpFirst) 0 else 1) }
        rule.runOnIdle { assertEquals(emptyList<EdgeAction>(), actions) }
        host.performTouchInput { up(if (seekUpFirst) 1 else 0) }
        rule.runOnIdle {
            assertEquals(listOf(expected), seeks)
            assertEquals(emptyList<EdgeAction>(), actions)
        }
        rule.onNodeWithTag("progress").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
            up()
        }
        rule.runOnIdle { assertEquals(listOf(expected, 120_000L), seeks) }
        startSwipe(200f, 80f)
        finishSwipe()
        rule.runOnIdle { assertEquals(listOf(EdgeAction.Next), actions) }
    }

    private val edited = BoardLayout(left = BoardWidget.Rain)
    private val attempts = mutableListOf<BoardLayout>()

    private fun editor(save: suspend () -> Unit) {
        lateinit var open: () -> Unit
        screen {
            val draft = rememberBoardDraft(index, "set$index")
            open = { draft.value = BoardDraft(edited, rightSlot = false) }
            Box(Modifier.size(800.dp), contentAlignment = Alignment.CenterEnd) {
                draft.value?.let { current ->
                    Box(Modifier.size(500.dp, 800.dp)) {
                        BoardEditor(current, BoardLayout(), onChange = { draft.value = it },
                            onClose = { draft.value = null }, onSave = {
                                attempts += it
                                save()
                            })
                    }
                }
            }
        }
        update { open() }
        rule.onNodeWithTag("board_editor").assertExists()
    }

    @Test fun pendingBoardSave_blocksEditorSwipeAndHomeSwipeReleasedAfterSuccess() {
        val gate = CompletableDeferred<Unit>()
        editor { gate.await() }
        rule.onNodeWithText("完了").performClick()
        rule.onNodeWithText("保存中").assertIsNotEnabled()
        startSwipe(700f, 500f)
        finishSwipe()
        rule.runOnIdle { assertEquals(emptyList<EdgeAction>(), actions) }
        // ホームの編集領域外で触れたまま、保存成功でエディタが消える。
        startSwipe(80f, 200f)
        update { gate.complete(Unit) }
        rule.onNodeWithTag("board_editor").assertDoesNotExist()
        finishSwipe()
        rule.runOnIdle {
            assertEquals(emptyList<EdgeAction>(), actions)
            assertEquals(listOf(edited), attempts)
        }
        startSwipe(80f, 200f)
        finishSwipe()
        rule.runOnIdle { assertEquals(listOf(EdgeAction.Prev), actions) }
    }

    @Test fun boardSaveFailureDuringSwipe_keepsDraftAndBlocksSwipeThroughRetry() {
        val first = CompletableDeferred<Unit>()
        val retry = CompletableDeferred<Unit>()
        editor { if (attempts.size == 1) first.await() else retry.await() }
        rule.onNodeWithText("完了").performClick()
        rule.onNodeWithText("保存中").assertIsNotEnabled()
        startSwipe(700f, 500f)
        update { first.completeExceptionally(IOException()) }
        rule.onNodeWithText("再試行").assertIsEnabled()
        rule.onNodeWithText("取消").assertIsEnabled()
        finishSwipe()
        rule.runOnIdle { assertEquals(emptyList<EdgeAction>(), actions) }
        rule.onNodeWithText("再試行").performClick()
        rule.onNodeWithText("保存中").assertIsNotEnabled()
        startSwipe(80f, 200f)
        finishSwipe()
        update {
            assertEquals(emptyList<EdgeAction>(), actions)
            assertEquals(listOf(edited, edited), attempts)
            retry.complete(Unit)
        }
        rule.onNodeWithTag("board_editor").assertDoesNotExist()
        startSwipe(200f, 80f)
        finishSwipe()
        rule.runOnIdle { assertEquals(listOf(EdgeAction.Next), actions) }
    }

    @Test fun boardSaveStartedAndCancelledBetweenTouchEvents_onlyBlocksThatSwipe() {
        val gate = CompletableDeferred<Unit>()
        editor { gate.await() }
        startSwipe(80f, 200f)
        rule.onNodeWithText("完了").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("保存中").assertIsNotEnabled()
        update { gate.cancel() }
        rule.onNodeWithText("完了").assertIsEnabled()
        finishSwipe()
        rule.runOnIdle { assertEquals(emptyList<EdgeAction>(), actions) }
        startSwipe(500f, 700f)
        finishSwipe()
        rule.runOnIdle { assertEquals(listOf(EdgeAction.Prev), actions) }
        rule.onNodeWithTag("board_editor").assertDoesNotExist()
    }

    @Test fun externalSetChangeDuringSave_cancelsEditorAndAllowsNextSwipe() {
        val gate = CompletableDeferred<Unit>()
        var finished = false
        editor {
            try {
                gate.await()
            } finally {
                finished = true
            }
        }
        rule.onNodeWithText("完了").performClick()
        rule.onNodeWithText("保存中").assertIsNotEnabled()
        rule.runOnIdle { assertEquals(listOf(edited), attempts) }
        startSwipe(80f, 200f)
        update { index++ }
        rule.onNodeWithTag("board_editor").assertDoesNotExist()
        rule.runOnIdle { assertTrue(finished) }
        finishSwipe()
        rule.runOnIdle { assertEquals(emptyList<EdgeAction>(), actions) }
        startSwipe(200f, 80f)
        finishSwipe()
        rule.runOnIdle { assertEquals(listOf(EdgeAction.Next), actions) }
    }
}
