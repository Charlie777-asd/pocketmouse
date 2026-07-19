package com.example.pocketmouse.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import com.example.pocketmouse.ui.components.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.pocketmouse.network.NetworkClient
import com.example.pocketmouse.ui.components.BottomWave
import com.example.pocketmouse.ui.theme.*
import androidx.compose.animation.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirMouseScreen(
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
    var isMovingActive by remember { mutableStateOf(true) }
    var airMouseSensitivity by remember { mutableStateOf(1.5f) }

    var isKeyboardVisible by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) }
    var isDelaying by remember { mutableStateOf(false) }
    var delayCountdown by remember { mutableStateOf(1) }
    val scope = rememberCoroutineScope()

    // Calibration biases
    var pitchBias by remember { mutableStateOf(0f) }
    var rollBias by remember { mutableStateOf(0f) }
    var yawBias by remember { mutableStateOf(0f) }
    var axBias by remember { mutableStateOf(0f) }
    var ayBias by remember { mutableStateOf(0f) }

    // Calibration tracking states
    var isCalibrating by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var calibrationSamplesCount by remember { mutableStateOf(0) }
    var pitchSum by remember { mutableStateOf(0f) }
    var rollSum by remember { mutableStateOf(0f) }
    var yawSum by remember { mutableStateOf(0f) }
    var axSum by remember { mutableStateOf(0f) }
    var aySum by remember { mutableStateOf(0f) }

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

    fun triggerVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(30)
        }
    }

    DisposableEffect(isMovingActive, isCalibrating, airMouseSensitivity) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        val sensorEventListener = object : SensorEventListener {
            // Gravity vector estimation
            var gx = 0f
            var gy = 0f
            var gz = 9.8f // Default to flat gravity pointing up in accelerometer frame
            
            // Calibration tracking variables
            var calSamplesCount = 0
            var calPitchSum = 0f
            var calRollSum = 0f
            var calYawSum = 0f
            
            var stationaryCount = 0
            
            // Smoothing filter states (low-pass filter for anti-shaking)
            var smoothDx = 0f
            var smoothDy = 0f

            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    // Smooth the gravity vector with a simple low-pass filter (EMA)
                    val alpha = 0.1f
                    gx = (1f - alpha) * gx + alpha * event.values[0]
                    gy = (1f - alpha) * gy + alpha * event.values[1]
                    gz = (1f - alpha) * gz + alpha * event.values[2]
                    
                    // Fallback accelerometer movement when gyro is not available
                    if (gyroSensor == null && isMovingActive && !isCalibrating) {
                        val axVal = event.values[0] - axBias
                        val ayVal = event.values[1] - ayBias
                        val accelSpeed = kotlin.math.sqrt(axVal * axVal + ayVal * ayVal)
                        
                        if (accelSpeed < 0.3f) {
                            stationaryCount++
                            if (stationaryCount > 15) {
                                axBias = axBias * 0.98f + event.values[0] * 0.02f
                                ayBias = ayBias * 0.98f + event.values[1] * 0.02f
                            }
                        } else {
                            stationaryCount = 0
                        }

                        val (ax, ay) = if (accelSpeed < 0.25f) {
                            Pair(0f, 0f)
                        } else {
                            Pair(axVal, ayVal)
                        }
                        
                        val dxTarget = -ax * 4f * airMouseSensitivity
                        val dyTarget = -ay * 4f * airMouseSensitivity
                        
                        smoothDx = smoothDx * 0.65f + dxTarget * 0.35f
                        smoothDy = smoothDy * 0.65f + dyTarget * 0.35f
                        
                        if (smoothDx != 0f || smoothDy != 0f) {
                            NetworkClient.moveMouse(smoothDx, smoothDy)
                        }
                    }
                }
                
                if (isCalibrating) {
                    if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
                        calPitchSum += event.values[0]
                        calRollSum += event.values[1]
                        calYawSum += event.values[2]
                        calSamplesCount++
                        
                        calibrationSamplesCount = calSamplesCount
                        if (calSamplesCount >= 100) {
                            pitchBias = calPitchSum / calSamplesCount
                            rollBias = calRollSum / calSamplesCount
                            yawBias = calYawSum / calSamplesCount
                            isCalibrating = false
                        }
                    } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER && gyroSensor == null) {
                        calPitchSum += event.values[0] // reusing variables for accelerometer fallback calibration
                        calRollSum += event.values[1]
                        calSamplesCount++
                        
                        calibrationSamplesCount = calSamplesCount
                        if (calSamplesCount >= 100) {
                            axBias = calPitchSum / calSamplesCount
                            ayBias = calRollSum / calSamplesCount
                            isCalibrating = false
                        }
                    }
                    return
                }

                if (!isMovingActive) return

                if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
                    val rawPitch = event.values[0] - pitchBias
                    val rawRoll = event.values[1] - rollBias
                    val rawYaw = event.values[2] - yawBias
                    
                    var wx = rawPitch
                    var wy = rawRoll
                    var wz = rawYaw
                    
                    // Online Auto-Zero Drift Calibration
                    val rawSpeed = kotlin.math.sqrt(wx * wx + wy * wy + wz * wz)
                    if (rawSpeed < 0.015f) {
                        stationaryCount++
                        if (stationaryCount > 25) {
                            pitchBias = pitchBias * 0.95f + (event.values[0] - pitchBias) * 0.05f
                            rollBias = rollBias * 0.95f + (event.values[1] - rollBias) * 0.05f
                            yawBias = yawBias * 0.95f + (event.values[2] - yawBias) * 0.05f
                        }
                    } else {
                        stationaryCount = 0
                    }

                    // Soft-thresholding deadzone
                    val GYRO_NOISE_FLOOR = 0.015f
                    var filteredSpeed = 0f
                    if (rawSpeed >= GYRO_NOISE_FLOOR) {
                        val scale = (rawSpeed - GYRO_NOISE_FLOOR) / rawSpeed
                        wx *= scale
                        wy *= scale
                        wz *= scale
                        filteredSpeed = rawSpeed - GYRO_NOISE_FLOOR
                    } else {
                        wx = 0f
                        wy = 0f
                        wz = 0f
                    }
                    
                    if (filteredSpeed > 0f) {
                        // Project angular velocity using gravity vector
                        val gNorm = kotlin.math.sqrt(gx * gx + gy * gy + gz * gz)
                        if (gNorm >= 0.1f) {
                            val nx = gx / gNorm
                            val ny = gy / gNorm
                            val nz = gz / gNorm
                            
                            // World vertical rotation (around the gravity vector)
                            val omegaVertical = wx * nx + wy * ny + wz * nz
                            
                            // World horizontal rotation: Y axis cross gravity
                            val hLength = kotlin.math.sqrt(nx * nx + nz * nz)
                            val omegaHorizontal = if (hLength > 0.05f) {
                                (wx * nz - wz * nx) / hLength
                            } else {
                                wx
                            }
                            
                            // Dynamic Velocity Scaling (Exponential Acceleration Curve)
                            // Multiplier = base_sensitivity * (1 + gamma * speed^k)
                            val ACCEL_COEFF = 0.12f
                            val ACCEL_EXPONENT = 1.5f
                            val MAX_ACCEL_CLAMP = 3.5f
                            
                            val powFactor = java.lang.Math.pow(filteredSpeed.toDouble(), ACCEL_EXPONENT.toDouble()).toFloat()
                            var accelMultiplier = airMouseSensitivity * (1.0f + ACCEL_COEFF * powFactor)
                            accelMultiplier = kotlin.math.min(accelMultiplier, MAX_ACCEL_CLAMP)
                            
                            val dxTarget = -omegaVertical * 110f * accelMultiplier
                            val dyTarget = -omegaHorizontal * 110f * accelMultiplier
                            
                            // Smooth output using exponential moving average (EMA)
                            val SMOOTH_FACTOR = 0.35f
                            smoothDx = smoothDx * (1f - SMOOTH_FACTOR) + dxTarget * SMOOTH_FACTOR
                            smoothDy = smoothDy * (1f - SMOOTH_FACTOR) + dyTarget * SMOOTH_FACTOR
                            
                            if (smoothDx != 0f || smoothDy != 0f) {
                                NetworkClient.moveMouse(smoothDx, smoothDy)
                            }
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        // Register both sensors to allow projection
        if (gyroSensor != null) {
            sensorManager.registerListener(sensorEventListener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
        }
        if (accelSensor != null) {
            sensorManager.registerListener(sensorEventListener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            sensorManager.unregisterListener(sensorEventListener)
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
                        text = "AIR MOUSE",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasCustomBg) Color.White else AirMouseGradientStart
                    )
                    Text(
                        text = "Move to Control",
                        fontSize = 11.sp,
                        color = if (hasCustomBg) Color.White.copy(alpha = 0.7f) else TextMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { 
                        triggerVibration()
                        isMovingActive = !isMovingActive 
                    }) {
                        Icon(
                            imageVector = if (isMovingActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isMovingActive) "Pause Pointer" else "Resume Pointer",
                            tint = if (isMovingActive) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                    }
                    IconButton(onClick = { isKeyboardVisible = !isKeyboardVisible }) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Toggle Keyboard",
                            tint = if (isKeyboardVisible) AirMouseGradientStart else if (hasCustomBg) Color.White else TextDark
                        )
                    }
                    IconButton(onClick = { startSpeechToText() }) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Type",
                            tint = if (hasCustomBg) Color.White else TextDark
                        )
                    }
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = if (hasCustomBg) Color.White else TextDark
                        )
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
                    val tabs = listOf("🚀 Air", "🚀 Launch", "🖥️ System", "📊 Slides")
                    tabs.forEachIndexed { index, tabTitle ->
                        val isSelected = index == 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) Brush.horizontalGradient(colors = listOf(AirMouseGradientStart, AirMouseGradientEnd))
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
                            text = "Sensitivity: ${"%.1f".format(airMouseSensitivity)}x",
                            fontSize = 12.sp,
                            color = if (hasCustomBg) Color.White.copy(alpha = 0.7f) else TextMuted,
                            modifier = Modifier.width(110.dp)
                        )
                        Slider(
                            value = airMouseSensitivity,
                            onValueChange = { airMouseSensitivity = it },
                            valueRange = 0.5f..3.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = AirMouseGradientStart,
                                activeTrackColor = AirMouseGradientStart,
                                inactiveTrackColor = Color(0xFFFFD1E3)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Air Mouse Controls Grid Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isKeyboardVisible) {
                            LaptopKeyboard(
                                onMicClick = { startSpeechToText() },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Large Left Click and Right Click Buttons side-by-side (premium-colored)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1.3f),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Big Left Click Button
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .shadow(8.dp, RoundedCornerShape(24.dp))
                                            .border(
                                                BorderStroke(
                                                    1.5.dp,
                                                    Brush.linearGradient(
                                                        colors = listOf(Color(0xFF60A5FA), Color(0x331D4ED8))
                                                    )
                                                ),
                                                RoundedCornerShape(24.dp)
                                            )
                                            .clickable {
                                                triggerVibration()
                                                NetworkClient.clickMouse("left")
                                            },
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6)) // Vibrant Blue-to-Violet
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("🖱️", fontSize = 36.sp, color = Color.White)
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "LEFT CLICK",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                        }
                                    }

                                    // Big Right Click Button
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .shadow(8.dp, RoundedCornerShape(24.dp))
                                            .border(
                                                BorderStroke(
                                                    1.5.dp,
                                                    Brush.linearGradient(
                                                        colors = listOf(Color(0xFFF472B6), Color(0x33BE185D))
                                                    )
                                                ),
                                                RoundedCornerShape(24.dp)
                                            )
                                            .clickable {
                                                triggerVibration()
                                                NetworkClient.clickMouse("right")
                                            },
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(Color(0xFFEC4899), Color(0xFFF43F5E)) // Vibrant Rose-to-Pink
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("🖱️", fontSize = 36.sp, color = Color.White)
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "RIGHT CLICK",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Scroll actions row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.5f),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .shadow(6.dp, RoundedCornerShape(16.dp))
                                            .border(
                                                BorderStroke(
                                                    1.5.dp,
                                                    Brush.linearGradient(
                                                        colors = listOf(Color(0xFF34D399), Color(0x33059669))
                                                    )
                                                ),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                triggerVibration()
                                                NetworkClient.scrollMouse("up")
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(Color(0xFF10B981), Color(0xFF34D399)) // Vibrant Emerald-to-Mint
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("▲", fontSize = 16.sp, color = Color.White)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("SCROLL UP", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }

                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .shadow(6.dp, RoundedCornerShape(16.dp))
                                            .border(
                                                BorderStroke(
                                                    1.5.dp,
                                                    Brush.linearGradient(
                                                        colors = listOf(Color(0xFF34D399), Color(0x33059669))
                                                    )
                                                ),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                triggerVibration()
                                                NetworkClient.scrollMouse("down")
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(Color(0xFF059669), Color(0xFF10B981)) // Vibrant Deep Mint-to-Emerald
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("▼", fontSize = 16.sp, color = Color.White)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("SCROLL DOWN", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Shortcut keys Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val shortcutKeys = listOf("COPY", "PASTE", "UNDO", "REDO")
                                    val shortcutGradients = listOf(
                                        listOf(Color(0xFF0D9488), Color(0xFF14B8A6)), // Teal
                                        listOf(Color(0xFF2563EB), Color(0xFF3B82F6)), // Blue
                                        listOf(Color(0xFFD97706), Color(0xFFF59E0B)), // Orange
                                        listOf(Color(0xFF7C3AED), Color(0xFF8B5CF6))  // Purple
                                    )
                                    shortcutKeys.forEachIndexed { idx, key ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(alpha = 0.15f))
                                                .border(
                                                    BorderStroke(
                                                        1.5.dp,
                                                        Brush.linearGradient(
                                                            colors = shortcutGradients[idx]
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
                                                color = if (hasCustomBg) Color.White else TextDark
                                            )
                                        }
                                    }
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
                    .shadow(8.dp, RoundedCornerShape(16.dp))
                    .border(
                        BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFFCA5A5), Color(0x33EF4444))
                            )
                        ),
                        RoundedCornerShape(16.dp)
                    )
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
                                colors = listOf(Color(0xFFF97316), Color(0xFFEF4444)) // Sunset Fire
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
                            text = "Air Mouse Help",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "• Toggle the 'ACTIVE' button to start remote control, then tilt or turn your phone like a TV remote to point the PC cursor.\n\n• Use the Left/Right Click buttons below to click.\n\n• Tap the keyboard icon ⌨ in the header to toggle the custom laptop keyboard.",
                            fontSize = 13.sp,
                            color = TextDark,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { showHelpDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = AirMouseGradientStart),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }

        // Interactive Calibration Progress Dialog
        if (showCalibrationDialog) {
            Dialog(onDismissRequest = { 
                if (!isCalibrating) showCalibrationDialog = false 
            }) {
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
                            text = "Sensor Calibration",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        if (isDelaying) {
                            CircularProgressIndicator(
                                color = AirMouseGradientStart,
                                trackColor = Color(0xFFFFD1E3),
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Preparing... (${delayCountdown}s)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AirMouseGradientStart
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Please place your phone on a flat surface or hold it perfectly still.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        } else if (isCalibrating) {
                            CircularProgressIndicator(
                                progress = calibrationSamplesCount / 100f,
                                color = AirMouseGradientStart,
                                trackColor = Color(0xFFFFD1E3),
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Calibrating... (${calibrationSamplesCount}%)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AirMouseGradientStart
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Please keep the phone perfectly stationary.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8F5E9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", fontSize = 36.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Calibrated Successfully!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                            
                            LaunchedEffect(Unit) {
                                kotlinx.coroutines.delay(800)
                                showCalibrationDialog = false
                            }
                        }
                    }
                }
            }
        }

        // Draw Bottom Waves
        BottomWave(
            color = AirMouseGradientStart,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun AirMouseActionBtn(
    text: String,
    iconStr: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(50.dp)
            .shadow(2.dp, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(iconStr, fontSize = 16.sp, color = AirMouseGradientStart)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }
    }
}
