package com.gt8d.launcher.config

import com.gt8d.launcher.config.BoardWidget.Calendar
import com.gt8d.launcher.config.BoardWidget.Empty
import com.gt8d.launcher.config.BoardWidget.Rain
import com.gt8d.launcher.config.BoardWidget.Weather
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardLayoutTest {
    private val original = ConfigCodec.decode(currentConfigFixture)!!
    private val enabled = original.copy(boardEnabled = true, boardTab = BoardTab.Sets)

    private fun withLayout(layout: String) = currentConfigFixture.dropLast(1) +
        ""","boardEnabled":true,"boardTab":"Sets","boardLayout":$layout}"""

    @Test fun missingLayoutPreservesLegacySettingsAndWireFormat() {
        assertEquals(BoardLayout(false, Weather, Calendar, Weather), original.boardLayout)
        assertEquals(Json.parseToJsonElement(currentConfigFixture), Json.parseToJsonElement(ConfigCodec.encode(original)))
        assertFalse("boardLayout" in Json.parseToJsonElement(ConfigCodec.encode(enabled)).jsonObject)
        for (version in 1..2) {
            val json = """{"version":$version,"screenSets":[],"homeApps":["a"],"panelApps":[],"dockApps":[],"idleApp":"a"}"""
            val migrated = ConfigCodec.decode(json)!!
            assertEquals(3, migrated.version)
            assertEquals(BoardLayout(), migrated.boardLayout)
            assertEquals(listOf("a"), migrated.homeApps)
            assertEquals(migrated, ConfigCodec.decode(ConfigCodec.encode(migrated)))
        }
    }

    @Test fun bothModesKeepInactiveSlotsAndAllowEmptyLayouts() {
        val layout = BoardLayout(true, Calendar, Rain, Empty)
        val json = Json.parseToJsonElement(ConfigCodec.encode(enabled.copy(boardLayout = layout))).jsonObject
        assertEquals(
            Json.parseToJsonElement("""{"wide":true,"left":"Calendar","right":"Rain","single":"Empty"}"""),
            json["boardLayout"],
        )
        for (wide in listOf(false, true)) {
            for (slots in listOf(layout, BoardLayout(left = Empty, right = Empty, single = Rain))) {
                val config = enabled.copy(boardLayout = slots.copy(wide = wide))
                assertEquals(config, ConfigCodec.decode(ConfigCodec.encode(config)))
            }
        }
    }

    @Test fun invalidLayoutOnlyResetsLayoutAndKeepsLegacyValidation() {
        for (bad in listOf("null", "1", "true", "[]", "\"Weather\"", "{}")) {
            assertEquals(bad, enabled, ConfigCodec.decode(withLayout(bad)))
        }
        val json = withLayout("null")
        assertNull(ConfigCodec.decode(json.replace("\"version\":3", "\"version\":4")))
        assertNull(ConfigCodec.decode(json.replace("\"panelView\":\"Sets\"", "\"panelView\":\"Unknown\"")))
    }

    @Test fun invalidFieldsRecoverIndependentlyWithoutDisplacingValidWidgets() {
        val cases = listOf(
            """{"wide":"true","left":"Rain","right":1,"single":"Future"}""" to BoardLayout(left = Rain),
            """{"wide":true,"left":{},"right":"Rain","single":"Calendar","extra":1}""" to
                BoardLayout(true, Weather, Rain, Calendar),
            """{"left":"unknown","right":"Weather","single":false}""" to BoardLayout(left = Empty, right = Weather),
            """{"left":"Calendar","right":null}""" to BoardLayout(left = Calendar, right = Empty),
            """{"right":"Weather"}""" to BoardLayout(left = Empty, right = Weather),
            """{"wide":true,"left":"Rain","right":"Rain","single":"Rain"}""" to BoardLayout(true, Rain, Empty, Rain),
        )
        for ((json, expected) in cases) {
            assertEquals(json, enabled.copy(boardLayout = expected), ConfigCodec.decode(withLayout(json)))
        }
    }

    @Test fun placingWidgetSwapsOnlyForAnOccupiedOppositeSlotWithTheSameWidget() {
        val layout = BoardLayout(single = Rain)
        val swapped = BoardLayout(false, Calendar, Weather, Rain)
        assertEquals(swapped, layout.swapped())
        assertEquals(swapped, layout.place(rightSlot = true, widget = Weather))
        assertEquals(swapped, layout.place(rightSlot = false, widget = Calendar))
        assertEquals(layout.copy(right = Rain), layout.place(true, Rain))
        val leftEmpty = layout.place(false, Empty)
        assertEquals(layout.copy(left = Empty), leftEmpty)
        assertEquals(layout.copy(left = Empty, right = Empty), leftEmpty.place(true, Empty))
    }

    @Test fun widePlacementTouchesOnlySingleAndSwapLeavesSingleAlone() {
        val wide = BoardLayout(wide = true, single = Rain)
        assertEquals(wide.copy(single = Calendar), wide.place(false, Calendar))
        assertEquals(wide.copy(single = Empty), wide.place(true, Empty))
        assertEquals(BoardLayout(true, Calendar, Weather, Rain), wide.swapped())
    }

    @Test fun onlyVisibleWeatherOrRainRequiresWeather() {
        val layout = BoardLayout(left = Calendar, right = Empty, single = Rain)
        assertFalse(layout.needsWeather)
        assertTrue(layout.copy(wide = true).needsWeather)
        assertTrue(layout.copy(left = Weather).needsWeather)
        assertTrue(layout.copy(right = Rain).needsWeather)
        assertTrue(BoardLayout(wide = true).needsWeather)
        assertFalse(BoardLayout(wide = true, single = Empty).needsWeather)
        assertFalse(BoardLayout(wide = true, single = Calendar).needsWeather)
    }
}
