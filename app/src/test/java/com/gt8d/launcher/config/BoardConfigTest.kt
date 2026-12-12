package com.gt8d.launcher.config

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class BoardConfigTest {
    private val original = ConfigCodec.decode(currentConfigFixture)!!

    private fun withFields(fields: String) = currentConfigFixture.dropLast(1) + ",$fields}"

    @Test fun oldV3_keepsLegacyTabAndDefaultsToDisabledBoard() {
        assertEquals(3, original.version)
        assertEquals(PanelView.Sets, original.panelView)
        assertFalse(original.boardEnabled)
        assertEquals(BoardTab.Board, original.boardTab)
        assertEquals(original, ConfigCodec.decode(withFields(""""boardEnabled":false,"boardTab":"Board"""")))
    }

    @Test fun boardSelection_roundTripsIndependentlyOfLegacyTabAndSwitch() {
        for (view in PanelView.entries) {
            for (tab in BoardTab.entries) {
                for (enabled in listOf(false, true)) {
                    val config = original.copy(panelView = view, boardEnabled = enabled, boardTab = tab)
                    val encoded = ConfigCodec.encode(config)
                    val json = Json.parseToJsonElement(encoded).jsonObject
                    assertEquals(JsonPrimitive(view.name), json["panelView"])
                    if (enabled) assertEquals(JsonPrimitive(true), json["boardEnabled"])
                    if (tab != BoardTab.Board) assertEquals(JsonPrimitive(tab.name), json["boardTab"])
                    assertEquals(config, ConfigCodec.decode(encoded))
                }
            }
        }
    }

    @Test fun invalidBoardFields_defaultIndividuallyAndPreserveAllOtherSettings() {
        for (bad in listOf("null", "1", "{}", "[]", "\"true\"", "\"unknown\"")) {
            val json = withFields(""""boardEnabled":$bad,"boardTab":"Apps"""")
            assertEquals(bad, original.copy(boardTab = BoardTab.Apps), ConfigCodec.decode(json))
        }
        for (bad in listOf("null", "1", "{}", "[]", "true", "\"apps\"", "\"FutureTab\"")) {
            val json = withFields(""""boardEnabled":true,"boardTab":$bad""")
            assertEquals(bad, original.copy(boardEnabled = true), ConfigCodec.decode(json))
        }
        val bothBad = withFields(""""boardEnabled":[],"boardTab":{},"unknown":{"key":1}""")
        assertEquals(original, ConfigCodec.decode(bothBad))
    }

    @Test fun invalidBoardFields_doNotRelaxVersionOrLegacyValidation() {
        val json = withFields(""""boardEnabled":null,"boardTab":"Unknown"""")
        assertNull(ConfigCodec.decode(json.replace("\"version\":3", "\"version\":4")))
        assertNull(ConfigCodec.decode(json.replace("\"panelView\":\"Sets\"", "\"panelView\":\"Board\"")))
    }
}
