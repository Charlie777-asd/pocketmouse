package com.example.pocketmouse.ui.theme

import androidx.compose.ui.graphics.Color

val BackgroundLight = Color(0xFFF7FAFD)
val CardBackground = Color(0xFFFFFFFF)
val TextDark = Color(0xFF1E293B)
val TextMuted = Color(0xFF64748B)

// Gradients
val TouchpadGradientStart = Color(0xFF3A8CFF)
val TouchpadGradientEnd = Color(0xFF0055D4)

val AirMouseGradientStart = Color(0xFFFF2A85)
val AirMouseGradientEnd = Color(0xFFFF5E62)

val ConsoleGradientStart = Color(0xFF00B09B)
val ConsoleGradientEnd = Color(0xFF96C93D)

// Virtual Console Gradient (Electric Violet → Indigo) — kept for ConsoleScreen
val VirtualConsoleGradientStart = Color(0xFF7C3AED)
val VirtualConsoleGradientEnd   = Color(0xFF4F46E5)

// Virtual Console — Neon Button Presets (used by ConsoleScreen)
val NeonCyan   = Color(0xFF06B6D4)
val NeonAmber  = Color(0xFFF59E0B)
val NeonRuby   = Color(0xFFE11D48)
val NeonViolet = Color(0xFF8B5CF6)
val NeonEmerald= Color(0xFF10B981)

val NeonPresets = listOf(NeonCyan, NeonAmber, NeonRuby, NeonViolet, NeonEmerald)
val NeonPresetNames = listOf("Cyan", "Amber", "Ruby", "Violet", "Emerald")

// Accents
val ConnectedGreen = Color(0xFF4CAF50)
val DisconnectedRed = Color(0xFFE91E63)
val BorderLight = Color(0xFFE2E8F0)
val PrimaryBlue = Color(0xFF3A8CFF)

// ─── Console Studio — Premium Light Palette ────────────────────────────────────
val StudioBackground  = Color(0xFFF8FAFC)      // Page background
val StudioSurface     = Color(0xFFFFFFFF)      // Cards & panels
val StudioPrimary     = Color(0xFF4F46E5)      // Indigo — primary action colour
val StudioPrimaryLight= Color(0xFFEEF2FF)      // Light indigo tint for chips
val StudioSecondary   = Color(0xFF06B6D4)      // Cyan accent
val StudioOnSurface   = Color(0xFF1E293B)      // Primary text on white
val StudioMuted       = Color(0xFF94A3B8)      // Secondary / placeholder text
val StudioBorder      = Color(0xFFE2E8F0)      // Subtle dividers & borders
val StudioGlass       = Color(0xCCFFFFFF)      // Glass-morphism card surface

// Console Theme Settings (used by ConsoleScreen — unchanged)
enum class ConsoleTheme(
    val label: String,
    val bgStart: Color,
    val bgEnd: Color,
    val btnGlow: Color,
    val isDark: Boolean = true
) {
    MIDNIGHT("Midnight Dark", Color(0xFF0F172A), Color(0xFF020617), Color(0xFF3A8CFF)),
    CYBERPUNK("Cyberpunk Purple", Color(0xFF1E0734), Color(0xFF08010E), Color(0xFFD946EF)),
    EMERALD("Emerald Glow", Color(0xFF022C22), Color(0xFF051512), Color(0xFF10B981)),
    SOLAR("Solar Flare", Color(0xFF2A0F02), Color(0xFF0A0300), Color(0xFFF97316)),
    AURORA("Aurora Blue", Color(0xFF051B2C), Color(0xFF01070F), Color(0xFF06B6D4))
}

