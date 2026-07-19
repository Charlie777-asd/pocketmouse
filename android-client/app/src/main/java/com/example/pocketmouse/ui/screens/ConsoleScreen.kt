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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import com.example.pocketmouse.ui.components.*
import com.example.pocketmouse.ui.theme.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import java.io.File
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pocketmouse.network.NetworkClient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleScreen(
    startTab: Int = 0,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    var textInput by remember { mutableStateOf("") }

    var isKeyboardVisible by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(startTab) }

    // Load background theme from Shared Preferences
    val sharedPrefs = remember { context.getSharedPreferences("pocket_mouse_prefs", Context.MODE_PRIVATE) }
    var consoleTheme by remember {
        val savedTheme = sharedPrefs.getString("console_theme", ConsoleTheme.MIDNIGHT.name)
        mutableStateOf(ConsoleTheme.values().firstOrNull { it.name == savedTheme } ?: ConsoleTheme.MIDNIGHT)
    }
    var showThemeMenu by remember { mutableStateOf(false) }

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

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Draw console background layer
        ConsoleBackgroundLayer(consoleTheme, Modifier.fillMaxSize())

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
                        tint = Color.White
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CONSOLE",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = consoleTheme.btnGlow
                    )
                    Text(
                        text = "Media & System Control",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isKeyboardVisible = !isKeyboardVisible }) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Toggle Keyboard",
                            tint = if (isKeyboardVisible) consoleTheme.btnGlow else Color.White
                        )
                    }
                    IconButton(onClick = { startSpeechToText() }) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Type",
                            tint = Color.White
                        )
                    }
                    Box {
                        IconButton(onClick = { showThemeMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Theme",
                                tint = consoleTheme.btnGlow
                            )
                        }
                        DropdownMenu(
                            expanded = showThemeMenu,
                            onDismissRequest = { showThemeMenu = false },
                            modifier = Modifier.background(Color(0xFF1E293B))
                        ) {
                            ConsoleTheme.values().forEach { t ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            t.label,
                                            color = if (t == consoleTheme) t.btnGlow else Color.White,
                                            fontWeight = if (t == consoleTheme) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        consoleTheme = t
                                        sharedPrefs.edit().putString("console_theme", t.name).apply()
                                        showThemeMenu = false
                                        triggerVibration()
                                    }
                                )
                            }
                        }
                    }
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
                }
            }

            if (isKeyboardVisible) {
                Spacer(modifier = Modifier.height(16.dp))
                LaptopKeyboard(
                    onMicClick = { startSpeechToText() },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                // Premium Segmented Tab Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf("🎮 Media", "🚀 Launch", "🖥️ System", "📊 Slides")
                    tabs.forEachIndexed { index, tabTitle ->
                        val isSelected = activeTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) Brush.horizontalGradient(colors = listOf(consoleTheme.btnGlow, consoleTheme.btnGlow.copy(alpha = 0.6f)))
                                    else Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable {
                                    triggerVibration()
                                    activeTab = index
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tab Content Switcher with horizontal transitions
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                                    slideOutHorizontally { width -> -width } + fadeOut())
                            } else {
                                (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                                    slideOutHorizontally { width -> width } + fadeOut())
                            }.using(
                                SizeTransform(clip = false)
                            )
                        },
                        label = "ConsoleTabTransition"
                    ) { targetTab ->
                        when (targetTab) {
                            0 -> MediaControlPanel(theme = consoleTheme, triggerVibration = { triggerVibration() })
                            1 -> LaunchPanel(theme = consoleTheme, triggerVibration = { triggerVibration() })
                            2 -> SystemPanel(theme = consoleTheme, triggerVibration = { triggerVibration() })
                            3 -> SlidesPanel(theme = consoleTheme, triggerVibration = { triggerVibration() })
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Draw Bottom Waves
        BottomWave(
            color = consoleTheme.btnGlow,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun ConsoleBackgroundLayer(theme: ConsoleTheme, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sharedPrefs = remember(context) {
        context.getSharedPreferences("pocket_mouse_prefs", Context.MODE_PRIVATE)
    }
    val customBgPath = remember { sharedPrefs.getString("custom_background_path", null) }
    val imageBitmap = remember(customBgPath) {
        if (!customBgPath.isNullOrEmpty()) {
            val file = File(customBgPath)
            if (file.exists()) {
                try {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            } else {
                null
            }
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Custom Background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)) // Dim for high contrast with glow buttons
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(theme.bgStart, theme.bgEnd)
                        )
                    )
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw grid system matching theme glow
            val step = 32.dp.toPx()
            val gridColor = theme.btnGlow.copy(alpha = 0.05f)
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
            
            // Vignette radial center glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(theme.btnGlow.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width.coerceAtLeast(size.height) * 0.8f
                )
            )
        }
    }
}
