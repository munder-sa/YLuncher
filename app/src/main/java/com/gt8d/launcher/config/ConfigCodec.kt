package com.gt8d.launcher.config

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import com.gt8d.launcher.diag.DiagLog

object ConfigCodec {
    private val format = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(c: LauncherConfig): String =
        format.encodeToString(LauncherConfig.serializer(), c)

    fun decode(json: String): LauncherConfig? = runCatching {
        val root = format.parseToJsonElement(json) as JsonObject
        val version = root["version"]?.jsonPrimitive?.int ?: 1
        if (version > CONFIG_VERSION) return@runCatching null
        val migrated = if (version < 3) JsonObject(root + ("screenSets" to JsonArray(
            (root["screenSets"] as JsonArray).map { element ->
                val set = element as JsonObject
                val left = set["left"]
                if (left is JsonObject && "type" !in left) {
                    JsonObject(set + ("left" to JsonObject(left +
                        ("type" to JsonPrimitive("com.gt8d.launcher.config.Slot.App")))))
                } else set
            }
        ))) else root
        val decoded = format.decodeFromJsonElement(LauncherConfig.serializer(), migrated.withValidBoardFields())
        when {
            decoded.version > CONFIG_VERSION -> null
            else -> decoded.copy(version = CONFIG_VERSION, screenSets = decoded.screenSets.filter {
                if (!it.isValid) DiagLog.d("ConfigCodec", "drop set id=${it.id}: both sides are panels")
                it.isValid
            })
        }
    }.getOrNull()

    // 不正な項目だけを欠損扱いにし、配置は枠ごとに復旧する。
    private fun JsonObject.withValidBoardFields(): JsonObject {
        var result = this
        for (key in listOf("boardEnabled", "boardReduceMotion", "boardArtworkColor")) {
            val value = this[key] ?: continue
            if (value !is JsonPrimitive || value.isString || value.booleanOrNull == null) {
                result = JsonObject(result - key)
            }
        }
        val tab = this["boardTab"]
        if (tab != null && (tab !is JsonPrimitive || !tab.isString || BoardTab.entries.none { it.name == tab.content })) {
            result = JsonObject(result - "boardTab")
        }
        val layout = this["boardLayout"]
        if (layout is JsonObject) {
            val repaired = format.encodeToJsonElement(BoardLayout.serializer(), layout.toBoardLayout())
            result = JsonObject(result + ("boardLayout" to repaired))
        } else if (layout != null) {
            result = JsonObject(result - "boardLayout")
        }
        return result
    }

    private fun JsonObject.toBoardLayout(): BoardLayout {
        fun boolean(key: String): Boolean? =
            (get(key) as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull

        fun widget(key: String): BoardWidget? {
            val value = get(key) as? JsonPrimitive ?: return null
            return BoardWidget.entries.firstOrNull { value.isString && it.name == value.content }
        }

        val defaults = BoardLayout()
        val right = widget("right")
        // 左の補完で有効な右枠を奪わない。両方が有効で重複した場合は左を残す。
        val left = widget("left") ?: defaults.left.takeUnless { it == right } ?: BoardWidget.Empty
        val lowerLeft = widget("lowerLeft") ?: BoardWidget.Empty
        return BoardLayout(
            wide = boolean("wide") ?: defaults.wide,
            left = left,
            right = (right ?: defaults.right).takeUnless { it == left } ?: BoardWidget.Empty,
            single = widget("single") ?: defaults.single,
            lowerLeft = lowerLeft,
            lowerRight = widget("lowerRight")?.takeUnless { it == lowerLeft } ?: BoardWidget.Empty,
            lowerWide = boolean("lowerWide") ?: defaults.lowerWide,
            lowerSingle = widget("lowerSingle") ?: defaults.lowerSingle,
        )
    }
}
