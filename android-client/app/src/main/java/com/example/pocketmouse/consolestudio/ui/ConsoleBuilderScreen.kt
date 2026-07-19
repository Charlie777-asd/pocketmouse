package com.example.pocketmouse.consolestudio.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pocketmouse.consolestudio.data.model.*
import com.example.pocketmouse.consolestudio.viewmodel.BuilderMode
import com.example.pocketmouse.consolestudio.viewmodel.ConsoleBuilderViewModel
import com.example.pocketmouse.consolestudio.viewmodel.ResizeCorner
import java.io.File
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale

// ─── Garage Categories ────────────────────────────────────────────────────────

private enum class GarageCategory(val label: String) {
    BUTTONS("Buttons"),
    CONTROLS("Controls"),
    UTILITIES("Utilities")
}

private data class GarageItem(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val category: GarageCategory,
    val factory: () -> ConsoleWidget
)

private val GARAGE_ITEMS = listOf(
    GarageItem("Button", Icons.Default.CropSquare, GarageCategory.BUTTONS) {
        ConsoleWidget.ButtonWidget(label = "BTN", keys = "")
    },
    GarageItem("Touchpad", Icons.Default.TouchApp, GarageCategory.CONTROLS) {
        ConsoleWidget.TouchpadWidget()
    },
    GarageItem("D-Pad", Icons.Default.Games, GarageCategory.CONTROLS) {
        ConsoleWidget.DPadWidget()
    },
    GarageItem("Joystick", Icons.Default.Adjust, GarageCategory.CONTROLS) {
        ConsoleWidget.JoystickWidget()
    },
    GarageItem("Label", Icons.Default.TextFields, GarageCategory.UTILITIES) {
        ConsoleWidget.LabelWidget(text = "Label")
    }
)

// ─── Builder Screen ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleBuilderScreen(
    consoleId: String?,
    initialConfig: ConsoleConfig?,
    onNavigateBack: () -> Unit,
    onPlay: (String) -> Unit,
    builderViewModel: ConsoleBuilderViewModel = viewModel()
) {
    val context = LocalContext.current
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    val uiState by builderViewModel.uiState.collectAsState()

    // Lock orientation based on console config
    DisposableEffect(uiState.console.orientation) {
        val activity = context as? Activity
        val prev = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = when (uiState.console.orientation) {
            ConsoleOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            ConsoleOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        onDispose { activity?.requestedOrientation = prev }
    }

    // Load console
    LaunchedEffect(consoleId, initialConfig) {
        when {
            initialConfig != null -> builderViewModel.setConsole(initialConfig)
            consoleId != null -> builderViewModel.loadConsole(consoleId)
        }
    }

    val selectedWidget = uiState.selectedWidgetId?.let { id ->
        uiState.console.widgets.find { it.id == id }
    }

    var canvasW by remember { mutableStateOf(0f) }
    var canvasH by remember { mutableStateOf(0f) }
    var garageCategory by remember { mutableStateOf(GarageCategory.BUTTONS) }
    var garageSearchQuery by remember { mutableStateOf("") }
    var showProperties by remember { mutableStateOf(false) }
    var showSaveSuccess by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    // Show properties when widget is selected
    LaunchedEffect(uiState.selectedWidgetId) {
        showProperties = uiState.selectedWidgetId != null
    }

    fun vibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION") vibrator?.vibrate(20)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF1F5F9))) {
        // ── Toolbar ────────────────────────────────────────────────────────────
        BuilderToolbar(
            consoleName = uiState.console.name,
            mode = uiState.mode,
            showGrid = uiState.showGrid,
            snapToGrid = uiState.snapToGrid,
            canUndo = uiState.console.widgets.size > 0 && uiState.undoStack.isNotEmpty(),
            isSaving = uiState.isSaving,
            onBack = onNavigateBack,
            onRename = { showRenameDialog = true },
            onToggleGrid = { builderViewModel.toggleGrid() },
            onToggleSnap = { builderViewModel.toggleSnapToGrid() },
            onUndo = { builderViewModel.undo(); vibrate() },
            onSave = {
                builderViewModel.save { showSaveSuccess = true }
                vibrate()
            },
            onPlay = {
                builderViewModel.save {
                    if (uiState.console.id.isNotBlank()) {
                        onPlay(uiState.console.id)
                    }
                }
                vibrate()
            }
        )

        // ── Canvas ─────────────────────────────────────────────────────────────
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Canvas surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .onGloballyPositioned {
                        canvasW = it.size.width.toFloat()
                        canvasH = it.size.height.toFloat()
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            builderViewModel.clearSelection()
                            showProperties = false
                        })
                    }
            ) {
                // Background
                BuilderCanvasBackground(console = uiState.console, showGrid = uiState.showGrid)

                // Widgets
                if (canvasW > 0f && canvasH > 0f) {
                    uiState.console.widgets.forEach { widget ->
                        val isSelected = widget.id == uiState.selectedWidgetId
                        BuilderWidget(
                            widget = widget,
                            isSelected = isSelected,
                            canvasW = canvasW,
                            canvasH = canvasH,
                            onClick = {
                                builderViewModel.selectWidget(widget.id)
                                vibrate()
                            },
                            onMove = { dx, dy ->
                                builderViewModel.moveWidget(widget.id, dx, dy, canvasW, canvasH)
                            },
                            onResizeCorner = { dx, dy, corner ->
                                builderViewModel.resizeWidget(widget.id, dx, dy, corner, canvasW, canvasH)
                            }
                        )
                    }
                }

                // Mode hint — use explicit androidx.compose.animation.AnimatedVisibility
                // to avoid ColumnScope.AnimatedVisibility being resolved by the outer Column
                val widgetsEmpty = uiState.console.widgets.isEmpty()
                androidx.compose.animation.AnimatedVisibility(
                    visible = widgetsEmpty,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .fillMaxSize()
                        .wrapContentSize(Alignment.Center)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.AddBox, "Add widgets",
                            tint = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            "Drag widgets from the Garage below\nto start building your controller",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Properties panel — anchor to CenterEnd, explicit AnimatedVisibility call
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(240.dp)
                    .fillMaxHeight()
                    .padding(end = 4.dp, top = 8.dp, bottom = 8.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showProperties && selectedWidget != null,
                    enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        selectedWidget?.let { widget ->
                            ButtonPropertiesPanel(
                                widget = widget,
                                viewModel = builderViewModel,
                                onClose = {
                                    showProperties = false
                                    builderViewModel.clearSelection()
                                }
                            )
                        }
                    }
                }
            }
        }

        // ── Garage ─────────────────────────────────────────────────────────────
        androidx.compose.animation.AnimatedVisibility(
            visible = uiState.mode == BuilderMode.SELECT,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Category tabs + search
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GarageCategory.entries.forEach { cat ->
                            val selected = garageCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) Color(0xFF4F46E5) else Color(0xFFF1F5F9)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { garageCategory = cat }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    cat.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) Color.White else Color(0xFF64748B)
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        // Tiny search
                        OutlinedTextField(
                            value = garageSearchQuery,
                            onValueChange = { garageSearchQuery = it },
                            placeholder = { Text("Search…", fontSize = 11.sp, color = Color(0xFF94A3B8)) },
                            singleLine = true,
                            modifier = Modifier.width(100.dp).height(36.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF4F46E5),
                                unfocusedBorderColor = Color(0xFFE2E8F0)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    // Widget chips
                    val filtered = GARAGE_ITEMS.filter { item ->
                        item.category == garageCategory &&
                                (garageSearchQuery.isBlank() ||
                                        item.label.contains(garageSearchQuery, ignoreCase = true))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        filtered.forEach { item ->
                            GarageChip(
                                item = item,
                                onDrop = {
                                    val widget = item.factory()
                                    builderViewModel.addWidget(widget)
                                    vibrate()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Save success snackbar
    if (showSaveSuccess) {
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(1500)
            showSaveSuccess = false
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Snackbar(
                modifier = Modifier.padding(16.dp),
                containerColor = Color(0xFF10B981),
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Check, "Saved", modifier = Modifier.size(18.dp))
                    Text("Console saved!", fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    // Rename dialog
    if (showRenameDialog) {
        var nameInput by remember { mutableStateOf(uiState.console.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Rename Console", fontWeight = FontWeight.Bold, color = Color(0xFF1E293B)) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4F46E5),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        builderViewModel.updateConsoleName(nameInput.trim().ifBlank { "My Console" })
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Rename", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRenameDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) { Text("Cancel", color = Color(0xFF64748B)) }
            }
        )
    }
}

// ─── Toolbar ──────────────────────────────────────────────────────────────────

@Composable
private fun BuilderToolbar(
    consoleName: String,
    mode: BuilderMode,
    showGrid: Boolean,
    snapToGrid: Boolean,
    canUndo: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSnap: () -> Unit,
    onUndo: () -> Unit,
    onSave: () -> Unit,
    onPlay: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF1E293B), modifier = Modifier.size(20.dp))
            }

            // Console name (tappable to rename)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onRename() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    consoleName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B),
                    maxLines = 1
                )
                Icon(
                    Icons.Default.Edit, "Rename",
                    tint = Color(0xFF94A3B8), modifier = Modifier.size(14.dp)
                )
            }

            // Grid toggle
            ToolbarIconButton(
                icon = Icons.Default.GridOn,
                label = "Grid",
                active = showGrid,
                onClick = onToggleGrid
            )

            // Snap toggle
            ToolbarIconButton(
                icon = Icons.Default.GridView,
                label = "Snap",
                active = snapToGrid,
                onClick = onToggleSnap
            )

            // Undo
            ToolbarIconButton(
                icon = Icons.Default.Undo,
                label = "Undo",
                active = false,
                enabled = canUndo,
                onClick = onUndo
            )

            // Save
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = Color(0xFF4F46E5),
                    strokeWidth = 2.dp
                )
            } else {
                ToolbarIconButton(
                    icon = Icons.Default.Save,
                    label = "Save",
                    active = false,
                    onClick = onSave
                )
            }

            // Play
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF4F46E5))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onPlay() }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, "Play", tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Play", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFFEEF2FF) else Color.Transparent)
    ) {
        Icon(
            icon, label,
            tint = when {
                !enabled -> Color(0xFFCBD5E1)
                active -> Color(0xFF4F46E5)
                else -> Color(0xFF64748B)
            },
            modifier = Modifier.size(18.dp)
        )
    }
}

// ─── Canvas Background ────────────────────────────────────────────────────────

@Composable
private fun BuilderCanvasBackground(
    console: ConsoleConfig,
    showGrid: Boolean
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        when (val bg = console.background) {
            is ConsoleBackground.SolidColor -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(bg.colorArgb))
                )
            }
            is ConsoleBackground.Gradient -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (bg.isHorizontal)
                                Brush.horizontalGradient(
                                    listOf(Color(bg.startColorArgb), Color(bg.endColorArgb))
                                )
                            else
                                Brush.verticalGradient(
                                    listOf(Color(bg.startColorArgb), Color(bg.endColorArgb))
                                )
                        )
                )
            }
            is ConsoleBackground.GalleryImage -> {
                val bitmap = remember(bg.path) {
                    val file = File(bg.path)
                    if (file.exists()) {
                        try { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }
                        catch (e: Exception) { null }
                    } else null
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1E293B)))
                }
            }
            is ConsoleBackground.BlurredImage -> {
                val bitmap = remember(bg.path) {
                    val file = File(bg.path)
                    if (file.exists()) {
                        try { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }
                        catch (e: Exception) { null }
                    } else null
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1E293B)))
                }
            }
        }

        // Grid overlay
        if (showGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 32.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.10f)
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }
    }
}

// ─── Widget Renderer ──────────────────────────────────────────────────────────

@Composable
private fun BuilderWidget(
    widget: ConsoleWidget,
    isSelected: Boolean,
    canvasW: Float,
    canvasH: Float,
    onClick: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResizeCorner: (Float, Float, ResizeCorner) -> Unit
) {
    val b = widget.bounds
    val pxX = b.x * canvasW
    val pxY = b.y * canvasH
    val pxW = b.width * canvasW
    val pxH = b.height * canvasH

    var offsetX by remember(widget.id, canvasW) { mutableStateOf(pxX) }
    var offsetY by remember(widget.id, canvasH) { mutableStateOf(pxY) }
    var sizeW by remember(widget.id, canvasW) { mutableStateOf(pxW) }
    var sizeH by remember(widget.id, canvasH) { mutableStateOf(pxH) }

    LaunchedEffect(b, canvasW, canvasH) {
        offsetX = b.x * canvasW
        offsetY = b.y * canvasH
        sizeW = b.width * canvasW
        sizeH = b.height * canvasH
    }

    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .offset {
                IntOffset(offsetX.toInt(), offsetY.toInt())
            }
            .size(
                width = with(density) { sizeW.toDp() },
                height = with(density) { sizeH.toDp() }
            )
    ) {
        // Widget body — not draggable when locked
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!widget.locked) {
                        Modifier.pointerInput(widget.id) {
                            detectDragGestures { _, drag ->
                                val newX = (offsetX + drag.x).coerceIn(0f, canvasW - sizeW)
                                val newY = (offsetY + drag.y).coerceIn(0f, canvasH - sizeH)
                                offsetX = newX
                                offsetY = newY
                                onMove(drag.x, drag.y)
                            }
                        }
                    } else Modifier
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            WidgetVisual(widget = widget, isSelected = isSelected)
        }

        // Selection border
        if (isSelected) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = Color(0xFF4F46E5),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Resize handles when selected and not locked
        if (isSelected && !widget.locked) {
            BuilderResizeHandles(onResize = onResizeCorner)
        }

        // Lock icon when locked
        if (widget.locked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF64748B).copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Lock, "Locked",
                    tint = Color.White, modifier = Modifier.size(8.dp)
                )
            }
        }
    }
}

// ─── Widget Visual ────────────────────────────────────────────────────────────

@Composable
private fun WidgetVisual(widget: ConsoleWidget, isSelected: Boolean) {
    when (widget) {
        is ConsoleWidget.ButtonWidget -> ButtonVisual(widget, isSelected)
        is ConsoleWidget.TouchpadWidget -> TouchpadVisual(widget)
        is ConsoleWidget.DPadWidget -> DPadVisual(widget)
        is ConsoleWidget.JoystickWidget -> JoystickVisual(widget)
        is ConsoleWidget.LabelWidget -> LabelVisual(widget)
    }
}

@Composable
private fun ButtonVisual(widget: ConsoleWidget.ButtonWidget, isSelected: Boolean) {
    val color = Color(widget.style.colorArgb)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(alpha = widget.style.opacity)
            .then(
                if (widget.style.shadowEnabled)
                    Modifier.shadow(6.dp, RoundedCornerShape(widget.style.cornerRadius.dp),
                        ambientColor = color.copy(alpha = 0.4f),
                        spotColor = color.copy(alpha = 0.5f))
                else Modifier
            )
            .clip(RoundedCornerShape(widget.style.cornerRadius.dp))
            .background(color)
            .border(
                width = widget.style.borderWidth.dp,
                color = Color(widget.style.borderColorArgb).copy(alpha = 0.3f),
                shape = RoundedCornerShape(widget.style.cornerRadius.dp)
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Text(
                widget.label,
                color = Color.White,
                fontSize = widget.style.textSize.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 3
            )
            if (widget.keys.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    widget.keys.uppercase(),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = (widget.style.textSize * 0.68f).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TouchpadVisual(widget: ConsoleWidget.TouchpadWidget) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(widget.style.colorArgb))
            .border(
                1.5.dp,
                Color(widget.style.borderColorArgb),
                RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.TouchApp, "Touchpad",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(28.dp)
            )
            Text(
                "Touchpad",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp
            )
            if (widget.showLeftClick || widget.showRightClick) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (widget.showLeftClick) {
                        Box(
                            modifier = Modifier
                                .size(24.dp, 12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                        )
                    }
                    if (widget.showRightClick) {
                        Box(
                            modifier = Modifier
                                .size(24.dp, 12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DPadVisual(widget: ConsoleWidget.DPadWidget) {
    val color = Color(widget.style.colorArgb)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .shadow(4.dp, CircleShape,
                ambientColor = color.copy(alpha = 0.3f),
                spotColor = color.copy(alpha = 0.4f))
            .clip(CircleShape)
            .border(2.dp, color.copy(alpha = 0.6f), CircleShape)
            .background(Color(0xFF1E293B)),
        contentAlignment = Alignment.Center
    ) {
        Text("D\nPad", color = color, fontSize = 10.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun JoystickVisual(widget: ConsoleWidget.JoystickWidget) {
    val color = Color(widget.style.colorArgb)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .border(2.dp, color.copy(alpha = 0.5f), CircleShape)
            .background(Color(0xFF1E293B)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.4f)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun LabelVisual(widget: ConsoleWidget.LabelWidget) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            widget.text,
            color = Color(widget.style.borderColorArgb),
            fontSize = widget.style.textSize.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

// ─── Resize Handles ───────────────────────────────────────────────────────────

@Composable
private fun BuilderResizeHandles(
    onResize: (Float, Float, ResizeCorner) -> Unit
) {
    val handleSize = 14.dp
    @Composable
    fun Handle(corner: ResizeCorner, alignment: Alignment) {
        Box(modifier = Modifier.fillMaxSize().wrapContentSize(alignment)) {
            Box(
                modifier = Modifier
                    .size(handleSize)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFF4F46E5))
                    .border(2.dp, Color.White, CircleShape)
                    .pointerInput(corner) {
                        detectDragGestures { _, drag ->
                            onResize(drag.x, drag.y, corner)
                        }
                    }
            )
        }
    }
    Box(Modifier.fillMaxSize()) {
        Handle(ResizeCorner.TOP_LEFT, Alignment.TopStart)
        Handle(ResizeCorner.TOP_RIGHT, Alignment.TopEnd)
        Handle(ResizeCorner.BOTTOM_LEFT, Alignment.BottomStart)
        Handle(ResizeCorner.BOTTOM_RIGHT, Alignment.BottomEnd)
    }
}

// ─── Garage Chip ──────────────────────────────────────────────────────────────

@Composable
private fun GarageChip(
    item: GarageItem,
    onDrop: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(70.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .clickable(onClick = onDrop)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            item.icon, item.label,
            tint = Color(0xFF4F46E5),
            modifier = Modifier.size(22.dp)
        )
        Text(
            item.label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF1E293B),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
