package com.example.pocketmouse.consolestudio.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketmouse.consolestudio.data.model.*
import com.example.pocketmouse.consolestudio.data.repository.ConsoleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ─── Builder Mode ─────────────────────────────────────────────────────────────

enum class BuilderMode { SELECT, PLAY }

// ─── UI State ─────────────────────────────────────────────────────────────────

data class BuilderUiState(
    val console: ConsoleConfig = ConsoleConfig(),
    val selectedWidgetId: String? = null,
    val mode: BuilderMode = BuilderMode.SELECT,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val snapToGrid: Boolean = false,
    val showGrid: Boolean = false,
    val undoStack: List<List<ConsoleWidget>> = emptyList()
)

class ConsoleBuilderViewModel(application: Application) : AndroidViewModel(application) {

    val repository = ConsoleRepository(application)

    private val _uiState = MutableStateFlow(BuilderUiState())
    val uiState: StateFlow<BuilderUiState> = _uiState.asStateFlow()

    // ─── Load ──────────────────────────────────────────────────────────────────

    fun loadConsole(id: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val config = repository.getConsole(id)
            if (config != null) {
                _uiState.value = _uiState.value.copy(console = config, isLoading = false)
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun setConsole(config: ConsoleConfig) {
        _uiState.value = _uiState.value.copy(console = config, isLoading = false)
    }

    // ─── Mode ─────────────────────────────────────────────────────────────────

    fun setMode(mode: BuilderMode) {
        _uiState.value = _uiState.value.copy(
            mode = mode,
            selectedWidgetId = if (mode == BuilderMode.PLAY) null else _uiState.value.selectedWidgetId
        )
    }

    fun toggleGrid() {
        _uiState.value = _uiState.value.copy(showGrid = !_uiState.value.showGrid)
    }

    fun toggleSnapToGrid() {
        _uiState.value = _uiState.value.copy(snapToGrid = !_uiState.value.snapToGrid)
    }

    // ─── Selection ────────────────────────────────────────────────────────────

    fun selectWidget(id: String?) {
        _uiState.value = _uiState.value.copy(selectedWidgetId = id)
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedWidgetId = null)
    }

    // ─── Widget CRUD ──────────────────────────────────────────────────────────

    fun addWidget(widget: ConsoleWidget) {
        pushUndo()
        val newWidgets = _uiState.value.console.widgets + widget
        updateWidgets(newWidgets)
        _uiState.value = _uiState.value.copy(selectedWidgetId = widget.id)
    }

    fun updateWidget(updated: ConsoleWidget) {
        val newWidgets = _uiState.value.console.widgets.map {
            if (it.id == updated.id) updated else it
        }
        updateWidgets(newWidgets)
    }

    fun deleteWidget(id: String) {
        pushUndo()
        val newWidgets = _uiState.value.console.widgets.filter { it.id != id }
        updateWidgets(newWidgets)
        if (_uiState.value.selectedWidgetId == id) {
            _uiState.value = _uiState.value.copy(selectedWidgetId = null)
        }
    }

    fun moveWidget(id: String, dx: Float, dy: Float, canvasW: Float, canvasH: Float) {
        val widget = _uiState.value.console.widgets.find { it.id == id } ?: return
        val bounds = widget.bounds
        var newX = bounds.x + dx / canvasW
        var newY = bounds.y + dy / canvasH

        if (_uiState.value.snapToGrid) {
            val gridSize = 0.025f
            newX = (newX / gridSize).toInt() * gridSize
            newY = (newY / gridSize).toInt() * gridSize
        }

        newX = newX.coerceIn(0f, 1f - bounds.width)
        newY = newY.coerceIn(0f, 1f - bounds.height)

        updateWidget(widget.withBounds(bounds.copy(x = newX, y = newY)))
    }

    fun resizeWidget(
        id: String,
        dx: Float, dy: Float,
        corner: ResizeCorner,
        canvasW: Float, canvasH: Float
    ) {
        val widget = _uiState.value.console.widgets.find { it.id == id } ?: return
        val b = widget.bounds
        val minW = 0.06f
        val minH = 0.08f
        val dxF = dx / canvasW
        val dyF = dy / canvasH

        val newBounds = when (corner) {
            ResizeCorner.BOTTOM_RIGHT -> b.copy(
                width = (b.width + dxF).coerceAtLeast(minW),
                height = (b.height + dyF).coerceAtLeast(minH)
            )
            ResizeCorner.BOTTOM_LEFT -> {
                val newW = (b.width - dxF).coerceAtLeast(minW)
                b.copy(x = b.x + b.width - newW, width = newW,
                    height = (b.height + dyF).coerceAtLeast(minH))
            }
            ResizeCorner.TOP_RIGHT -> {
                val newH = (b.height - dyF).coerceAtLeast(minH)
                b.copy(width = (b.width + dxF).coerceAtLeast(minW),
                    y = b.y + b.height - newH, height = newH)
            }
            ResizeCorner.TOP_LEFT -> {
                val newW = (b.width - dxF).coerceAtLeast(minW)
                val newH = (b.height - dyF).coerceAtLeast(minH)
                b.copy(x = b.x + b.width - newW, y = b.y + b.height - newH,
                    width = newW, height = newH)
            }
        }
        updateWidget(widget.withBounds(newBounds))
    }

    fun duplicateWidget(id: String) {
        val widget = _uiState.value.console.widgets.find { it.id == id } ?: return
        val newId = java.util.UUID.randomUUID().toString()
        val shifted = widget.bounds.copy(
            x = (widget.bounds.x + 0.04f).coerceIn(0f, 0.9f),
            y = (widget.bounds.y + 0.04f).coerceIn(0f, 0.9f)
        )
        val duplicate = when (widget) {
            is ConsoleWidget.ButtonWidget -> widget.copy(id = newId, bounds = shifted)
            is ConsoleWidget.TouchpadWidget -> widget.copy(id = newId, bounds = shifted)
            is ConsoleWidget.DPadWidget -> widget.copy(id = newId, bounds = shifted)
            is ConsoleWidget.JoystickWidget -> widget.copy(id = newId, bounds = shifted)
            is ConsoleWidget.LabelWidget -> widget.copy(id = newId, bounds = shifted)
        }
        addWidget(duplicate)
    }

    // ─── Console Config Updates ───────────────────────────────────────────────

    fun updateConsoleName(name: String) {
        _uiState.value = _uiState.value.copy(
            console = _uiState.value.console.copy(name = name)
        )
    }

    fun updateBackground(background: ConsoleBackground) {
        _uiState.value = _uiState.value.copy(
            console = _uiState.value.console.copy(background = background)
        )
    }

    // ─── Undo ─────────────────────────────────────────────────────────────────

    private fun pushUndo() {
        val stack = _uiState.value.undoStack.takeLast(19) +
                listOf(_uiState.value.console.widgets)
        _uiState.value = _uiState.value.copy(undoStack = stack)
    }

    fun undo() {
        val stack = _uiState.value.undoStack
        if (stack.isEmpty()) return
        val prev = stack.last()
        _uiState.value = _uiState.value.copy(
            console = _uiState.value.console.copy(widgets = prev),
            undoStack = stack.dropLast(1)
        )
    }

    val canUndo: Boolean get() = _uiState.value.undoStack.isNotEmpty()

    // ─── Save ─────────────────────────────────────────────────────────────────

    fun save(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            repository.saveConsole(_uiState.value.console)
            _uiState.value = _uiState.value.copy(isSaving = false)
            onDone()
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun updateWidgets(widgets: List<ConsoleWidget>) {
        _uiState.value = _uiState.value.copy(
            console = _uiState.value.console.copy(widgets = widgets)
        )
    }
}

enum class ResizeCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }
