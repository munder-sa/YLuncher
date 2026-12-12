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
class ForecastLayoutTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun savingAndReloadingVersionThreeKeepsActiveAndStoredSlots() = runTest {
        val file = File(folder.newFolder(), "config.json").apply { writeText(currentConfigFixture) }
        fun repository() = ConfigRepository(file) { setOf("a", "b") }
        var repo = repository()
        val original = repo.config.first()
        assertEquals(3, original.version)
        assertEquals(BoardLayout(false, Weather, Calendar, Weather), original.boardLayout)
        for (layout in listOf(
            BoardLayout(false, Forecast, Rain, Calendar),
            BoardLayout(false, Weather, Forecast, Forecast),
            BoardLayout(true, Calendar, Rain, Forecast),
            BoardLayout(true, Forecast, Empty, Calendar),
        )) {
            val expected = original.copy(boardEnabled = true, boardLayout = layout)
            repo.update { it.copy(boardEnabled = true, boardLayout = layout) }
            assertEquals(expected, ConfigCodec.decode(file.readText()))
            repo = repository()
            assertEquals(expected, repo.config.first())
        }
    }

    @Test fun unknownMissingAndDuplicateSlotsKeepValidForecast() {
        val original = ConfigCodec.decode(currentConfigFixture)!!
        for ((layout, expected) in listOf(
            """{"right":"Forecast","single":"Future"}""" to BoardLayout(right = Forecast),
            """{"wide":true,"left":"Future","single":"Forecast"}""" to BoardLayout(true, Weather, Calendar, Forecast),
            """{"left":"Forecast","right":"Forecast","single":"Forecast"}""" to
                BoardLayout(false, Forecast, Empty, Forecast),
        )) {
            val json = currentConfigFixture.dropLast(1) + ""","boardLayout":$layout}"""
            assertEquals(original.copy(boardLayout = expected), ConfigCodec.decode(json))
        }
    }

    @Test fun onlyVisibleForecastRequiresWeather() {
        val wideOnly = BoardLayout(left = Calendar, right = Empty, single = Forecast)
        assertFalse(wideOnly.needsWeather)
        assertTrue(wideOnly.copy(wide = true).needsWeather)
        for (pair in listOf(
            BoardLayout(left = Forecast, right = Calendar, single = Empty),
            BoardLayout(left = Empty, right = Forecast, single = Calendar),
        )) {
            assertTrue(pair.needsWeather)
            assertFalse(pair.copy(wide = true).needsWeather)
        }
    }
}
