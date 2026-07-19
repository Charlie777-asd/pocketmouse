package com.example.pocketmouse.consolestudio.data.model

import java.util.UUID

// ─── Orientation ─────────────────────────────────────────────────────────────

enum class ConsoleOrientation(val label: String) {
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait")
}

// ─── Template ─────────────────────────────────────────────────────────────────

enum class ConsoleTemplate(
    val id: String,
    val label: String,
    val description: String,
    val emoji: String
) {
    BLANK("blank", "Blank", "Start with an empty canvas", "⬜"),
    FPS("fps", "FPS", "WASD + mouse + combat keys", "🎯"),
    DRIVING("driving", "Driving", "Throttle, brake, steering", "🏎️"),
    RACING("racing", "Racing", "Full racing layout", "🏁"),
    MOBA("moba", "MOBA", "Abilities, items, map keys", "⚔️"),
    RPG("rpg", "RPG", "Movement, inventory, spells", "🧙"),
    XBOX("xbox", "Xbox Layout", "Classic Xbox button layout", "🎮"),
    MINIMAL("minimal", "Minimal", "Just the essentials", "✨")
}

// ─── Background ───────────────────────────────────────────────────────────────

sealed class ConsoleBackground {
    data class SolidColor(val colorArgb: Long = 0xFF1E293B) : ConsoleBackground()
    data class Gradient(
        val startColorArgb: Long = 0xFF1E293B,
        val endColorArgb: Long = 0xFF0F172A,
        val isHorizontal: Boolean = false
    ) : ConsoleBackground()
    data class GalleryImage(val path: String) : ConsoleBackground()
    data class BlurredImage(val path: String, val blurRadius: Float = 20f) : ConsoleBackground()
}

// ─── Console Config ───────────────────────────────────────────────────────────

/**
 * Complete representation of a user-created console controller.
 * Stored as JSON in SQLite.
 */
data class ConsoleConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "My Console",
    val templateId: String = ConsoleTemplate.BLANK.id,
    val orientation: ConsoleOrientation = ConsoleOrientation.LANDSCAPE,
    val background: ConsoleBackground = ConsoleBackground.SolidColor(),
    val widgets: List<ConsoleWidget> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
