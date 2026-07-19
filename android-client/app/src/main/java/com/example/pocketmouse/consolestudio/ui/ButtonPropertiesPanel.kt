package com.example.pocketmouse.consolestudio.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pocketmouse.consolestudio.data.model.*
import com.example.pocketmouse.consolestudio.viewmodel.ConsoleBuilderViewModel

// ─── Button Color Presets ─────────────────────────────────────────────────────

private val BUTTON_COLOR_PRESETS = listOf(
    0xFF4F46E5L to "Indigo",
    0xFF3B82F6L to "Blue",
    0xFF06B6D4L to "Cyan",
    0xFF10B981L to "Emerald",
    0xFF22C55EL to "Green",
    0xFFF59E0BL to "Amber",
    0xFFF97316L to "Orange",
    0xFFEF4444L to "Red",
    0xFF8B5CF6L to "Violet",
    0xFFEC4899L to "Pink",
    0xFF64748BL to "Slate",
    0xFF1E293BL to "Dark"
)

// ─── Properties Panel ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ButtonPropertiesPanel(
    widget: ConsoleWidget,
    viewModel: ConsoleBuilderViewModel,
    onClose: () -> Unit
) {
    var showKeyBuilder by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Properties",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Duplicate
                IconButton(
                    onClick = { viewModel.duplicateWidget(widget.id) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy, "Duplicate",
                        tint = Color(0xFF64748B), modifier = Modifier.size(18.dp)
                    )
                }
                // Delete
                IconButton(
                    onClick = {
                        viewModel.deleteWidget(widget.id)
                        onClose()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Delete, "Delete",
                        tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp)
                    )
                }
                // Close
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Close, "Close",
                        tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0))

        // Widget-specific properties
        when (widget) {
            is ConsoleWidget.ButtonWidget -> ButtonWidgetProperties(
                widget = widget,
                viewModel = viewModel,
                onOpenKeyBuilder = { showKeyBuilder = true }
            )
            is ConsoleWidget.TouchpadWidget -> TouchpadWidgetProperties(
                widget = widget,
                viewModel = viewModel
            )
            is ConsoleWidget.DPadWidget -> DPadWidgetProperties(
                widget = widget,
                viewModel = viewModel
            )
            is ConsoleWidget.LabelWidget -> LabelWidgetProperties(
                widget = widget,
                viewModel = viewModel
            )
            is ConsoleWidget.JoystickWidget -> JoystickWidgetProperties(
                widget = widget,
                viewModel = viewModel
            )
        }

        // Lock toggle (all widgets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    if (widget.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = "Lock",
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    if (widget.locked) "Locked" else "Unlocked",
                    fontSize = 13.sp,
                    color = Color(0xFF1E293B)
                )
            }
            Switch(
                checked = widget.locked,
                onCheckedChange = { viewModel.updateWidget(widget.withLocked(it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF4F46E5)
                )
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    // Key builder dialog
    if (showKeyBuilder && widget is ConsoleWidget.ButtonWidget) {
        KeyBuilderDialog(
            initialKeys = widget.keys,
            onDismiss = { showKeyBuilder = false },
            onConfirm = { keys ->
                viewModel.updateWidget(widget.copy(keys = keys))
                showKeyBuilder = false
            }
        )
    }
}

// ─── Button Widget Properties ─────────────────────────────────────────────────

@Composable
private fun ButtonWidgetProperties(
    widget: ConsoleWidget.ButtonWidget,
    viewModel: ConsoleBuilderViewModel,
    onOpenKeyBuilder: () -> Unit
) {
    // Label
    PropSection("Label") {
        OutlinedTextField(
            value = widget.label,
            onValueChange = { viewModel.updateWidget(widget.copy(label = it)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF4F46E5),
                unfocusedBorderColor = Color(0xFFE2E8F0)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    // Keys
    PropSection("Key Binding") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (widget.keys.isBlank()) "No keys set" else widget.keys.uppercase(),
                fontSize = 13.sp,
                color = if (widget.keys.isBlank()) Color(0xFF94A3B8) else Color(0xFF4F46E5),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = onOpenKeyBuilder,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFEEF2FF)
                )
            ) {
                Icon(
                    Icons.Default.Keyboard, "Open Key Builder",
                    modifier = Modifier.size(16.dp), tint = Color(0xFF4F46E5)
                )
                Spacer(Modifier.width(4.dp))
                Text("Set Keys", fontSize = 12.sp, color = Color(0xFF4F46E5))
            }
        }
    }

    // Color
    PropSection("Button Color") {
        ColorPicker(
            selectedArgb = widget.style.colorArgb,
            onColorSelected = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(colorArgb = it)))
            }
        )
    }

    // Corner Radius
    PropSection("Corner Radius: ${widget.style.cornerRadius.toInt()}dp") {
        Slider(
            value = widget.style.cornerRadius,
            onValueChange = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(cornerRadius = it)))
            },
            valueRange = 0f..28f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4F46E5),
                activeTrackColor = Color(0xFF4F46E5)
            )
        )
    }

    // Opacity
    PropSection("Opacity: ${(widget.style.opacity * 100).toInt()}%") {
        Slider(
            value = widget.style.opacity,
            onValueChange = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(opacity = it)))
            },
            valueRange = 0.2f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4F46E5),
                activeTrackColor = Color(0xFF4F46E5)
            )
        )
    }

    // Text Size
    PropSection("Text Size: ${widget.style.textSize.toInt()}sp") {
        Slider(
            value = widget.style.textSize,
            onValueChange = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(textSize = it)))
            },
            valueRange = 9f..22f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4F46E5),
                activeTrackColor = Color(0xFF4F46E5)
            )
        )
    }

    // Shadow & Glow toggles
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TogglePill(
            label = "Shadow",
            checked = widget.style.shadowEnabled,
            onToggle = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(shadowEnabled = it)))
            },
            modifier = Modifier.weight(1f)
        )
        TogglePill(
            label = "Glow",
            checked = widget.style.glowEnabled,
            onToggle = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(glowEnabled = it)))
            },
            modifier = Modifier.weight(1f)
        )
    }
}

// ─── Touchpad Widget Properties ───────────────────────────────────────────────

@Composable
private fun TouchpadWidgetProperties(
    widget: ConsoleWidget.TouchpadWidget,
    viewModel: ConsoleBuilderViewModel
) {
    PropSection("Sensitivity: ${String.format("%.1f", widget.sensitivity)}x") {
        Slider(
            value = widget.sensitivity,
            onValueChange = { viewModel.updateWidget(widget.copy(sensitivity = it)) },
            valueRange = 0.5f..4f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4F46E5),
                activeTrackColor = Color(0xFF4F46E5)
            )
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TogglePill(
            label = "Left Click",
            checked = widget.showLeftClick,
            onToggle = { viewModel.updateWidget(widget.copy(showLeftClick = it)) },
            modifier = Modifier.weight(1f)
        )
        TogglePill(
            label = "Right Click",
            checked = widget.showRightClick,
            onToggle = { viewModel.updateWidget(widget.copy(showRightClick = it)) },
            modifier = Modifier.weight(1f)
        )
    }
    TogglePill(
        label = "Scroll Enabled",
        checked = widget.scrollEnabled,
        onToggle = { viewModel.updateWidget(widget.copy(scrollEnabled = it)) },
        modifier = Modifier.fillMaxWidth()
    )
}

// ─── DPad Widget Properties ───────────────────────────────────────────────────

@Composable
private fun DPadWidgetProperties(
    widget: ConsoleWidget.DPadWidget,
    viewModel: ConsoleBuilderViewModel
) {
    val fields = listOf(
        "Up Key" to widget.upKey,
        "Down Key" to widget.downKey,
        "Left Key" to widget.leftKey,
        "Right Key" to widget.rightKey
    )
    fields.forEach { (label, value) ->
        PropSection(label) {
            Text(
                value.uppercase(),
                fontSize = 13.sp,
                color = Color(0xFF4F46E5),
                fontWeight = FontWeight.Medium
            )
        }
    }
    Text(
        "D-Pad keys configured at creation. Re-add to change.",
        fontSize = 11.sp, color = Color(0xFF94A3B8)
    )
}

// ─── Label Widget Properties ──────────────────────────────────────────────────

@Composable
private fun LabelWidgetProperties(
    widget: ConsoleWidget.LabelWidget,
    viewModel: ConsoleBuilderViewModel
) {
    PropSection("Text") {
        OutlinedTextField(
            value = widget.text,
            onValueChange = { viewModel.updateWidget(widget.copy(text = it)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF4F46E5),
                unfocusedBorderColor = Color(0xFFE2E8F0)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
    PropSection("Text Size: ${widget.style.textSize.toInt()}sp") {
        Slider(
            value = widget.style.textSize,
            onValueChange = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(textSize = it)))
            },
            valueRange = 10f..32f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4F46E5),
                activeTrackColor = Color(0xFF4F46E5)
            )
        )
    }
    PropSection("Text Color") {
        ColorPicker(
            selectedArgb = widget.style.borderColorArgb,
            onColorSelected = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(borderColorArgb = it)))
            }
        )
    }
}

// ─── Joystick Widget Properties ───────────────────────────────────────────────

@Composable
private fun JoystickWidgetProperties(
    widget: ConsoleWidget.JoystickWidget,
    viewModel: ConsoleBuilderViewModel
) {
    PropSection("Sensitivity: ${String.format("%.1f", widget.sensitivity)}x") {
        Slider(
            value = widget.sensitivity,
            onValueChange = { viewModel.updateWidget(widget.copy(sensitivity = it)) },
            valueRange = 0.5f..3f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4F46E5),
                activeTrackColor = Color(0xFF4F46E5)
            )
        )
    }
    PropSection("Color") {
        ColorPicker(
            selectedArgb = widget.style.colorArgb,
            onColorSelected = {
                viewModel.updateWidget(widget.copy(style = widget.style.copy(colorArgb = it)))
            }
        )
    }
}

// ─── Shared Composables ───────────────────────────────────────────────────────

@Composable
private fun PropSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
        content()
    }
}

@Composable
private fun ColorPicker(selectedArgb: Long, onColorSelected: (Long) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BUTTON_COLOR_PRESETS.forEach { (argb, _) ->
            val selected = selectedArgb == argb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (selected) 3.dp else 0.dp,
                        color = Color.White,
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(argb) }
            ) {
                if (selected) {
                    Icon(
                        Icons.Default.Check, "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TogglePill(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = Color(0xFF1E293B))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.height(20.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF4F46E5)
            )
        )
    }
}
