package com.example.pocketmouse.consolestudio.data.repository

import android.content.Context
import com.example.pocketmouse.consolestudio.data.db.ConsoleStudioDb
import com.example.pocketmouse.consolestudio.data.model.ConsoleConfig
import com.example.pocketmouse.consolestudio.data.model.ConsoleTemplate
import com.example.pocketmouse.consolestudio.data.model.ConsoleWidget
import com.example.pocketmouse.consolestudio.data.model.WidgetBounds
import com.example.pocketmouse.consolestudio.data.model.WidgetStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Single source of truth for Console Studio persistence.
 * Exposes a StateFlow of all consoles that is updated on every write.
 */
class ConsoleRepository(context: Context) {

    private val db = ConsoleStudioDb(context)

    private val _consoles = MutableStateFlow<List<ConsoleConfig>>(emptyList())
    val consoles: Flow<List<ConsoleConfig>> = _consoles.asStateFlow()

    // ─── Load ──────────────────────────────────────────────────────────────────

    suspend fun loadAll() {
        _consoles.value = db.getAllConsoles()
    }

    suspend fun getConsole(id: String): ConsoleConfig? = db.getConsole(id)

    // ─── Write ─────────────────────────────────────────────────────────────────

    suspend fun saveConsole(config: ConsoleConfig) {
        val updated = config.copy(updatedAt = System.currentTimeMillis())
        db.saveConsole(updated)
        _consoles.value = db.getAllConsoles()
    }

    suspend fun deleteConsole(id: String) {
        db.deleteConsole(id)
        _consoles.value = _consoles.value.filter { it.id != id }
    }

    suspend fun duplicateConsole(id: String): ConsoleConfig? = withContext(Dispatchers.IO) {
        val original = db.getConsole(id) ?: return@withContext null
        val copy = original.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = "${original.name} (Copy)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        db.saveConsole(copy)
        _consoles.value = db.getAllConsoles()
        copy
    }

    // ─── Template Factory ──────────────────────────────────────────────────────

    /**
     * Creates a pre-populated ConsoleConfig from a template.
     * Blank template returns empty widget list.
     */
    fun createFromTemplate(
        template: ConsoleTemplate,
        name: String,
        config: ConsoleConfig
    ): ConsoleConfig {
        val widgets: List<ConsoleWidget> = when (template) {
            ConsoleTemplate.BLANK -> emptyList()
            ConsoleTemplate.FPS -> buildFpsTemplate()
            ConsoleTemplate.DRIVING -> buildDrivingTemplate()
            ConsoleTemplate.RACING -> buildRacingTemplate()
            ConsoleTemplate.MOBA -> buildMobaTemplate()
            ConsoleTemplate.RPG -> buildRpgTemplate()
            ConsoleTemplate.XBOX -> buildXboxTemplate()
            ConsoleTemplate.MINIMAL -> buildMinimalTemplate()
        }
        return config.copy(name = name, templateId = template.id, widgets = widgets)
    }

    // ─── Template Builders ─────────────────────────────────────────────────────

    private fun buildFpsTemplate(): List<ConsoleWidget> = listOf(
        makeButton("W", "w", 0.12f, 0.20f, 0.09f, 0.15f, 0xFF3B82F6),
        makeButton("A", "a", 0.04f, 0.35f, 0.09f, 0.15f, 0xFF3B82F6),
        makeButton("S", "s", 0.12f, 0.35f, 0.09f, 0.15f, 0xFF3B82F6),
        makeButton("D", "d", 0.20f, 0.35f, 0.09f, 0.15f, 0xFF3B82F6),
        makeButton("CTRL\nCrouch", "ctrl", 0.04f, 0.52f, 0.12f, 0.15f, 0xFF6366F1),
        makeButton("SHIFT\nSprint", "shift", 0.18f, 0.52f, 0.12f, 0.15f, 0xFF6366F1),
        makeButton("SPACE\nJump", "space", 0.10f, 0.70f, 0.12f, 0.15f, 0xFF10B981),
        makeButton("R\nReload", "r", 0.30f, 0.20f, 0.09f, 0.15f, 0xFFF59E0B),
        makeButton("E\nInteract", "e", 0.30f, 0.38f, 0.09f, 0.15f, 0xFFF59E0B),
        makeButton("1", "1", 0.30f, 0.56f, 0.07f, 0.12f, 0xFF64748B),
        makeButton("2", "2", 0.39f, 0.56f, 0.07f, 0.12f, 0xFF64748B),
        ConsoleWidget.TouchpadWidget(
            bounds = WidgetBounds(0.52f, 0.15f, 0.45f, 0.70f),
            sensitivity = 1.8f
        )
    )

    private fun buildDrivingTemplate(): List<ConsoleWidget> = listOf(
        makeButton("W\nGas", "w", 0.10f, 0.20f, 0.12f, 0.18f, 0xFF22C55E),
        makeButton("S\nBrake", "s", 0.10f, 0.42f, 0.12f, 0.18f, 0xFFEF4444),
        makeButton("A\nLeft", "a", 0.00f, 0.30f, 0.09f, 0.15f, 0xFF3B82F6),
        makeButton("D\nRight", "d", 0.22f, 0.30f, 0.09f, 0.15f, 0xFF3B82F6),
        makeButton("SPACE\nHandbrake", "space", 0.10f, 0.65f, 0.12f, 0.15f, 0xFFF97316),
        makeButton("SHIFT\nBoost", "shift", 0.25f, 0.65f, 0.12f, 0.15f, 0xFFEAB308),
        ConsoleWidget.TouchpadWidget(
            bounds = WidgetBounds(0.50f, 0.10f, 0.48f, 0.80f)
        )
    )

    private fun buildRacingTemplate(): List<ConsoleWidget> = listOf(
        makeButton("GAS", "w", 0.78f, 0.55f, 0.18f, 0.22f, 0xFF22C55E),
        makeButton("BRAKE", "s", 0.58f, 0.55f, 0.18f, 0.22f, 0xFFEF4444),
        makeButton("LEFT", "a", 0.02f, 0.35f, 0.14f, 0.22f, 0xFF3B82F6),
        makeButton("RIGHT", "d", 0.18f, 0.35f, 0.14f, 0.22f, 0xFF3B82F6),
        makeButton("HAND-\nBRAKE", "space", 0.78f, 0.30f, 0.18f, 0.22f, 0xFFF97316),
        makeButton("RESET", "r", 0.58f, 0.30f, 0.18f, 0.22f, 0xFF64748B),
        ConsoleWidget.DPadWidget(
            bounds = WidgetBounds(0.02f, 0.55f, 0.32f, 0.42f)
        )
    )

    private fun buildMobaTemplate(): List<ConsoleWidget> = listOf(
        makeButton("Q\nAbility 1", "q", 0.04f, 0.55f, 0.12f, 0.17f, 0xFF8B5CF6),
        makeButton("W\nAbility 2", "w", 0.18f, 0.55f, 0.12f, 0.17f, 0xFF8B5CF6),
        makeButton("E\nAbility 3", "e", 0.32f, 0.55f, 0.12f, 0.17f, 0xFF8B5CF6),
        makeButton("R\nUltimate", "r", 0.18f, 0.74f, 0.12f, 0.17f, 0xFFEF4444),
        makeButton("D\nFlash", "d", 0.04f, 0.74f, 0.12f, 0.17f, 0xFF3B82F6),
        makeButton("F\nIgnite", "f", 0.32f, 0.74f, 0.12f, 0.17f, 0xFFF97316),
        makeButton("1\nItem", "1", 0.48f, 0.75f, 0.08f, 0.13f, 0xFF64748B),
        makeButton("2\nItem", "2", 0.57f, 0.75f, 0.08f, 0.13f, 0xFF64748B),
        ConsoleWidget.TouchpadWidget(
            bounds = WidgetBounds(0.50f, 0.10f, 0.48f, 0.62f)
        )
    )

    private fun buildRpgTemplate(): List<ConsoleWidget> = listOf(
        makeButton("W", "w", 0.12f, 0.22f, 0.09f, 0.14f, 0xFF3B82F6),
        makeButton("A", "a", 0.04f, 0.37f, 0.09f, 0.14f, 0xFF3B82F6),
        makeButton("S", "s", 0.12f, 0.37f, 0.09f, 0.14f, 0xFF3B82F6),
        makeButton("D", "d", 0.20f, 0.37f, 0.09f, 0.14f, 0xFF3B82F6),
        makeButton("I\nInventory", "i", 0.04f, 0.55f, 0.12f, 0.15f, 0xFFF59E0B),
        makeButton("M\nMap", "m", 0.18f, 0.55f, 0.12f, 0.15f, 0xFFF59E0B),
        makeButton("SPACE\nDodge", "space", 0.11f, 0.72f, 0.12f, 0.15f, 0xFF10B981),
        makeButton("1\nSpell", "1", 0.48f, 0.72f, 0.08f, 0.13f, 0xFF8B5CF6),
        makeButton("2\nSpell", "2", 0.57f, 0.72f, 0.08f, 0.13f, 0xFF8B5CF6),
        makeButton("3\nSpell", "3", 0.66f, 0.72f, 0.08f, 0.13f, 0xFF8B5CF6),
        ConsoleWidget.TouchpadWidget(
            bounds = WidgetBounds(0.50f, 0.10f, 0.48f, 0.60f)
        )
    )

    private fun buildXboxTemplate(): List<ConsoleWidget> = listOf(
        ConsoleWidget.DPadWidget(
            bounds = WidgetBounds(0.04f, 0.42f, 0.28f, 0.42f),
            upKey = "up", downKey = "down", leftKey = "left", rightKey = "right"
        ),
        makeButton("A", "space", 0.79f, 0.60f, 0.10f, 0.16f, 0xFF22C55E),
        makeButton("B", "esc", 0.88f, 0.45f, 0.10f, 0.16f, 0xFFEF4444),
        makeButton("X", "q", 0.70f, 0.45f, 0.10f, 0.16f, 0xFF3B82F6),
        makeButton("Y", "e", 0.79f, 0.30f, 0.10f, 0.16f, 0xFFEAB308),
        makeButton("LB", "q", 0.04f, 0.15f, 0.12f, 0.12f, 0xFF64748B),
        makeButton("RB", "e", 0.84f, 0.15f, 0.12f, 0.12f, 0xFF64748B),
        makeButton("LT", "shift", 0.04f, 0.05f, 0.12f, 0.12f, 0xFF94A3B8),
        makeButton("RT", "ctrl", 0.84f, 0.05f, 0.12f, 0.12f, 0xFF94A3B8),
        makeButton("START", "esc", 0.56f, 0.43f, 0.10f, 0.12f, 0xFF64748B),
        makeButton("SELECT", "tab", 0.44f, 0.43f, 0.10f, 0.12f, 0xFF64748B),
        ConsoleWidget.JoystickWidget(bounds = WidgetBounds(0.24f, 0.55f, 0.20f, 0.30f)),
        ConsoleWidget.JoystickWidget(bounds = WidgetBounds(0.56f, 0.68f, 0.20f, 0.30f))
    )

    private fun buildMinimalTemplate(): List<ConsoleWidget> = listOf(
        makeButton("SPACE", "space", 0.35f, 0.75f, 0.30f, 0.18f, 0xFF4F46E5),
        ConsoleWidget.TouchpadWidget(
            bounds = WidgetBounds(0.10f, 0.10f, 0.80f, 0.60f)
        )
    )

    private fun makeButton(
        label: String, keys: String,
        x: Float, y: Float, w: Float, h: Float,
        colorArgb: Long
    ) = ConsoleWidget.ButtonWidget(
        label = label, keys = keys,
        bounds = WidgetBounds(x, y, w, h),
        style = WidgetStyle(colorArgb = colorArgb)
    )
}
