package com.example.pocketmouse.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import com.example.pocketmouse.ui.components.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.pocketmouse.network.NetworkClient
import com.example.pocketmouse.ui.theme.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.*
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouchpadScreen(
    onNavigateBack: () -> Unit,
    onNavigateToConsole: (Int) -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember(context) {
        context.getSharedPreferences("pocket_mouse_prefs", Context.MODE_PRIVATE)
    }
    var customBgPath by remember {
        mutableStateOf(sharedPrefs.getString("custom_background_path", null))
    }
    val hasCustomBg = !customBgPath.isNullOrEmpty()

    DisposableEffect(sharedPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "custom_background_path") {
                customBgPath = sharedPrefs.getString("custom_background_path", null)
            }
        }
        sharedPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            sharedPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    var textInput by remember { mutableStateOf("") }
    var touchpadSensitivity by remember { mutableStateOf(1.5f) }

    var isKeyboardVisible by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (spokenText.isNotEmpty()) {
                NetworkClient.sendText(spokenText)
            }
        }
    }

    fun startSpeechToText() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to type...")
        }
        try {
            speechRecognizerLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Speech recognition not supported on this device", Toast.LENGTH_SHORT).show()
        }
    }

    // Haptic feedback function
    fun triggerVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(30)
        }
    }

    AppBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            // Header toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = if (hasCustomBg) Color.White else TextDark
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TOUCHPAD",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasCustomBg) Color.White else PrimaryBlue
                    )
                    Text(
                        text = "Tap to Click",
                        fontSize = 11.sp,
                        color = if (hasCustomBg) Color.White.copy(alpha = 0.7f) else TextMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeTab == 0) {
                        IconButton(onClick = { isKeyboardVisible = !isKeyboardVisible }) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = "Toggle Keyboard",
                                tint = if (isKeyboardVisible) PrimaryBlue else if (hasCustomBg) Color.White else TextDark
                            )
                        }
                    }
                    IconButton(onClick = { startSpeechToText() }) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Type",
                            tint = if (hasCustomBg) Color.White else TextDark
                        )
                    }
                    if (activeTab != 0) {
                        IconButton(onClick = {
                            triggerVibration()
                            NetworkClient.disconnect()
                            onNavigateBack()
                        }) {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = "Disconnect",
                                tint = Color.Red,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        IconButton(onClick = { showHelpDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = if (hasCustomBg) Color.White else TextDark
                            )
                        }
                    }
                }
            }

            if (!isKeyboardVisible) {
                // Premium Segmented Tab Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hasCustomBg) Color.White.copy(alpha = 0.2f) else Color.White)
                        .border(1.dp, if (hasCustomBg) Color.White.copy(alpha = 0.3f) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf("🖱️ Touch", "🚀 Launch", "🖥️ System", "📊 Slides")
                    tabs.forEachIndexed { index, tabTitle ->
                        val isSelected = index == 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) Brush.horizontalGradient(colors = listOf(PrimaryBlue, PrimaryBlue.copy(alpha = 0.7f)))
                                    else Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable {
                                    triggerVibration()
                                    if (index == 0) {
                                        activeTab = 0
                                    } else {
                                        isKeyboardVisible = false
                                        onNavigateToConsole(index)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else if (hasCustomBg) Color.White else TextDark
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Sensitivity Slider Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sensitivity: ${"%.1f".format(touchpadSensitivity)}x",
                            fontSize = 12.sp,
                            color = TextMuted,
                            modifier = Modifier.width(110.dp)
                        )
                        Slider(
                            value = touchpadSensitivity,
                            onValueChange = { touchpadSensitivity = it },
                            valueRange = 0.5f..3.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = PrimaryBlue,
                                activeTrackColor = PrimaryBlue,
                                inactiveTrackColor = Color(0xFFD6E4FF)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Touchpad Grid Area
                    TouchpadGrid(
                        touchpadSensitivity = touchpadSensitivity,
                        triggerVibration = { triggerVibration() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp)
                    )

                    if (isKeyboardVisible) {
                        LaptopKeyboard(
                            onMicClick = { startSpeechToText() },
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        // Click Buttons Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            TouchpadActionBtn(
                                text = "LEFT CLICK",
                                iconStr = "🖱",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    triggerVibration()
                                    NetworkClient.clickMouse("left")
                                }
                            )
                            TouchpadActionBtn(
                                text = "RIGHT CLICK",
                                iconStr = "🖱",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    triggerVibration()
                                    NetworkClient.clickMouse("right")
                                }
                            )
                        }

                        // Scroll Buttons Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            TouchpadActionBtn(
                                text = "SCROLL UP",
                                iconStr = "▲",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    triggerVibration()
                                    NetworkClient.scrollMouse("up")
                                }
                            )
                            TouchpadActionBtn(
                                text = "SCROLL DOWN",
                                iconStr = "▼",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    triggerVibration()
                                    NetworkClient.scrollMouse("down")
                                }
                            )
                        }

                        // Shortcut keys Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val shortcutKeys = listOf("COPY", "PASTE", "UNDO", "REDO")
                            shortcutKeys.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1E293B))
                                        .border(
                                            BorderStroke(
                                                1.5.dp,
                                                Brush.linearGradient(
                                                    colors = listOf(PrimaryBlue.copy(alpha = 0.8f), PrimaryBlue.copy(alpha = 0.1f))
                                                )
                                            ),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            triggerVibration()
                                            NetworkClient.sendKey(key.lowercase())
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Disconnect Button
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(6.dp, RoundedCornerShape(16.dp))
                    .clickable {
                        triggerVibration()
                        NetworkClient.disconnect()
                        onNavigateBack()
                    },
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(TouchpadGradientStart, TouchpadGradientEnd)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "Disconnect",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "DISCONNECT",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Help Dialog
        if (showHelpDialog) {
            Dialog(onDismissRequest = { showHelpDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Touchpad Help",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "• Slide your finger inside the Touchpad area to move the PC cursor.\n\n• Tap the Touchpad area for a single left click.\n\n• Double tap for a double click.\n\n• Tap the keyboard icon ⌨ in the header to show/hide the custom laptop keyboard.",
                            fontSize = 13.sp,
                            color = TextDark,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { showHelpDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }


        // Draw Bottom Waves
        BottomWave(
            color = PrimaryBlue,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun TouchpadActionBtn(
    text: String,
    iconStr: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(50.dp)
            .shadow(
                elevation = 6.dp, 
                shape = RoundedCornerShape(12.dp),
                ambientColor = PrimaryBlue.copy(alpha = 0.4f),
                spotColor = PrimaryBlue.copy(alpha = 0.6f)
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(PrimaryBlue.copy(alpha = 0.8f), PrimaryBlue.copy(alpha = 0.2f))
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(iconStr, fontSize = 16.sp, color = PrimaryBlue)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun TouchpadGrid(
    touchpadSensitivity: Float,
    triggerVibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    var touchPosition by remember { mutableStateOf<Offset?>(null) }
    var center by remember { mutableStateOf(Offset.Zero) }

    val targetOffset = touchPosition ?: center
    val animatedOffset by animateOffsetAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    Card(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(24.dp))
            .border(1.5.dp, Color(0xFFD6E4FF), RoundedCornerShape(24.dp))
            .onSizeChanged { size ->
                center = Offset(size.width / 2f, size.height / 2f)
            }
            .pointerInput(touchpadSensitivity) {
                awaitPointerEventScope {
                    var lastTapTime = 0L
                    var downTime = 0L
                    var startPosition = Offset.Zero
                    var maxPointerCount = 0
                    var hasMovedPastSlop = false
                    val touchSlop = viewConfiguration.touchSlop
                    
                    var accumulatedScrollY = 0f

                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes
                        val pressedCount = changes.count { it.pressed }
                        
                        // Update touchPosition dynamically for visual feedback
                        val activePointer = changes.firstOrNull { it.pressed }
                        if (activePointer != null) {
                            touchPosition = activePointer.position
                        } else {
                            touchPosition = null
                        }

                        if (changes.any { !it.previousPressed && it.pressed }) {
                            if (pressedCount == 1) {
                                downTime = System.currentTimeMillis()
                                startPosition = changes.first { it.pressed }.position
                                maxPointerCount = 1
                                hasMovedPastSlop = false
                            } else if (pressedCount == 2) {
                                maxPointerCount = 2
                                accumulatedScrollY = 0f
                            }
                        }

                        if (pressedCount == 1 && maxPointerCount == 1) {
                            val pointer = changes.first { it.pressed }
                            if (pointer.previousPressed) {
                                val currentPos = pointer.position
                                val distance = (currentPos - startPosition).getDistance()
                                
                                if (distance > touchSlop) {
                                    hasMovedPastSlop = true
                                }

                                if (hasMovedPastSlop) {
                                    val delta = currentPos - pointer.previousPosition
                                    val dx = delta.x * touchpadSensitivity
                                    val dy = delta.y * touchpadSensitivity

                                    if (dx != 0f || dy != 0f) {
                                        NetworkClient.moveMouse(dx, dy)
                                    }
                                    pointer.consume()
                                }
                            }
                        } else if (pressedCount == 2 && maxPointerCount == 2) {
                            val activePointers = changes.filter { it.pressed }
                            if (activePointers.size == 2) {
                                val p1 = activePointers[0]
                                val p2 = activePointers[1]
                                if (p1.previousPressed && p2.previousPressed) {
                                    val prevCenterY = (p1.previousPosition.y + p2.previousPosition.y) / 2f
                                    val currCenterY = (p1.position.y + p2.position.y) / 2f
                                    val deltaY = currCenterY - prevCenterY

                                    accumulatedScrollY += deltaY
                                    val scrollStep = 25f
                                    if (accumulatedScrollY >= scrollStep) {
                                        NetworkClient.scrollMouse("down")
                                        accumulatedScrollY = 0f
                                    } else if (accumulatedScrollY <= -scrollStep) {
                                        NetworkClient.scrollMouse("up")
                                        accumulatedScrollY = 0f
                                    }
                                    p1.consume()
                                    p2.consume()
                                }
                            }
                        }

                        if (changes.all { !it.pressed && it.previousPressed }) {
                            val duration = System.currentTimeMillis() - downTime
                            if (duration < 250 && !hasMovedPastSlop) {
                                if (maxPointerCount == 1) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapTime < 300) {
                                        triggerVibration()
                                        NetworkClient.clickMouse("double")
                                        lastTapTime = 0L
                                    } else {
                                        triggerVibration()
                                        NetworkClient.clickMouse("left")
                                        lastTapTime = now
                                    }
                                } else if (maxPointerCount == 2) {
                                    triggerVibration()
                                    NetworkClient.clickMouse("right")
                                }
                            }
                        }
                    }
                }
            },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dotRadius = 2f
                val spacing = 36f
                val dotColor = Color(0xFFD1E2FF)

                var x = spacing
                while (x < size.width) {
                    var y = spacing
                    while (y < size.height) {
                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                        y += spacing
                    }
                    x += spacing
                }

                val activeX = animatedOffset.x
                val activeY = animatedOffset.y
                
                drawCircle(
                    color = Color(0x333A8CFF),
                    radius = 45f,
                    center = Offset(activeX, activeY)
                )
                drawCircle(
                    color = Color(0x663A8CFF),
                    radius = 25f,
                    center = Offset(activeX, activeY)
                )
                drawCircle(
                    color = PrimaryBlue,
                    radius = 8f,
                    center = Offset(activeX, activeY)
                )
            }
        }
    }
}
