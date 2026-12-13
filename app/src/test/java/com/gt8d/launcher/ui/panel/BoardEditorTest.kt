package com.gt8d.launcher.ui.panel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.config.ScreenSet
import com.gt8d.launcher.config.Slot
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.ui.theme.LauncherTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class BoardEditorTest {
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

    private val song = NowPlaying("music", "曲名", "歌手", null, 120_000L, playing = true, hasFavorite = false)
    private var state by mutableStateOf(PanelState(
        now = song, idleApp = null, panelApps = emptyList(), dockApps = emptyList(),
        dockStatus = DockStatus(false, false), showCar = false, needsPermission = false,
        placement = PanelPlacement.Right, currentSetIndex = 1,
        sets = listOf(ScreenSet("a", Slot.App("a"), Slot.Panel), ScreenSet("b", Slot.Panel, Slot.App("b"))),
    ))
    private val actions = PanelActions(
        onMediaAction = {}, onSeek = {}, onLaunch = {}, onAdd = {}, onHome = {}, onCar = {},
        onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {},
    )
    private var video by mutableStateOf(false)
    private var saved by mutableStateOf(BoardLayout())
    private val attempts = mutableListOf<BoardLayout>()
    private lateinit var dispatcher: OnBackPressedDispatcher
    private val restoration by lazy { StateRestorationTester(rule) }

    private fun panel(width: Int = 506, height: Int = 641, scale: Float = 1f, save: suspend () -> Unit = {}) {
        restoration.setContent {
            dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            LauncherTheme {
                CompositionLocalProvider(
                    LocalDensity provides Density(LocalDensity.current.density, scale),
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Box(Modifier.size(width.dp, height.dp)) {
                        EditableBoardPanel(
                            state, actions, BoardTab.Board, {}, remember { mutableIntStateOf(0) }, saved,
                            onSave = { value ->
                                attempts += value
                                save()
                                saved = value
                            },
                        ) { edit ->
                            MusicBoard(state, actions, video, BoardControls(true, true, true, true, true),
                                state.now?.title, layout = saved, onEdit = edit)
                        }
                    }
                }
            }
        }
    }

    private fun node(tag: String) = rule.onNodeWithTag(tag)
    private fun bounds(tag: String) = node(tag).fetchSemanticsNode().boundsInRoot
    private fun click(text: String) = rule.onNodeWithText(text).performClick()
    private fun edit() = node("board_edit").assertContentDescriptionEquals("ウィジェットを編集")
        .assertIsDisplayed().assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp).performClick()
    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }
    private fun back() = update { dispatcher.onBackPressed() }

    @Test fun idleOffersFourCornersAndSwapsOnlyWithinTheChosenRow() {
        state = state.copy(now = null)
        panel()
        edit()
        val lowerLeft = node("board_slot_lower_left")
        val lowerRight = node("board_slot_lower_right")
        node("board_slot_left").assertIsSelected().assertTextContains("上段左・選択中")
        lowerLeft.assertIsNotSelected().assertTextContains("空き")
        lowerRight.assertIsNotSelected().assertTextContains("空き")
        rule.onNodeWithText("下段は待機時のみ", substring = true).assertIsDisplayed()
        for (tag in listOf("board_slot_left", "board_slot_right", "board_slot_lower_left",
            "board_slot_lower_right", "board_pick_weather", "board_pick_calendar", "board_pick_rain",
            "board_pick_forecast", "board_pick_empty")) {
            node(tag).assertIsDisplayed().assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
        }
        assertTrue(bounds("board_slot_left").bottom < bounds("board_slot_lower_left").top)
        assertTrue(bounds("board_slot_lower_left").right < bounds("board_slot_lower_right").left)
        assertTrue(bounds("board_pick_empty").bottom < rule.onNodeWithText("完了").fetchSemanticsNode().boundsInRoot.top)
        lowerLeft.performClick()
        lowerLeft.assertIsSelected().assertTextContains("下段左・選択中")
        node("board_slot_left").assertIsNotSelected()
        node("board_pick_weather").performClick()
        lowerRight.performClick()
        node("board_pick_calendar").performClick()
        node("board_pick_weather").performClick()
        lowerLeft.assertIsNotSelected().assertTextContains("カレンダー")
        lowerRight.assertIsSelected().assertTextContains("天気")
        node("board_slot_left").assertTextContains("天気")
        node("board_slot_right").assertTextContains("カレンダー")
        rule.onNodeWithContentDescription("下段の左右を入れ替え")
            .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp).performClick()
        lowerLeft.assertTextContains("天気")
        lowerRight.assertIsSelected().assertTextContains("カレンダー")
        rule.onNodeWithContentDescription("左右を入れ替え").performClick()
        lowerRight.assertIsSelected().assertTextContains("カレンダー")
        node("board_pick_empty").performClick()
        lowerRight.assertIsSelected().assertTextContains("空き")
        assertTrue(attempts.isEmpty())
        click("完了")
        val expected = BoardLayout(left = BoardWidget.Calendar, right = BoardWidget.Weather,
            lowerLeft = BoardWidget.Weather)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
    }

    @Test fun lowerSelectionSurvivesPlaybackRecreationAndWideEditsWithoutOverwritingEitherRow() {
        state = state.copy(now = null)
        panel()
        edit()
        node("board_slot_lower_left").performClick()
        node("board_pick_calendar").performClick()
        node("board_slot_lower_right").performClick()
        node("board_pick_forecast").performClick()
        update { state = state.copy(now = song) }
        node("board_slot_lower_right").assertIsSelected().assertTextContains("天気＋降雨")
        click("横長")
        node("board_slot_lower_left").assertDoesNotExist()
        node("board_slot_lower_right").assertDoesNotExist()
        rule.onNodeWithContentDescription("下段の左右を入れ替え").assertDoesNotExist()
        node("board_pick_rain").performClick()
        restoration.emulateSavedInstanceStateRestore()
        node("board_slot_single").assertIsSelected().assertTextContains("降雨予報")
        click("2枠")
        node("board_slot_lower_left").assertTextContains("カレンダー")
        node("board_slot_lower_right").assertIsSelected().assertTextContains("天気＋降雨")
        node("board_pick_forecast").assertIsSelected()
        click("横長")
        click("完了")
        val expected = BoardLayout(wide = true, single = BoardWidget.Rain,
            lowerLeft = BoardWidget.Calendar, lowerRight = BoardWidget.Forecast)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
        node("board_play").assertIsDisplayed()
        update { state = state.copy(now = null) }
        edit()
        click("2枠")
        node("board_slot_lower_right").assertTextContains("天気＋降雨")
        click("取消")
        assertEquals(listOf(expected), attempts)
    }

    @Test fun playbackStartProtectsLowerRowEvenAfterGoingIdleAndRestoring() {
        saved = BoardLayout(lowerLeft = BoardWidget.Forecast, lowerRight = BoardWidget.Rain)
        panel()
        edit()
        node("board_slot_lower_left").assertDoesNotExist()
        node("board_slot_lower_right").assertDoesNotExist()
        node("board_pick_rain").performClick()
        update { state = state.copy(now = null) }
        restoration.emulateSavedInstanceStateRestore()
        node("board_slot_lower_left").assertDoesNotExist()
        node("board_slot_lower_right").assertDoesNotExist()
        node("board_slot_left").assertIsSelected().assertTextContains("降雨予報")
        click("完了")
        val expected = BoardLayout(left = BoardWidget.Rain, lowerLeft = BoardWidget.Forecast,
            lowerRight = BoardWidget.Rain)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
        edit()
        node("board_slot_lower_left").assertTextContains("天気＋降雨")
        node("board_slot_lower_right").assertTextContains("降雨予報")
        click("完了")
        assertEquals(listOf(expected), attempts)
    }

    @Test fun lowerDraftIsDiscardedOnCancelBackAndSetChangeAndRetainedOnSaveFailure() {
        state = state.copy(placement = PanelPlacement.Left, now = null)
        panel(width = 320, height = 388, scale = 1.3f) {
            if (attempts.size == 1) throw java.io.IOException()
        }
        fun changeLower() {
            edit()
            node("board_slot_lower_left").performScrollTo().assertTextContains("空き")
                .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
            assertTrue(bounds("board_slot_lower_left").right < bounds("board_slot_lower_right").left)
            node("board_slot_lower_right").performScrollTo().assertTextContains("空き")
                .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp).performClick()
            node("board_pick_forecast").performScrollTo().performClick()
            node("board_slot_lower_right").assertIsSelected().assertTextContains("天気＋降雨")
            rule.onNodeWithText("完了").assertIsDisplayed().assertHeightIsAtLeast(72.dp)
        }
        changeLower()
        click("取消")
        changeLower()
        back()
        changeLower()
        update { state = state.copy(currentSetIndex = 2) }
        node("board_editor").assertDoesNotExist()
        changeLower()
        assertTrue(attempts.isEmpty())
        click("完了")
        rule.onNodeWithText("配置を保存できませんでした").assertIsDisplayed()
        node("board_slot_lower_right").assertIsSelected().assertTextContains("天気＋降雨")
        assertEquals(BoardLayout(), saved)
        click("再試行")
        val expected = BoardLayout(lowerRight = BoardWidget.Forecast)
        assertEquals(listOf(expected, expected), attempts)
        assertEquals(expected, saved)
    }

    @Test fun lowerShortcutChecksLivePlaybackOnlyAtEntryAndRejectsWideMode() {
        state = state.copy(now = null)
        var idle = false
        var checks = 0
        lateinit var lower: (Boolean) -> Unit
        lateinit var upper: (Boolean) -> Unit
        rule.setContent {
            LauncherTheme {
                EditableBoardPanel(state, actions, BoardTab.Board, {}, layout = saved, onSave = { attempts += it },
                    canEditLower = {
                        checks++
                        idle
                    }) { edit ->
                    lower = LocalEditLowerSlot.current
                    upper = edit
                }
            }
        }
        rule.runOnIdle { assertEquals(0, checks) }
        update { lower(true) }
        node("board_editor").assertDoesNotExist()
        update { upper(true) }
        node("board_slot_right").assertIsSelected()
        node("board_slot_lower_right").assertDoesNotExist()
        click("取消")
        update {
            idle = true
            lower(true)
        }
        node("board_slot_lower_right").assertIsSelected()
        node("board_pick_rain").performClick()
        assertEquals(3, checks)
        click("取消")
        update { lower(false) }
        node("board_slot_lower_left").assertIsSelected()
        click("取消")
        update { saved = saved.copy(wide = true) }
        update { lower(false) }
        node("board_editor").assertDoesNotExist()
        assertTrue(attempts.isEmpty())
    }

    @Test fun oldSevenFieldDraftRestoresOnlyItsOriginalSetAndPreservesSavedLowerRow() {
        val values = listOf(1, "a", false, "Rain", "Calendar", "Forecast", true)
        assertNull(restoreBoardDraft(2, "a", values))
        assertNull(restoreBoardDraft(1, "b", values))
        assertNull(restoreBoardDraft(1, "a", values + "Empty"))
        assertNull(restoreBoardDraft(1, "a", values + listOf("Unknown", "Rain", true, true)))
        val draft = checkNotNull(restoreBoardDraft(1, "a", values))
        saved = BoardLayout(lowerLeft = BoardWidget.Calendar, lowerRight = BoardWidget.Rain)
        rule.setContent {
            LauncherTheme {
                BoardEditor(draft, saved, onChange = {}, onClose = {}, onSave = { attempts += it })
            }
        }
        node("board_slot_right").assertIsSelected()
        node("board_slot_lower_left").assertDoesNotExist()
        click("完了")
        assertEquals(listOf(saved.copy(left = BoardWidget.Rain, single = BoardWidget.Forecast)), attempts)
    }

    @Test fun pencilFollowsPlaybackAndEditingReplacesTheWholePanelUntilCancelled() {
        panel()
        assertTrue(bounds("board_clock").right <= bounds("board_edit").left)
        assertTrue(bounds("board_edit").right <= bounds("board_expand").left)
        node("board_expand").performClick()
        node("board_edit").assertDoesNotExist()
        node("board_expand").performClick()
        edit()
        rule.onNodeWithText("ウィジェット編集").assertIsDisplayed()
        for (tag in listOf("music_board", "board_play", "board_tabs", "dock")) {
            node(tag).assertDoesNotExist()
        }
        node("board_slot_left").assertIsSelected()
        node("board_slot_right").performClick()
        node("board_pick_rain").performClick()
        update {
            state = state.copy(now = song.copy(title = "動画"))
            video = true
        }
        node("board_slot_right").assertIsSelected().assertTextContains("降雨予報")
        click("取消")
        node("board_video").assertIsDisplayed()
        assertTrue(bounds("board_clock").right <= bounds("board_edit").left)
        edit()
        node("board_slot_right").assertTextContains("カレンダー")
        node("board_pick_empty").performClick()
        update { state = state.copy(now = null) }
        node("board_slot_left").assertTextContains("空き")
        back()
        node("board_weather").assertIsDisplayed()
        node("dock").assertIsDisplayed()
        node("board_tabs").assertIsDisplayed()
        assertTrue(bounds("board_clock").right <= bounds("board_edit").left)
        edit()
        node("board_slot_left").assertTextContains("天気")
        click("完了")
        node("board_editor").assertDoesNotExist()
        assertTrue(attempts.isEmpty())
    }

    @Test fun oppositeChoiceSwapsAndSwapButtonKeepsSelectionAndRestoresOriginalWithoutWriting() {
        panel()
        edit()
        node("board_pick_calendar").performClick()
        node("board_slot_left").assertIsSelected().assertTextContains("カレンダー")
        node("board_slot_right").assertTextContains("天気")
        rule.onNodeWithContentDescription("左右を入れ替え")
            .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp).performClick()
        node("board_slot_left").assertIsSelected().assertTextContains("天気")
        node("board_slot_right").assertTextContains("カレンダー")
        click("完了")
        node("music_board").assertIsDisplayed()
        assertTrue(attempts.isEmpty())
    }

    @Test fun modesRetainIndependentPlacementsAndSavingWideWritesBothOnce() {
        panel()
        edit()
        node("board_slot_right").performClick()
        node("board_pick_rain").performClick()
        click("横長")
        node("board_slot_left").assertDoesNotExist()
        node("board_slot_right").assertDoesNotExist()
        node("board_slot_single").assertIsSelected().assertTextContains("天気")
        node("board_pick_calendar").performClick()
        click("2枠")
        node("board_slot_right").assertIsSelected().assertTextContains("降雨予報")
        node("board_slot_left").assertTextContains("天気")
        click("横長")
        node("board_slot_single").assertTextContains("カレンダー")
        assertTrue(attempts.isEmpty())
        click("完了")
        node("board_date").assertIsDisplayed()
        node("board_weather").assertDoesNotExist()
        assertEquals(listOf(BoardLayout(wide = true, right = BoardWidget.Rain, single = BoardWidget.Calendar)), attempts)
        edit()
        rule.onNodeWithText("横長").assertIsSelected()
        node("board_slot_single").assertTextContains("カレンダー")
    }

    @Test fun addOpensTheEmptySlotInBothPlayerLayouts() {
        panel()
        edit()
        node("board_slot_right").performClick()
        node("board_pick_empty").performClick()
        click("完了")
        val add = hasClickAction() and (hasText("追加", substring = true) or
            hasContentDescription("追加", substring = true))
        rule.onNode(add).performScrollTo().performClick()
        node("board_slot_right").assertIsSelected().assertTextContains("空き")
        node("board_pick_rain").performClick()
        node("board_slot_left").performClick()
        node("board_pick_empty").performClick()
        click("完了")
        update { state = state.copy(now = null) }
        rule.onNode(add).performScrollTo().performClick()
        node("board_slot_left").assertIsSelected().assertTextContains("空き")
        node("board_slot_right").assertTextContains("降雨予報")
        click("横長")
        node("board_pick_empty").performClick()
        click("完了")
        rule.onNode(add).performScrollTo().performClick()
        node("board_slot_single").assertIsSelected().assertTextContains("空き")
        val pair = BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Rain)
        assertEquals(listOf(BoardLayout(right = BoardWidget.Empty), pair,
            pair.copy(wide = true, single = BoardWidget.Empty)), attempts)
    }

    @Test fun failureKeepsDraftForRetryOrCancellation() {
        panel { if (attempts.size != 2) throw java.io.IOException() }
        edit()
        node("board_pick_rain").performClick()
        click("完了")
        rule.onNodeWithText("配置を保存できませんでした").assertIsDisplayed()
        node("board_slot_left").assertIsSelected().assertTextContains("降雨予報")
        assertEquals(BoardLayout(), saved)
        click("再試行")
        node("board_editor").assertDoesNotExist()
        val changed = BoardLayout(left = BoardWidget.Rain)
        assertEquals(listOf(changed, changed), attempts)
        assertEquals(changed, saved)
        edit()
        node("board_pick_weather").performClick()
        click("完了")
        rule.onNodeWithText("再試行").assertIsDisplayed()
        click("取消")
        node("music_board").assertIsDisplayed()
        assertEquals(listOf(changed, changed, BoardLayout()), attempts)
        assertEquals(changed, saved)
    }

    @Test fun cancelledSaveDoesNotReportAnErrorOrLoseTheDraft() {
        panel { throw CancellationException() }
        edit()
        node("board_pick_empty").performClick()
        node("board_slot_right").performClick()
        node("board_pick_empty").performClick()
        click("完了")
        rule.onNodeWithText("配置を保存できませんでした").assertDoesNotExist()
        rule.onNodeWithText("完了").assertIsEnabled()
        node("board_slot_left").assertTextContains("空き")
        node("board_slot_right").assertIsSelected().assertTextContains("空き")
        assertEquals(listOf(BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Empty)), attempts)
        back()
        node("music_board").assertIsDisplayed()
        assertEquals(BoardLayout(), saved)
    }

    @Test fun doubleSubmitAndBackCannotInterruptPendingSave() {
        val gate = CompletableDeferred<Unit>()
        panel { gate.await() }
        edit()
        node("board_pick_rain").performClick()
        val submit = rule.onNodeWithText("完了").fetchSemanticsNode()
            .config[SemanticsActions.OnClick].action!!
        update {
            submit()
            submit()
            dispatcher.onBackPressed()
        }
        rule.onNodeWithText("保存中").assertIsNotEnabled()
        rule.onNodeWithText("取消").assertIsNotEnabled()
        node("board_pick_calendar").assertIsNotEnabled()
        back()
        node("board_slot_left").assertTextContains("降雨予報")
        val expected = BoardLayout(left = BoardWidget.Rain)
        assertEquals(listOf(expected), attempts)
        update { gate.complete(Unit) }
        node("board_editor").assertDoesNotExist()
        assertEquals(expected, saved)
        assertEquals(listOf(expected), attempts)
    }

    @Test fun recreationRestoresSelectionAndBothModesButSwitchingSetsDiscardsDraft() {
        panel()
        edit()
        node("board_slot_right").performClick()
        node("board_pick_rain").performClick()
        click("横長")
        node("board_pick_empty").performClick()
        restoration.emulateSavedInstanceStateRestore()
        node("board_slot_single").assertTextContains("空き")
        click("2枠")
        node("board_slot_right").assertIsSelected().assertTextContains("降雨予報")
        update { state = state.copy(currentSetIndex = 2) }
        node("board_editor").assertDoesNotExist()
        edit()
        node("board_slot_left").assertIsSelected()
        node("board_slot_right").assertTextContains("カレンダー")
        update { state = state.copy(sets = state.sets.reversed()) }
        node("board_editor").assertDoesNotExist()
        assertTrue(attempts.isEmpty())
    }

    @Test fun narrowLeftPanelWithLargeTextKeepsOrderAndReachableTouchTargets() {
        state = state.copy(placement = PanelPlacement.Left, now = null)
        panel(width = 405, height = 388, scale = 1.5f)
        edit()
        assertTrue(bounds("board_slot_left").right < bounds("board_slot_right").left)
        for (tag in listOf("board_slot_left", "board_slot_right", "board_pick_weather",
            "board_pick_calendar", "board_pick_rain", "board_pick_empty")) {
            node(tag).performScrollTo().assertIsDisplayed()
                .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
        }
        rule.onNodeWithText("完了").assertIsDisplayed().assertHeightIsAtLeast(72.dp)
        click("取消")
        node("music_board").assertIsDisplayed()
        assertTrue(attempts.isEmpty())
    }

    @Test fun forecastFollowsRainAndCancellingOnNarrowLeftPanelDiscardsTheChoice() {
        state = state.copy(placement = PanelPlacement.Left, now = null)
        panel(width = 320, height = 388, scale = 1.3f)
        edit()
        node("board_pick_forecast").performScrollTo().assertIsDisplayed()
            .assertTextContains("天気＋降雨").assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
        assertEquals(bounds("board_pick_rain").top, bounds("board_pick_forecast").top, 0f)
        assertTrue(bounds("board_pick_rain").right < bounds("board_pick_forecast").left)
        node("board_pick_forecast").performClick()
        node("board_pick_forecast").assertIsSelected()
        node("board_slot_left").assertTextContains("天気＋降雨")
        node("board_pick_empty").performScrollTo().assertTextContains("外す")
        assertTrue(bounds("board_pick_forecast").bottom < bounds("board_pick_empty").top)
        for (label in listOf("取消", "完了")) {
            rule.onNodeWithText(label).assertIsDisplayed().assertIsEnabled().assertHeightIsAtLeast(72.dp)
        }
        click("取消")
        assertTrue(attempts.isEmpty())
        edit()
        node("board_slot_left").assertTextContains("天気")
    }

    @Test fun forecastSwapsWithOppositeSlotAndSavesAlongsideWeather() {
        panel()
        edit()
        node("board_pick_forecast").performClick()
        node("board_slot_right").performClick()
        node("board_pick_forecast").performClick()
        node("board_slot_left").assertTextContains("カレンダー")
        node("board_slot_right").assertIsSelected().assertTextContains("天気＋降雨")
        rule.onNodeWithContentDescription("左右を入れ替え").performClick()
        node("board_slot_left").assertTextContains("天気＋降雨")
        node("board_slot_right").assertIsSelected().assertTextContains("カレンダー")
        node("board_pick_weather").performClick()
        click("完了")
        node("board_editor").assertDoesNotExist()
        assertEquals(listOf(BoardLayout(left = BoardWidget.Forecast, right = BoardWidget.Weather)), attempts)
        edit()
        node("board_pick_forecast").assertIsSelected()
        node("board_slot_right").assertTextContains("天気")
    }

    @Test fun forecastDraftRestoresBothModesAndFinishingWideKeepsThePair() {
        panel(width = 600)
        edit()
        node("board_slot_right").performClick()
        node("board_pick_forecast").performClick()
        click("横長")
        node("board_pick_forecast").performClick()
        restoration.emulateSavedInstanceStateRestore()
        node("board_slot_single").assertTextContains("天気＋降雨")
        node("board_pick_forecast").assertIsSelected()
        click("2枠")
        node("board_slot_right").assertIsSelected().assertTextContains("天気＋降雨")
        node("board_pick_rain").performClick()
        click("横長")
        node("board_slot_single").assertTextContains("天気＋降雨")
        assertTrue(attempts.isEmpty())
        click("完了")
        val expected = BoardLayout(wide = true, right = BoardWidget.Rain, single = BoardWidget.Forecast)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
        edit()
        node("board_slot_single").assertTextContains("天気＋降雨")
        click("2枠")
        node("board_slot_right").assertTextContains("降雨予報")
    }

    @Test fun minimumHeightKeepsActionsReachableEvenWhenSavingForecastFails() {
        val layout = BoardLayout(left = BoardWidget.Forecast)
        var closed = false
        rule.setContent {
            LauncherTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                    Box(Modifier.size(320.dp, 116.dp)) {
                        BoardEditor(BoardDraft(layout, false), saved, onChange = {}, onClose = { closed = true },
                            onSave = { throw java.io.IOException() })
                    }
                }
            }
        }
        fun action(label: String) = rule.onNodeWithText(label).assertIsDisplayed().assertIsEnabled()
            .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
        action("取消")
        action("完了").performClick()
        rule.onNodeWithText("配置を保存できませんでした").assertIsDisplayed()
        action("再試行")
        action("取消").performClick()
        assertTrue(closed)
    }

    @Test fun lowerWideKeepsAllThreePlacementsThroughSwitchingRecreationAndReopening() {
        state = state.copy(now = null)
        panel()
        edit()
        val pair = rule.onNodeWithText("2枠")
        val lowerWide = rule.onNodeWithText("下段横長")
        val wide = rule.onNodeWithText("横長")
        val lower = node("board_slot_lower_single")
        pair.assertIsSelected()
        lowerWide.assertIsNotSelected().assertIsDisplayed().assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
        val middle = lowerWide.fetchSemanticsNode().boundsInRoot
        val first = pair.fetchSemanticsNode().boundsInRoot
        val last = wide.fetchSemanticsNode().boundsInRoot
        assertTrue(first.right < middle.left && middle.right < last.left)
        assertEquals(first.top, middle.top, 0f)
        assertEquals(last.top, middle.top, 0f)
        node("board_slot_lower_left").performClick()
        node("board_pick_calendar").performClick()
        node("board_slot_lower_right").performClick()
        node("board_pick_rain").performClick()
        node("board_slot_right").performClick()
        lowerWide.performClick()
        pair.assertIsNotSelected()
        lowerWide.assertIsSelected()
        wide.assertIsNotSelected()
        node("board_slot_lower_left").assertDoesNotExist()
        node("board_slot_lower_right").assertDoesNotExist()
        rule.onNodeWithContentDescription("下段の左右を入れ替え").assertDoesNotExist()
        lower.assertIsDisplayed().assertHeightIsAtLeast(72.dp).assertIsSelected().assertTextContains("空き")
        assertEquals(bounds("board_slot_left").left, bounds("board_slot_lower_single").left, 0f)
        assertEquals(bounds("board_slot_right").right, bounds("board_slot_lower_single").right, 0f)
        node("board_pick_empty").assertIsSelected().assertIsNotEnabled()
        node("board_pick_forecast").performClick()
        node("board_slot_right").performClick()
        node("board_pick_calendar").assertIsSelected()
        node("board_pick_rain").performClick()
        lower.assertIsNotSelected().assertTextContains("天気＋降雨").performClick()
        node("board_pick_forecast").assertIsSelected().assertIsNotEnabled()
        node("board_pick_rain").assertIsEnabled().performClick()
        lower.assertIsSelected().assertTextContains("降雨予報")
        node("board_slot_right").assertTextContains("降雨予報")
        node("board_pick_forecast").performClick()
        wide.performClick()
        lower.assertDoesNotExist()
        wide.assertIsSelected()
        node("board_pick_weather").assertIsSelected()
        node("board_pick_calendar").performClick()
        pair.performClick()
        lower.assertDoesNotExist()
        node("board_slot_lower_left").assertTextContains("カレンダー")
        node("board_slot_lower_right").assertTextContains("降雨予報")
        lowerWide.performClick()
        update { state = state.copy(now = song) }
        restoration.emulateSavedInstanceStateRestore()
        lowerWide.assertIsSelected()
        lower.assertIsSelected().assertTextContains("天気＋降雨")
        node("board_pick_forecast").assertIsSelected()
        node("board_slot_right").assertTextContains("降雨予報")
        assertTrue(attempts.isEmpty())
        click("完了")
        val expected = BoardLayout(right = BoardWidget.Rain, single = BoardWidget.Calendar,
            lowerLeft = BoardWidget.Calendar, lowerRight = BoardWidget.Rain,
            lowerWide = true, lowerSingle = BoardWidget.Forecast)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
        update { state = state.copy(now = null) }
        edit()
        lowerWide.assertIsSelected()
        lower.assertTextContains("天気＋降雨")
        wide.performClick()
        node("board_slot_single").assertTextContains("カレンダー")
        pair.performClick()
        node("board_slot_lower_left").assertTextContains("カレンダー")
        node("board_slot_lower_right").assertTextContains("降雨予報")
        click("完了")
        assertEquals(listOf(expected, expected.copy(lowerWide = false)), attempts)
    }

    @Test fun removingLowerWideCanBeCancelledAndNeverClearsHiddenPairOnNarrowPanel() {
        state = state.copy(placement = PanelPlacement.Left, now = null)
        val original = BoardLayout(lowerLeft = BoardWidget.Rain, lowerRight = BoardWidget.Calendar,
            lowerWide = true, lowerSingle = BoardWidget.Forecast)
        saved = original
        panel(width = 320, height = 388, scale = 1.3f)
        fun removeLower() {
            edit()
            rule.onNodeWithText("下段横長").assertIsSelected().assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
            val lower = node("board_slot_lower_single")
            lower.performScrollTo().assertIsDisplayed().assertTextContains("天気＋降雨")
                .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp).performClick()
            node("board_pick_empty").performScrollTo().performClick()
            lower.assertIsSelected().assertTextContains("空き")
            node("board_pick_empty").assertIsSelected().assertIsNotEnabled()
        }
        removeLower()
        click("取消")
        assertTrue(attempts.isEmpty())
        assertEquals(original, saved)
        removeLower()
        click("完了")
        val expected = original.copy(lowerSingle = BoardWidget.Empty)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
        edit()
        node("board_slot_lower_single").assertTextContains("空き")
        click("2枠")
        node("board_slot_lower_left").assertTextContains("降雨予報")
        node("board_slot_lower_right").assertTextContains("カレンダー")
    }

    @Test fun playbackPairAndWideProtectAllFourSavedLowerFieldsAfterRecreation() {
        saved = BoardLayout(lowerLeft = BoardWidget.Calendar, lowerRight = BoardWidget.Weather,
            lowerWide = true, lowerSingle = BoardWidget.Forecast)
        panel()
        edit()
        rule.onNodeWithText("下段横長").assertDoesNotExist()
        rule.onNodeWithText("2枠").assertIsSelected()
        node("board_slot_lower_single").assertDoesNotExist()
        click("横長")
        node("board_pick_rain").performClick()
        click("2枠")
        node("board_pick_forecast").performClick()
        val latest = saved.copy(lowerLeft = BoardWidget.Weather, lowerRight = BoardWidget.Forecast,
            lowerSingle = BoardWidget.Calendar)
        update {
            saved = latest
            state = state.copy(now = null)
        }
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("下段横長").assertDoesNotExist()
        rule.onNodeWithText("2枠").assertIsSelected()
        node("board_slot_lower_single").assertDoesNotExist()
        node("board_slot_lower_left").assertDoesNotExist()
        node("board_slot_lower_right").assertDoesNotExist()
        node("board_slot_left").assertIsSelected().assertTextContains("天気＋降雨")
        click("完了")
        val expected = latest.copy(left = BoardWidget.Forecast, single = BoardWidget.Rain)
        assertEquals(listOf(expected), attempts)
        assertEquals(expected, saved)
        edit()
        rule.onNodeWithText("下段横長").assertIsSelected()
        node("board_slot_lower_single").assertTextContains("カレンダー")
    }

    @Test fun elevenFieldDraftDefaultsToLowerPairAndMalformedExtensionsAreRejected() {
        val values = listOf(1, "a", false, "Rain", "Calendar", "Forecast", true,
            "Weather", "Calendar", true, true)
        val layout = BoardLayout(left = BoardWidget.Rain, single = BoardWidget.Forecast,
            lowerLeft = BoardWidget.Weather, lowerRight = BoardWidget.Calendar)
        assertEquals(BoardDraft(layout, rightSlot = true, canEditLower = true, lowerSlot = true),
            restoreBoardDraft(1, "a", values))
        assertNull(restoreBoardDraft(1, "a", values + true))
        assertNull(restoreBoardDraft(1, "a", values + listOf("true", "Calendar")))
        assertNull(restoreBoardDraft(1, "a", values + listOf(true, "Unknown")))
    }
}
