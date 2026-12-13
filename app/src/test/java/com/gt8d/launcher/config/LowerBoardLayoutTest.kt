package com.gt8d.launcher.config

import android.app.Application
import com.gt8d.launcher.config.BoardWidget.Calendar
import com.gt8d.launcher.config.BoardWidget.Empty
import com.gt8d.launcher.config.BoardWidget.Forecast
import com.gt8d.launcher.config.BoardWidget.Rain
import com.gt8d.launcher.config.BoardWidget.Weather
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LowerBoardLayoutTest {
    @get:Rule val folder = TemporaryFolder()

    private val original = ConfigCodec.decode(currentConfigFixture)!!

    private fun withLayout(fields: String) = currentConfigFixture.dropLast(1) + ""","boardLayout":{$fields}}"""

    @Test fun versionThreeOmitsEachEmptyLowerSlotAndKeepsOldLayouts() {
        val lowerOnly = original.copy(boardLayout = BoardLayout(lowerRight = Forecast))
        val lowerOnlyJson = withLayout(
            """"wide":false,"left":"Weather","right":"Calendar","single":"Weather","lowerRight":"Forecast"""",
        )
        assertEquals(lowerOnly, ConfigCodec.decode(lowerOnlyJson))
        assertEquals(Json.parseToJsonElement(lowerOnlyJson), Json.parseToJsonElement(ConfigCodec.encode(lowerOnly)))

        val fields = """"wide":false,"left":"Rain","right":"Calendar","single":"Forecast""""
        val upper = BoardLayout(left = Rain, right = Calendar, single = Forecast)
        for ((layout, extra) in listOf(
            upper to "",
            upper.copy(lowerLeft = Weather) to ""","lowerLeft":"Weather"""",
            upper.copy(lowerRight = Rain) to ""","lowerRight":"Rain"""",
            upper.copy(lowerLeft = Weather, lowerRight = Rain) to ""","lowerLeft":"Weather","lowerRight":"Rain"""",
        )) {
            val expected = original.copy(boardLayout = layout)
            val json = withLayout(fields + extra)
            assertEquals(expected, ConfigCodec.decode(json))
            assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(ConfigCodec.encode(expected)))
        }
    }

    @Test fun switchingModesRetainsBothRowsAndRestoresThemFromLastGood() = runTest {
        val dir = folder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        fun repository() = ConfigRepository(file) { setOf("a", "b") }
        val layout = BoardLayout(left = Rain, right = Calendar, single = Forecast, lowerLeft = Rain, lowerRight = Weather)
        val paired = original.copy(boardEnabled = true, boardLayout = layout)
        val wide = paired.copy(boardLayout = layout.copy(wide = true))
        val repo = repository()
        repo.update { it.copy(boardEnabled = true, boardLayout = layout) }
        assertEquals(paired, ConfigCodec.decode(file.readText()))
        repo.update { it.copy(boardLayout = it.boardLayout.copy(wide = true)) }
        val reopened = repository()
        assertEquals(wide, reopened.config.first())
        reopened.update { it.copy(boardLayout = it.boardLayout.copy(wide = false)) }
        assertEquals(paired, repository().config.first())
        assertEquals(wide, ConfigCodec.decode(File(dir, "config.last-good.json").readText()))

        file.writeText("{ broken")
        assertEquals(wide, repository().config.first())
        assertEquals(wide, ConfigCodec.decode(file.readText()))
        assertEquals("{ broken", File(dir, "config.bak.json").readText())
    }

    @Test fun missingAndInvalidLowerSlotsRecoverIndependently() {
        val upper = BoardLayout(wide = true, left = Calendar, right = Rain, single = Empty)
        val fields = """"wide":true,"left":"Calendar","right":"Rain","single":"Empty""""
        for (bad in listOf("null", "1", "true", "[]", "{}", "\"Future\"", "\"rain\"")) {
            val leftBad = withLayout("""$fields,"lowerLeft":$bad,"lowerRight":"Rain"""")
            val rightBad = withLayout("""$fields,"lowerLeft":"Calendar","lowerRight":$bad""")
            assertEquals(bad, original.copy(boardLayout = upper.copy(lowerRight = Rain)), ConfigCodec.decode(leftBad))
            assertEquals(bad, original.copy(boardLayout = upper.copy(lowerLeft = Calendar)), ConfigCodec.decode(rightBad))
        }
        val brokenUpper = withLayout(""""left":{},"right":"Weather","lowerRight":"Forecast"""")
        val recovered = BoardLayout(left = Empty, right = Weather, lowerRight = Forecast)
        assertEquals(original.copy(boardLayout = recovered), ConfigCodec.decode(brokenUpper))
    }

    @Test fun duplicateWidgetsKeepTheLeftSlotInEachRowIndependently() {
        val json = withLayout(
            """"left":"Rain","right":"Rain","single":"Rain","lowerLeft":"Rain","lowerRight":"Rain"""",
        )
        val layout = BoardLayout(left = Rain, right = Empty, single = Rain, lowerLeft = Rain, lowerRight = Empty)
        assertEquals(original.copy(boardLayout = layout), ConfigCodec.decode(json))
    }

    @Test fun lowerRowReadsAndWritesOnlyItsTwoSlotsEvenInWideMode() {
        val wide = BoardLayout(wide = true, single = Forecast, lowerLeft = Rain, lowerRight = Calendar)
        assertEquals(BoardLayout(left = Rain, right = Calendar), wide.lowerRow)
        val row = BoardLayout(wide = true, left = Empty, right = Weather, single = Rain, lowerLeft = Forecast)
        assertEquals(wide.copy(lowerLeft = Empty, lowerRight = Weather), wide.withLowerRow(row))
        assertEquals(wide.copy(single = Calendar), wide.place(false, Calendar))
    }

    @Test fun selectingAndSwappingWidgetsAffectsOnlyTheEditedRow() {
        val layout = BoardLayout(single = Forecast, lowerLeft = Rain, lowerRight = Calendar)
        assertEquals(layout.copy(left = Rain), layout.place(false, Rain))
        assertEquals(layout.copy(left = Calendar, right = Weather), layout.place(false, Calendar))
        val swapped = layout.copy(lowerLeft = Calendar, lowerRight = Rain)
        assertEquals(swapped, layout.withLowerRow(layout.lowerRow.swapped()))
        assertEquals(swapped, layout.withLowerRow(layout.lowerRow.place(true, Rain)))
        assertEquals(swapped, layout.withLowerRow(layout.lowerRow.place(false, Calendar)))
        assertEquals(layout.copy(lowerLeft = Weather), layout.withLowerRow(layout.lowerRow.place(false, Weather)))
        val cleared = layout.withLowerRow(layout.lowerRow.place(true, Empty).place(false, Empty))
        assertEquals(layout.copy(lowerLeft = Empty, lowerRight = Empty), cleared)
        assertFalse(cleared.hasLowerRow)
    }

    @Test fun onlyVisibleWeatherWidgetsRequireWeather() {
        val base = BoardLayout(left = Calendar, right = Empty, single = Calendar)
        assertFalse(base.hasLowerRow)
        assertFalse(base.needsWeatherFor(idle = true))
        val calendar = base.copy(lowerRight = Calendar)
        assertTrue(calendar.hasLowerRow)
        assertFalse(calendar.needsWeatherFor(idle = true))
        for (widget in listOf(Weather, Rain, Forecast)) {
            for (layout in listOf(base.copy(lowerLeft = widget), base.copy(lowerRight = widget))) {
                assertTrue(layout.hasLowerRow)
                assertFalse(layout.needsWeather)
                assertFalse(layout.needsWeatherFor(idle = false))
                assertTrue(layout.needsWeatherFor(idle = true))
                val wide = layout.copy(wide = true)
                assertFalse(wide.hasLowerRow)
                assertFalse(wide.needsWeatherFor(idle = false))
                assertFalse(wide.needsWeatherFor(idle = true))
            }
            for (idle in listOf(false, true)) {
                val upper = base.copy(right = widget)
                assertTrue(upper.needsWeatherFor(idle))
                assertFalse(upper.copy(wide = true).needsWeatherFor(idle))
                val single = base.copy(single = widget)
                assertFalse(single.needsWeatherFor(idle))
                assertTrue(single.copy(wide = true).needsWeatherFor(idle))
            }
        }
    }

    @Test fun versionThreeOmitsEachDefaultLowerWideFieldIndependently() {
        val fields = """"wide":false,"left":"Weather","right":"Calendar","single":"Weather""""
        for ((layout, extra) in listOf(
            BoardLayout(lowerWide = true) to ""","lowerWide":true""",
            BoardLayout(lowerSingle = Rain) to ""","lowerSingle":"Rain"""",
            BoardLayout(lowerWide = true, lowerSingle = Rain) to ""","lowerWide":true,"lowerSingle":"Rain"""",
        )) {
            val expected = original.copy(boardLayout = layout)
            val json = withLayout(fields + extra)
            assertEquals(expected, ConfigCodec.decode(json))
            assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(ConfigCodec.encode(expected)))
        }
    }

    @Test fun reopeningAfterModeChangesKeepsHiddenLowerLayouts() = runTest {
        val file = File(folder.newFolder(), "config.json").apply { writeText(currentConfigFixture) }
        fun repository() = ConfigRepository(file) { setOf("a", "b") }
        val layout = BoardLayout(
            left = Calendar, right = Rain, single = Forecast,
            lowerLeft = Rain, lowerRight = Weather, lowerWide = true, lowerSingle = Rain,
        )
        val config = original.copy(boardEnabled = true, boardLayout = layout)
        val repo = repository()
        repo.update { config }
        val reopened = repository()
        assertEquals(config, reopened.config.first())
        reopened.update { it.copy(boardLayout = it.boardLayout.copy(lowerWide = false)) }
        val paired = repository()
        assertEquals(config.copy(boardLayout = layout.copy(lowerWide = false)), paired.config.first())
        paired.update { it.copy(boardLayout = it.boardLayout.copy(wide = true, lowerWide = true)) }
        val upperOnly = repository()
        assertEquals(config.copy(boardLayout = layout.copy(wide = true)), upperOnly.config.first())
        upperOnly.update { it.copy(boardLayout = it.boardLayout.copy(wide = false)) }
        assertEquals(config, repository().config.first())

        file.writeText("{ broken")
        assertEquals(config.copy(boardLayout = layout.copy(wide = true)), repository().config.first())
    }

    @Test fun invalidLowerWideFieldsRecoverWithoutClearingOtherSlots() {
        val fields = """"left":"Calendar","right":"Rain","single":"Forecast","lowerLeft":"Rain","lowerRight":"Weather""""
        val layout = BoardLayout(left = Calendar, right = Rain, single = Forecast, lowerLeft = Rain, lowerRight = Weather)
        for (bad in listOf("null", "1", "[]", "{}", "\"true\"", "\"Future\"")) {
            val json = withLayout("""$fields,"lowerWide":$bad,"lowerSingle":"Rain"""")
            assertEquals(bad, original.copy(boardLayout = layout.copy(lowerSingle = Rain)), ConfigCodec.decode(json))
        }
        for (bad in listOf("null", "1", "true", "[]", "{}", "\"Future\"", "\"rain\"")) {
            val json = withLayout("""$fields,"lowerWide":true,"lowerSingle":$bad""")
            assertEquals(bad, original.copy(boardLayout = layout.copy(lowerWide = true)), ConfigCodec.decode(json))
        }
    }

    @Test fun swappingEitherPairKeepsBothWidePlacements() {
        val layout = BoardLayout(
            single = Forecast, lowerLeft = Rain, lowerRight = Calendar,
            lowerWide = true, lowerSingle = Weather,
        )
        assertEquals(BoardLayout(wide = true, single = Weather), layout.lowerRow)
        assertEquals(layout.copy(left = Calendar, right = Weather), layout.swapped())
        val pair = layout.copy(lowerWide = false).lowerRow
        assertEquals(BoardLayout(left = Rain, right = Calendar), pair)
        val swapped = layout.withLowerRow(pair.swapped())
        assertEquals(layout.copy(lowerLeft = Calendar, lowerRight = Rain), swapped)
        assertEquals(layout.lowerRow, swapped.lowerRow)
        assertEquals(pair.swapped(), swapped.copy(lowerWide = false).lowerRow)
    }

    @Test fun onlyTheVisibleLowerModeCanRequireWeather() {
        val base = BoardLayout(left = Calendar, right = Empty, single = Calendar, lowerWide = true)
        for (widget in listOf(Weather, Rain, Forecast)) {
            val wide = base.copy(lowerSingle = widget)
            assertTrue(wide.hasLowerRow)
            assertTrue(wide.needsWeatherFor(idle = true))
            assertFalse(wide.needsWeatherFor(idle = false))
            for (hidden in listOf(
                wide.copy(wide = true),
                wide.copy(lowerWide = false),
                base.copy(lowerLeft = widget),
            )) {
                assertFalse(hidden.hasLowerRow)
                assertFalse(hidden.needsWeatherFor(idle = true))
                assertFalse(hidden.needsWeatherFor(idle = false))
            }
            for (calendar in listOf(
                base.copy(lowerRight = widget, lowerSingle = Calendar),
                wide.copy(lowerWide = false, lowerLeft = Calendar),
            )) {
                assertTrue(calendar.hasLowerRow)
                assertFalse(calendar.needsWeatherFor(idle = true))
            }
        }
    }
}
