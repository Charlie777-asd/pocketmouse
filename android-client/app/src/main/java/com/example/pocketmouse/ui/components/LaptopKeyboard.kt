package com.example.pocketmouse.ui.components

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pocketmouse.network.NetworkClient
import com.example.pocketmouse.ui.theme.TextDark

@Composable
fun LaptopKeyboard(
    onMicClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
    
    var isShiftActive by remember { mutableStateOf(false) }
    var isCapsActive by remember { mutableStateOf(false) }
    var isCtrlActive by remember { mutableStateOf(false) }
    var isAltActive by remember { mutableStateOf(false) }
    var isWinActive by remember { mutableStateOf(false) }

    fun triggerVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(20)
        }
    }

    fun handleKeyPress(key: String) {
        triggerVibration()
        
        when (key) {
            "Ctrl" -> {
                isCtrlActive = !isCtrlActive
                return
            }
            "Alt" -> {
                isAltActive = !isAltActive
                return
            }
            "Win" -> {
                isWinActive = !isWinActive
                return
            }
            "Shift" -> {
                isShiftActive = !isShiftActive
                return
            }
        }
        
        val isControlKey = key in listOf("Esc", "Bksp", "Tab", "Del", "Caps", "Enter", "Space", "←", "↑", "↓", "→")
        
        val command = when (key) {
            "Esc" -> "escape"
            "Bksp" -> "backspace"
            "Tab" -> "tab"
            "Del" -> "delete"
            "Caps" -> {
                isCapsActive = !isCapsActive
                return
            }
            "Enter" -> "enter"
            "Space" -> "space"
            "←" -> "left"
            "↑" -> "up"
            "↓" -> "down"
            "→" -> "right"
            else -> {
                // Alphanumeric keys
                val isUpper = isShiftActive || isCapsActive
                val charToSend = if (isUpper) {
                    when (key) {
                        "1" -> "!"
                        "2" -> "@"
                        "3" -> "#"
                        "4" -> "$"
                        "5" -> "%"
                        "6" -> "^"
                        "7" -> "&"
                        "8" -> "*"
                        "9" -> "("
                        "0" -> ")"
                        "," -> "<"
                        "." -> ">"
                        ";" -> ":"
                        else -> key.uppercase()
                    }
                } else {
                    key.lowercase()
                }
                
                charToSend
            }
        }
        
        val activeModifiers = mutableListOf<String>()
        if (isCtrlActive) activeModifiers.add("ctrl")
        if (isAltActive) activeModifiers.add("alt")
        if (isWinActive) activeModifiers.add("win")
        
        // If Shift is active, treat it as a hotkey modifier if other modifiers are active,
        // or if we are pressing a control key (e.g. Shift + Arrow).
        val shouldTreatShiftAsModifier = isShiftActive && (activeModifiers.isNotEmpty() || isControlKey)
        if (shouldTreatShiftAsModifier) {
            activeModifiers.add("shift")
        }
        
        // If Shift is treated as modifier, send the original key instead of the capitalized character
        val finalCommand = if (shouldTreatShiftAsModifier && !isControlKey) {
            key.lowercase()
        } else {
            command
        }
        
        if (activeModifiers.isNotEmpty()) {
            activeModifiers.add(finalCommand)
            NetworkClient.sendHotkey(activeModifiers.joinToString(","))
            isCtrlActive = false
            isAltActive = false
            isWinActive = false
            isShiftActive = false // Reset shift after use in hotkey
        } else {
            NetworkClient.sendKey(finalCommand)
            if (isShiftActive && !isControlKey) {
                isShiftActive = false // Reset shift after single alphanumeric key press
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Color(0xFFF1F5F9)) // Premium light gray laptop deck background
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Esc, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0, Bksp
        val row1 = listOf("Esc", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "Bksp")
        KeyboardRow(row1, isShiftActive, isCapsActive) { handleKeyPress(it) }

        // Row 2: Tab, Q, W, E, R, T, Y, U, I, O, P, Del
        val row2 = listOf("Tab", "Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "Del")
        KeyboardRow(row2, isShiftActive, isCapsActive) { handleKeyPress(it) }

        // Row 3: Caps, A, S, D, F, G, H, J, K, L, ;, Enter
        val row3 = listOf("Caps", "A", "S", "D", "F", "G", "H", "J", "K", "L", ";", "Enter")
        KeyboardRow(row3, isShiftActive, isCapsActive) { handleKeyPress(it) }

        // Row 4: Shift, Z, X, C, V, B, N, M, ,, ., Shift
        val row4 = listOf("Shift", "Z", "X", "C", "V", "B", "N", "M", ",", ".", "Shift")
        KeyboardRow(row4, isShiftActive, isCapsActive) { handleKeyPress(it) }

        // Row 5: Ctrl, Win, Alt, Space, ←, ↑, ↓, →
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyButton(
                text = "Ctrl",
                weight = 1.2f,
                isActive = isCtrlActive,
                onClick = { handleKeyPress("Ctrl") }
            )
            KeyButton(
                text = "Win",
                weight = 1.2f,
                isActive = isWinActive,
                onClick = { handleKeyPress("Win") }
            )
            KeyButton(
                text = "Alt",
                weight = 1.2f,
                isActive = isAltActive,
                onClick = { handleKeyPress("Alt") }
            )
            
            // Spacebar
            KeyButton(
                text = "Space",
                weight = 4f,
                isActive = false,
                onClick = { handleKeyPress("Space") }
            )
            
            // Alt key (removed mic option to enforce single mic icon)
            KeyButton(
                text = "Alt",
                weight = 1.2f,
                isActive = isAltActive,
                onClick = { handleKeyPress("Alt") }
            )

            // Arrow keys
            val arrows = listOf("←", "↑", "↓", "→")
            arrows.forEach { arrow ->
                KeyButton(
                    text = arrow,
                    weight = 1f,
                    isActive = false,
                    onClick = { handleKeyPress(arrow) }
                )
            }
        }
    }
}

@Composable
fun KeyboardRow(
    keys: List<String>,
    isShiftActive: Boolean,
    isCapsActive: Boolean,
    onKeyPress: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { key ->
            val displayWeight = when (key) {
                "Esc", "Bksp", "Tab", "Del", "Caps", "Enter", "Shift" -> 1.5f
                else -> 1f
            }
            
            val isModifierActive = when (key) {
                "Shift" -> isShiftActive
                "Caps" -> isCapsActive
                else -> false
            }

            val displayText = when (key) {
                "Esc", "Bksp", "Tab", "Del", "Caps", "Enter", "Shift" -> key
                else -> {
                    val isUpper = isShiftActive || isCapsActive
                    if (isUpper) {
                        when (key) {
                            "1" -> "!"
                            "2" -> "@"
                            "3" -> "#"
                            "4" -> "$"
                            "5" -> "%"
                            "6" -> "^"
                            "7" -> "&"
                            "8" -> "*"
                            "9" -> "("
                            "0" -> ")"
                            "," -> "<"
                            "." -> ">"
                            else -> key.uppercase()
                        }
                    } else {
                        key.lowercase()
                    }
                }
            }

            KeyButton(
                text = displayText,
                weight = displayWeight,
                isActive = isModifierActive,
                onClick = { onKeyPress(key) }
            )
        }
    }
}

@Composable
fun RowScope.KeyButton(
    text: String,
    weight: Float,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    
    Box(
        modifier = Modifier
            .weight(weight)
            .height(40.dp)
            .shadow(2.dp, RoundedCornerShape(6.dp))
            .background(
                color = if (isActive) Color(0xFFCBD5E1) else Color.White,
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                1.dp,
                if (isActive) Color(0xFF94A3B8) else Color(0xFFE2E8F0),
                RoundedCornerShape(6.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = if (text.length > 2) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            maxLines = 1
        )
    }
}
