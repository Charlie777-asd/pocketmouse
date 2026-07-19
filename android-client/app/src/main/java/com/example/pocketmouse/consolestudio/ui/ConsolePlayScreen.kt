package com.example.pocketmouse.consolestudio.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pocketmouse.consolestudio.data.model.*
import com.example.pocketmouse.consolestudio.viewmodel.ConsoleBuilderViewModel
import com.example.pocketmouse.network.NetworkClient
import java.io.File
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.*

@Composable
fun ConsolePlayScreen(
    consoleId: String,
    onNavigateBack: () -> Unit,
    playViewModel: ConsoleBuilderViewModel = viewModel()
) {
    val context = LocalContext.current
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    val uiState by playViewModel.uiState.collectAsState()
    val isConnected by NetworkClient.isConnected.collectAsState()

    // Load console
    LaunchedEffect(consoleId) {
        playViewModel.loadConsole(consoleId)
    }

    // Lock orientation
    DisposableEffect(uiState.console.orientation) {
        val activity = context as? Activity
        val prev = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = when (uiState.console.orientation) {
            ConsoleOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            ConsoleOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        onDispose { activity?.requestedOrientation = prev }
    }

    var canvasW by remember { mutableStateOf(0f) }
    var canvasH by remember { mutableStateOf(0f) }
    var showExitHint by remember { mutableStateOf(true) }

    // Auto-hide exit hint
    LaunchedEffect(Unit) {
        delay(3000)
        showExitHint = false
    }

    fun vibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION") vibrator?.vibrate(18)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        PlayModeBackground(console = uiState.console)

        // Canvas area (full screen)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    canvasW = it.size.width.toFloat()
                    canvasH = it.size.height.toFloat()
                }
        ) {
            if (!uiState.isLoading && canvasW > 0f && canvasH > 0f) {
                uiState.console.widgets.forEach { widget ->
                    PlayModeWidget(
                        widget = widget,
                        canvasW = canvasW,
                        canvasH = canvasH,
                        onVibrate = { vibrate() }
                    )
                }
            }

            // Loading state
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }
        }

        // Top HUD (minimal, non-intrusive)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Exit button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onNavigateBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close, "Exit Play Mode",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Console name
            AnimatedVisibility(
                visible = showExitHint,
                enter = fadeIn(),
                exit = fadeOut(tween(800))
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        uiState.console.name,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Connection pill (top right)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (isConnected) Color(0x9910B981) else Color(0x99EF4444)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Text(
                    if (isConnected) "LIVE" else "OFFLINE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = Color.White
                )
            }
        }
    }
}

// ─── Play Mode Background ─────────────────────────────────────────────────────

@Composable
private fun PlayModeBackground(console: ConsoleConfig) {
    when (val bg = console.background) {
        is ConsoleBackground.SolidColor -> {
            Box(modifier = Modifier.fillMaxSize().background(Color(bg.colorArgb)))
        }
        is ConsoleBackground.Gradient -> {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    if (bg.isHorizontal)
                        Brush.horizontalGradient(listOf(Color(bg.startColorArgb), Color(bg.endColorArgb)))
                    else
                        Brush.verticalGradient(listOf(Color(bg.startColorArgb), Color(bg.endColorArgb)))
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
}

// ─── Play Mode Widget ─────────────────────────────────────────────────────────

@Composable
private fun PlayModeWidget(
    widget: ConsoleWidget,
    canvasW: Float,
    canvasH: Float,
    onVibrate: () -> Unit
) {
    val b = widget.bounds
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (b.x * canvasW).toInt(),
                    (b.y * canvasH).toInt()
                )
            }
            .size(
                width = with(density) { (b.width * canvasW).toDp() },
                height = with(density) { (b.height * canvasH).toDp() }
            )
    ) {
        when (widget) {
            is ConsoleWidget.ButtonWidget -> PlayButton(widget = widget, onVibrate = onVibrate)
            is ConsoleWidget.TouchpadWidget -> PlayTouchpad(widget = widget, onVibrate = onVibrate)
            is ConsoleWidget.DPadWidget -> PlayDPad(widget = widget, onVibrate = onVibrate)
            is ConsoleWidget.JoystickWidget -> PlayJoystick(widget = widget, onVibrate = onVibrate)
            is ConsoleWidget.LabelWidget -> PlayLabel(widget = widget)
        }
    }
}

// ─── Play Button ──────────────────────────────────────────────────────────────

@Composable
private fun PlayButton(
    widget: ConsoleWidget.ButtonWidget,
    onVibrate: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "btn_scale_${widget.id}"
    )
    val color = Color(widget.style.colorArgb)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(scaleX = scale, scaleY = scale, alpha = widget.style.opacity)
            .then(
                if (widget.style.shadowEnabled)
                    Modifier.shadow(
                        if (isPressed) 2.dp else 8.dp,
                        RoundedCornerShape(widget.style.cornerRadius.dp),
                        ambientColor = color.copy(alpha = 0.4f),
                        spotColor = color.copy(alpha = 0.5f)
                    )
                else Modifier
            )
            .clip(RoundedCornerShape(widget.style.cornerRadius.dp))
            .background(color)
            .border(
                widget.style.borderWidth.dp,
                Color(widget.style.borderColorArgb).copy(alpha = 0.25f),
                RoundedCornerShape(widget.style.cornerRadius.dp)
            )
            .pointerInput(widget.id, widget.keys) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        onVibrate()
                        val keys = widget.keys.trim()
                        if (keys.isNotBlank()) {
                            NetworkClient.sendRaw("KEYDOWN:$keys")
                        }
                        tryAwaitRelease()
                        isPressed = false
                        if (keys.isNotBlank()) {
                            NetworkClient.sendRaw("KEYUP:$keys")
                        }
                    }
                )
            }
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
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = (widget.style.textSize * 0.65f).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

// ─── Play Touchpad ────────────────────────────────────────────────────────────

@Composable
private fun PlayTouchpad(
    widget: ConsoleWidget.TouchpadWidget,
    onVibrate: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var lastPos by remember { mutableStateOf(Offset.Zero) }
    var isFirstTouch by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(widget.style.colorArgb))
            .border(
                1.5.dp,
                Color(widget.style.borderColorArgb),
                RoundedCornerShape(16.dp)
            )
            .pointerInput(widget.id, widget.sensitivity) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isFirstTouch = true
                    lastPos = down.position

                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            if (!isFirstTouch) {
                                val dx = (change.position.x - lastPos.x) * widget.sensitivity
                                val dy = (change.position.y - lastPos.y) * widget.sensitivity
                                if (dx != 0f || dy != 0f) {
                                    NetworkClient.moveMouse(dx, dy)
                                }
                            }
                            isFirstTouch = false
                            lastPos = change.position
                            change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Click buttons row at bottom
        if (widget.showLeftClick || widget.showRightClick) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (widget.showLeftClick) {
                    ClickButton(label = "L", onClick = {
                        onVibrate()
                        NetworkClient.clickMouse("left")
                    })
                }
                if (widget.showRightClick) {
                    ClickButton(label = "R", onClick = {
                        onVibrate()
                        NetworkClient.clickMouse("right")
                    })
                }
            }
        }
        // Scroll hint
        if (widget.scrollEnabled) {
            Column(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp, "Scroll Up",
                    tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(16.dp)
                )
                Icon(
                    Icons.Default.KeyboardArrowDown, "Scroll Down",
                    tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ClickButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp, 22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.2f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ─── Play D-Pad ───────────────────────────────────────────────────────────────

@Composable
private fun PlayDPad(
    widget: ConsoleWidget.DPadWidget,
    onVibrate: () -> Unit
) {
    val color = Color(widget.style.colorArgb)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .shadow(6.dp, CircleShape,
                ambientColor = color.copy(alpha = 0.3f),
                spotColor = color.copy(alpha = 0.4f))
            .clip(CircleShape)
            .border(2.dp, color.copy(alpha = 0.6f), CircleShape)
            .background(Color(0xFF1E293B))
    ) {
        val directions = listOf(
            Triple(widget.upKey, Icons.Default.KeyboardArrowUp, Alignment.TopCenter),
            Triple(widget.downKey, Icons.Default.KeyboardArrowDown, Alignment.BottomCenter),
            Triple(widget.leftKey, Icons.Default.KeyboardArrowLeft, Alignment.CenterStart),
            Triple(widget.rightKey, Icons.Default.KeyboardArrowRight, Alignment.CenterEnd)
        )
        directions.forEach { (key, icon, align) ->
            var isPressed by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .align(align)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isPressed) color.copy(alpha = 0.3f) else Color.Transparent)
                    .pointerInput(key) {
                        detectTapGestures(
                            onPress = {
                                isPressed = true
                                onVibrate()
                                NetworkClient.sendRaw("KEYDOWN:$key")
                                tryAwaitRelease()
                                isPressed = false
                                NetworkClient.sendRaw("KEYUP:$key")
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, key, tint = color, modifier = Modifier.size(28.dp))
            }
        }
    }
}

// ─── Play Joystick ────────────────────────────────────────────────────────────

@Composable
private fun PlayJoystick(
    widget: ConsoleWidget.JoystickWidget,
    onVibrate: () -> Unit
) {
    val color = Color(widget.style.colorArgb)
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }
    var maxRadius by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .border(2.dp, color.copy(alpha = 0.4f), CircleShape)
            .background(Color(0xFF1E293B))
            .onGloballyPositioned {
                maxRadius = it.size.width / 2f * 0.6f
            }
            .pointerInput(widget.id, widget.sensitivity) {
                detectDragGestures(
                    onDragStart = { onVibrate() },
                    onDragEnd = {
                        thumbOffset = Offset.Zero
                    }
                ) { _, drag ->
                    val newOffset = Offset(
                        x = (thumbOffset.x + drag.x).coerceIn(-maxRadius, maxRadius),
                        y = (thumbOffset.y + drag.y).coerceIn(-maxRadius, maxRadius)
                    )
                    thumbOffset = newOffset
                    // Send as mouse movement for joystick-driven navigation
                    val dx = newOffset.x * widget.sensitivity * 0.15f
                    val dy = newOffset.y * widget.sensitivity * 0.15f
                    if (kotlin.math.abs(dx) > 0.5f || kotlin.math.abs(dy) > 0.5f) {
                        NetworkClient.moveMouse(dx, dy)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Thumb
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(thumbOffset.x.toInt(), thumbOffset.y.toInt())
                }
                .size(28.dp)
                .clip(CircleShape)
                .shadow(4.dp, CircleShape)
                .background(color.copy(alpha = 0.85f))
        )
    }
}

// ─── Play Label ───────────────────────────────────────────────────────────────

@Composable
private fun PlayLabel(widget: ConsoleWidget.LabelWidget) {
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
