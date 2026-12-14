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

    @Test fun artworkColor_isOptionalInV3AndRoundTripsWithEitherPanel() {
        assertFalse(original.boardArtworkColor)
        assertEquals(original, ConfigCodec.decode(withFields(""""boardArtworkColor":false""")))
        for (enabled in listOf(false, true)) {
            val config = original.copy(boardEnabled = enabled, boardTab = BoardTab.Apps,
                boardLayout = BoardLayout(lowerLeft = BoardWidget.Rain), boardReduceMotion = true)
            val defaults = Json.parseToJsonElement(ConfigCodec.encode(config)).jsonObject
            assertEquals(JsonPrimitive(3), defaults["version"])
            assertFalse("boardArtworkColor" in defaults)
            val colored = config.copy(boardArtworkColor = true)
            val encoded = ConfigCodec.encode(colored)
            assertEquals(JsonPrimitive(true), Json.parseToJsonElement(encoded).jsonObject["boardArtworkColor"])
            assertEquals(colored, ConfigCodec.decode(encoded))
        }
    }

    @Test fun invalidArtworkColor_recoversIndependentlyWithoutRelaxingValidation() {
        val fields = """"boardEnabled":true,"boardTab":"Sets","boardLayout":{"lowerLeft":"Rain"}"""
        val config = original.copy(boardEnabled = true, boardTab = BoardTab.Sets,
            boardLayout = BoardLayout(lowerLeft = BoardWidget.Rain))
        assertEquals(config, ConfigCodec.decode(withFields(fields)))
        val beta2 = config.copy(boardReduceMotion = true)
        for (bad in listOf("null", "1", "0", "{}", "[]", "\"true\"", "\"false\"")) {
            assertEquals(bad, beta2, ConfigCodec.decode(withFields(
                """$fields,"boardReduceMotion":true,"boardArtworkColor":$bad""")))
        }
        assertEquals(config.copy(boardArtworkColor = true), ConfigCodec.decode(withFields(
            """$fields,"boardReduceMotion":"true","boardArtworkColor":true""")))
        val invalid = withFields(""""boardArtworkColor":{}""")
        assertNull(ConfigCodec.decode(invalid.replace("\"version\":3", "\"version\":4")))
        assertNull(ConfigCodec.decode(invalid.replace("\"panelView\":\"Sets\"", "\"panelView\":\"Board\"")))
    }

    @Test fun reduceMotion_isOptionalInV3AndRoundTripsWithEitherPanel() {
        assertFalse(original.boardReduceMotion)
        assertEquals(original, ConfigCodec.decode(withFields(""""boardReduceMotion":false""")))
        for (enabled in listOf(false, true)) {
            val config = original.copy(boardEnabled = enabled, boardTab = BoardTab.Sets,
                boardLayout = BoardLayout(lowerWide = true, lowerSingle = BoardWidget.Rain), lyricsEnabled = true)
            val defaults = Json.parseToJsonElement(ConfigCodec.encode(config)).jsonObject
            assertEquals(JsonPrimitive(3), defaults["version"])
            assertFalse("boardReduceMotion" in defaults)
            val reduced = config.copy(boardReduceMotion = true)
            val encoded = ConfigCodec.encode(reduced)
            assertEquals(JsonPrimitive(true), Json.parseToJsonElement(encoded).jsonObject["boardReduceMotion"])
            assertEquals(reduced, ConfigCodec.decode(encoded))
        }
    }

    @Test fun invalidReduceMotion_preservesOtherFieldsAndRecoversIndependently() {
        val config = original.copy(boardEnabled = true, boardTab = BoardTab.Apps,
            boardLayout = BoardLayout(wide = true, single = BoardWidget.Forecast), lyricsEnabled = true)
        val prefix = ConfigCodec.encode(config).dropLast(1)
        for (bad in listOf("null", "1", "0", "{}", "[]", "\"true\"", "\"false\"")) {
            assertEquals(bad, config, ConfigCodec.decode("""$prefix,"boardReduceMotion":$bad}"""))
        }
        assertEquals(original.copy(boardReduceMotion = true),
            ConfigCodec.decode(withFields(""""boardEnabled":"true","boardReduceMotion":true""")))
    }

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
