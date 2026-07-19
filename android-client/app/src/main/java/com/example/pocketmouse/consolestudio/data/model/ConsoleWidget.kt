package com.example.pocketmouse.consolestudio.data.model

import java.util.UUID

// ─── Widget Type Enum ─────────────────────────────────────────────────────────

enum class WidgetType {
    BUTTON,
    TOUCHPAD,
    DPAD,
    JOYSTICK,
    LABEL
}

// ─── Base Widget Properties ───────────────────────────────────────────────────

/**
 * All positional fields are normalized canvas fractions (0.0–1.0).
 */
data class WidgetBounds(
    val x: Float = 0.1f,
    val y: Float = 0.1f,
    val width: Float = 0.15f,
    val height: Float = 0.20f
)

data class WidgetStyle(
    val colorArgb: Long = 0xFF4F46E5,       // fill color
    val borderColorArgb: Long = 0xFFFFFFFF, // border color
    val borderWidth: Float = 1.5f,          // dp
    val cornerRadius: Float = 14f,          // dp
    val opacity: Float = 1f,
    val shadowEnabled: Boolean = true,
    val textSize: Float = 13f,              // sp
    val glowEnabled: Boolean = false
)

// ─── Widget Sealed Class ──────────────────────────────────────────────────────

sealed class ConsoleWidget {
    abstract val id: String
    abstract val bounds: WidgetBounds
    abstract val locked: Boolean
    abstract val type: WidgetType
    abstract val rotation: Float

    abstract fun withBounds(bounds: WidgetBounds): ConsoleWidget
    abstract fun withLocked(locked: Boolean): ConsoleWidget

    // ── Button Widget ──────────────────────────────────────────────────────────

    data class ButtonWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val bounds: WidgetBounds = WidgetBounds(),
        override val locked: Boolean = false,
        override val rotation: Float = 0f,
        val label: String = "BTN",
        /** Comma-separated key names, e.g. "ctrl,alt,w" */
        val keys: String = "",
        val style: WidgetStyle = WidgetStyle()
    ) : ConsoleWidget() {
        override val type = WidgetType.BUTTON
        override fun withBounds(bounds: WidgetBounds) = copy(bounds = bounds)
        override fun withLocked(locked: Boolean) = copy(locked = locked)
    }

    // ── Touchpad Widget ────────────────────────────────────────────────────────

    data class TouchpadWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val bounds: WidgetBounds = WidgetBounds(width = 0.4f, height = 0.5f),
        override val locked: Boolean = false,
        override val rotation: Float = 0f,
        val sensitivity: Float = 1.5f,
        val showLeftClick: Boolean = true,
        val showRightClick: Boolean = true,
        val scrollEnabled: Boolean = true,
        val style: WidgetStyle = WidgetStyle(colorArgb = 0x33FFFFFF, borderColorArgb = 0x66FFFFFF)
    ) : ConsoleWidget() {
        override val type = WidgetType.TOUCHPAD
        override fun withBounds(bounds: WidgetBounds) = copy(bounds = bounds)
        override fun withLocked(locked: Boolean) = copy(locked = locked)
    }

    // ── D-Pad Widget ───────────────────────────────────────────────────────────

    data class DPadWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val bounds: WidgetBounds = WidgetBounds(width = 0.25f, height = 0.35f),
        override val locked: Boolean = false,
        override val rotation: Float = 0f,
        val upKey: String = "up",
        val downKey: String = "down",
        val leftKey: String = "left",
        val rightKey: String = "right",
        val style: WidgetStyle = WidgetStyle()
    ) : ConsoleWidget() {
        override val type = WidgetType.DPAD
        override fun withBounds(bounds: WidgetBounds) = copy(bounds = bounds)
        override fun withLocked(locked: Boolean) = copy(locked = locked)
    }

    // ── Joystick Widget ────────────────────────────────────────────────────────

    data class JoystickWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val bounds: WidgetBounds = WidgetBounds(width = 0.22f, height = 0.30f),
        override val locked: Boolean = false,
        override val rotation: Float = 0f,
        val sensitivity: Float = 1.0f,
        val style: WidgetStyle = WidgetStyle()
    ) : ConsoleWidget() {
        override val type = WidgetType.JOYSTICK
        override fun withBounds(bounds: WidgetBounds) = copy(bounds = bounds)
        override fun withLocked(locked: Boolean) = copy(locked = locked)
    }

    // ── Label Widget ───────────────────────────────────────────────────────────

    data class LabelWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val bounds: WidgetBounds = WidgetBounds(width = 0.20f, height = 0.08f),
        override val locked: Boolean = false,
        override val rotation: Float = 0f,
        val text: String = "Label",
        val style: WidgetStyle = WidgetStyle(colorArgb = 0x00000000)
    ) : ConsoleWidget() {
        override val type = WidgetType.LABEL
        override fun withBounds(bounds: WidgetBounds) = copy(bounds = bounds)
        override fun withLocked(locked: Boolean) = copy(locked = locked)
    }
}
