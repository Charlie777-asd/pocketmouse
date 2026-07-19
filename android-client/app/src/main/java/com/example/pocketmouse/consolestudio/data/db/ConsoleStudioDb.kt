package com.example.pocketmouse.consolestudio.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.example.pocketmouse.consolestudio.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * SQLite persistence layer for Console Studio.
 * Stores each ConsoleConfig as a JSON blob in a single `consoles` table.
 * Uses the Android org.json library (no external dependencies).
 */
class ConsoleStudioDb(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val TAG = "ConsoleStudioDb"
        private const val DB_NAME = "console_studio.db"
        private const val DB_VERSION = 1

        private const val TABLE = "consoles"
        private const val COL_ID = "console_id"
        private const val COL_NAME = "name"
        private const val COL_JSON = "config_json"
        private const val COL_UPDATED = "updated_at"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID      TEXT PRIMARY KEY,
                $COL_NAME    TEXT NOT NULL,
                $COL_JSON    TEXT NOT NULL,
                $COL_UPDATED INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    // ─── Read ──────────────────────────────────────────────────────────────────

    suspend fun getAllConsoles(): List<ConsoleConfig> = withContext(Dispatchers.IO) {
        val result = mutableListOf<ConsoleConfig>()
        try {
            readableDatabase.query(
                TABLE, arrayOf(COL_JSON), null, null, null, null,
                "$COL_UPDATED DESC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val json = cursor.getString(cursor.getColumnIndexOrThrow(COL_JSON))
                    parseConsole(json)?.let { result += it }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read consoles", e)
        }
        result
    }

    suspend fun getConsole(id: String): ConsoleConfig? = withContext(Dispatchers.IO) {
        try {
            readableDatabase.query(
                TABLE, arrayOf(COL_JSON), "$COL_ID=?", arrayOf(id),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    val json = cursor.getString(cursor.getColumnIndexOrThrow(COL_JSON))
                    return@withContext parseConsole(json)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read console $id", e)
        }
        null
    }

    // ─── Write ─────────────────────────────────────────────────────────────────

    suspend fun saveConsole(config: ConsoleConfig) = withContext(Dispatchers.IO) {
        try {
            val json = serializeConsole(config)
            val cv = ContentValues().apply {
                put(COL_ID, config.id)
                put(COL_NAME, config.name)
                put(COL_JSON, json)
                put(COL_UPDATED, config.updatedAt)
            }
            writableDatabase.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save console ${config.id}", e)
        }
    }

    suspend fun deleteConsole(id: String) = withContext(Dispatchers.IO) {
        try {
            writableDatabase.delete(TABLE, "$COL_ID=?", arrayOf(id))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete console $id", e)
        }
    }

    // ─── JSON Serialization ────────────────────────────────────────────────────

    private fun serializeConsole(config: ConsoleConfig): String {
        return JSONObject().apply {
            put("id", config.id)
            put("name", config.name)
            put("templateId", config.templateId)
            put("orientation", config.orientation.name)
            put("background", serializeBackground(config.background))
            put("widgets", JSONArray().apply {
                config.widgets.forEach { put(serializeWidget(it)) }
            })
            put("createdAt", config.createdAt)
            put("updatedAt", config.updatedAt)
        }.toString()
    }

    private fun serializeBackground(bg: ConsoleBackground): JSONObject = JSONObject().apply {
        when (bg) {
            is ConsoleBackground.SolidColor -> {
                put("type", "solid")
                put("color", bg.colorArgb)
            }
            is ConsoleBackground.Gradient -> {
                put("type", "gradient")
                put("startColor", bg.startColorArgb)
                put("endColor", bg.endColorArgb)
                put("horizontal", bg.isHorizontal)
            }
            is ConsoleBackground.GalleryImage -> {
                put("type", "gallery")
                put("path", bg.path)
            }
            is ConsoleBackground.BlurredImage -> {
                put("type", "blur")
                put("path", bg.path)
                put("radius", bg.blurRadius)
            }
        }
    }

    private fun serializeStyle(style: com.example.pocketmouse.consolestudio.data.model.WidgetStyle): JSONObject =
        JSONObject().apply {
            put("color", style.colorArgb)
            put("borderColor", style.borderColorArgb)
            put("borderWidth", style.borderWidth)
            put("cornerRadius", style.cornerRadius)
            put("opacity", style.opacity)
            put("shadowEnabled", style.shadowEnabled)
            put("textSize", style.textSize)
            put("glowEnabled", style.glowEnabled)
        }

    private fun serializeBounds(bounds: WidgetBounds): JSONObject = JSONObject().apply {
        put("x", bounds.x)
        put("y", bounds.y)
        put("w", bounds.width)
        put("h", bounds.height)
    }

    private fun serializeWidget(widget: ConsoleWidget): JSONObject = JSONObject().apply {
        put("id", widget.id)
        put("type", widget.type.name)
        put("bounds", serializeBounds(widget.bounds))
        put("locked", widget.locked)
        put("rotation", widget.rotation)
        when (widget) {
            is ConsoleWidget.ButtonWidget -> {
                put("label", widget.label)
                put("keys", widget.keys)
                put("style", serializeStyle(widget.style))
            }
            is ConsoleWidget.TouchpadWidget -> {
                put("sensitivity", widget.sensitivity)
                put("showLeftClick", widget.showLeftClick)
                put("showRightClick", widget.showRightClick)
                put("scrollEnabled", widget.scrollEnabled)
                put("style", serializeStyle(widget.style))
            }
            is ConsoleWidget.DPadWidget -> {
                put("upKey", widget.upKey)
                put("downKey", widget.downKey)
                put("leftKey", widget.leftKey)
                put("rightKey", widget.rightKey)
                put("style", serializeStyle(widget.style))
            }
            is ConsoleWidget.JoystickWidget -> {
                put("sensitivity", widget.sensitivity)
                put("style", serializeStyle(widget.style))
            }
            is ConsoleWidget.LabelWidget -> {
                put("text", widget.text)
                put("style", serializeStyle(widget.style))
            }
        }
    }

    // ─── JSON Deserialization ──────────────────────────────────────────────────

    private fun parseConsole(json: String): ConsoleConfig? = try {
        val obj = JSONObject(json)
        ConsoleConfig(
            id = obj.getString("id"),
            name = obj.getString("name"),
            templateId = obj.optString("templateId", "blank"),
            orientation = ConsoleOrientation.valueOf(
                obj.optString("orientation", ConsoleOrientation.LANDSCAPE.name)
            ),
            background = parseBackground(obj.optJSONObject("background")),
            widgets = parseWidgets(obj.optJSONArray("widgets")),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to parse console JSON", e)
        null
    }

    private fun parseBackground(obj: JSONObject?): ConsoleBackground {
        if (obj == null) return ConsoleBackground.SolidColor()
        return when (obj.optString("type", "solid")) {
            "gradient" -> ConsoleBackground.Gradient(
                startColorArgb = obj.optLong("startColor", 0xFF1E293B),
                endColorArgb = obj.optLong("endColor", 0xFF0F172A),
                isHorizontal = obj.optBoolean("horizontal", false)
            )
            "gallery" -> ConsoleBackground.GalleryImage(
                path = obj.optString("path", "")
            )
            "blur" -> ConsoleBackground.BlurredImage(
                path = obj.optString("path", ""),
                blurRadius = obj.optDouble("radius", 20.0).toFloat()
            )
            else -> ConsoleBackground.SolidColor(
                colorArgb = obj.optLong("color", 0xFF1E293B)
            )
        }
    }

    private fun parseStyle(obj: JSONObject?): WidgetStyle {
        if (obj == null) return WidgetStyle()
        return WidgetStyle(
            colorArgb = obj.optLong("color", 0xFF4F46E5),
            borderColorArgb = obj.optLong("borderColor", 0xFFFFFFFF),
            borderWidth = obj.optDouble("borderWidth", 1.5).toFloat(),
            cornerRadius = obj.optDouble("cornerRadius", 14.0).toFloat(),
            opacity = obj.optDouble("opacity", 1.0).toFloat(),
            shadowEnabled = obj.optBoolean("shadowEnabled", true),
            textSize = obj.optDouble("textSize", 13.0).toFloat(),
            glowEnabled = obj.optBoolean("glowEnabled", false)
        )
    }

    private fun parseBounds(obj: JSONObject?): WidgetBounds {
        if (obj == null) return WidgetBounds()
        return WidgetBounds(
            x = obj.optDouble("x", 0.1).toFloat(),
            y = obj.optDouble("y", 0.1).toFloat(),
            width = obj.optDouble("w", 0.15).toFloat(),
            height = obj.optDouble("h", 0.20).toFloat()
        )
    }

    private fun parseWidgets(arr: JSONArray?): List<ConsoleWidget> {
        if (arr == null) return emptyList()
        val result = mutableListOf<ConsoleWidget>()
        for (i in 0 until arr.length()) {
            parseWidget(arr.optJSONObject(i))?.let { result += it }
        }
        return result
    }

    private fun parseWidget(obj: JSONObject?): ConsoleWidget? {
        if (obj == null) return null
        val id = obj.optString("id", java.util.UUID.randomUUID().toString())
        val bounds = parseBounds(obj.optJSONObject("bounds"))
        val locked = obj.optBoolean("locked", false)
        val rotation = obj.optDouble("rotation", 0.0).toFloat()
        val style = parseStyle(obj.optJSONObject("style"))
        return try {
            when (WidgetType.valueOf(obj.optString("type", WidgetType.BUTTON.name))) {
                WidgetType.BUTTON -> ConsoleWidget.ButtonWidget(
                    id = id, bounds = bounds, locked = locked, rotation = rotation,
                    label = obj.optString("label", "BTN"),
                    keys = obj.optString("keys", ""),
                    style = style
                )
                WidgetType.TOUCHPAD -> ConsoleWidget.TouchpadWidget(
                    id = id, bounds = bounds, locked = locked, rotation = rotation,
                    sensitivity = obj.optDouble("sensitivity", 1.5).toFloat(),
                    showLeftClick = obj.optBoolean("showLeftClick", true),
                    showRightClick = obj.optBoolean("showRightClick", true),
                    scrollEnabled = obj.optBoolean("scrollEnabled", true),
                    style = style
                )
                WidgetType.DPAD -> ConsoleWidget.DPadWidget(
                    id = id, bounds = bounds, locked = locked, rotation = rotation,
                    upKey = obj.optString("upKey", "up"),
                    downKey = obj.optString("downKey", "down"),
                    leftKey = obj.optString("leftKey", "left"),
                    rightKey = obj.optString("rightKey", "right"),
                    style = style
                )
                WidgetType.JOYSTICK -> ConsoleWidget.JoystickWidget(
                    id = id, bounds = bounds, locked = locked, rotation = rotation,
                    sensitivity = obj.optDouble("sensitivity", 1.0).toFloat(),
                    style = style
                )
                WidgetType.LABEL -> ConsoleWidget.LabelWidget(
                    id = id, bounds = bounds, locked = locked, rotation = rotation,
                    text = obj.optString("text", "Label"),
                    style = style
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse widget", e)
            null
        }
    }
}
