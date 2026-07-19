package com.example.pocketmouse.consolestudio.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// ─── Key categories ───────────────────────────────────────────────────────────

private data class KeyEntry(val display: String, val code: String)

private val ROW_MODIFIERS = listOf(
    KeyEntry("CTRL", "ctrl"), KeyEntry("ALT", "alt"),
    KeyEntry("SHIFT", "shift"), KeyEntry("WIN", "win"), KeyEntry("TAB", "tab")
)
private val ROW_FUNCTION = listOf(
    KeyEntry("ESC", "esc"),
    KeyEntry("F1", "f1"), KeyEntry("F2", "f2"), KeyEntry("F3", "f3"),
    KeyEntry("F4", "f4"), KeyEntry("F5", "f5"), KeyEntry("F6", "f6"),
    KeyEntry("F7", "f7"), KeyEntry("F8", "f8"), KeyEntry("F9", "f9"),
    KeyEntry("F10", "f10"), KeyEntry("F11", "f11"), KeyEntry("F12", "f12")
)
private val ROW_NUMBERS = listOf(
    KeyEntry("1", "1"), KeyEntry("2", "2"), KeyEntry("3", "3"),
    KeyEntry("4", "4"), KeyEntry("5", "5"), KeyEntry("6", "6"),
    KeyEntry("7", "7"), KeyEntry("8", "8"), KeyEntry("9", "9"), KeyEntry("0", "0")
)
private val ROW_QWERTY = listOf(
    KeyEntry("Q", "q"), KeyEntry("W", "w"), KeyEntry("E", "e"), KeyEntry("R", "r"),
    KeyEntry("T", "t"), KeyEntry("Y", "y"), KeyEntry("U", "u"), KeyEntry("I", "i"),
    KeyEntry("O", "o"), KeyEntry("P", "p")
)
private val ROW_ASDF = listOf(
    KeyEntry("A", "a"), KeyEntry("S", "s"), KeyEntry("D", "d"), KeyEntry("F", "f"),
    KeyEntry("G", "g"), KeyEntry("H", "h"), KeyEntry("J", "j"), KeyEntry("K", "k"),
    KeyEntry("L", "l")
)
private val ROW_ZXCV = listOf(
    KeyEntry("Z", "z"), KeyEntry("X", "x"), KeyEntry("C", "c"), KeyEntry("V", "v"),
    KeyEntry("B", "b"), KeyEntry("N", "n"), KeyEntry("M", "m")
)
private val ROW_SPECIAL = listOf(
    KeyEntry("SPACE", "space"), KeyEntry("ENTER", "enter"),
    KeyEntry("BKSP", "backspace"), KeyEntry("DEL", "delete"),
    KeyEntry("INS", "insert"), KeyEntry("HOME", "home"), KeyEntry("END", "end"),
    KeyEntry("PG↑", "pageup"), KeyEntry("PG↓", "pagedown")
)
private val ROW_ARROWS = listOf(
    KeyEntry("↑", "up"), KeyEntry("↓", "down"), KeyEntry("←", "left"), KeyEntry("→", "right")
)
private val ROW_MOUSE = listOf(
    KeyEntry("L-Click", "left_click"), KeyEntry("R-Click", "right_click"),
    KeyEntry("M-Click", "middle_click"), KeyEntry("Scroll↑", "scroll_up"),
    KeyEntry("Scroll↓", "scroll_down")
)
private val ROW_MEDIA = listOf(
    KeyEntry("⏯ Play", "media_play_pause"), KeyEntry("⏭ Next", "media_next"),
    KeyEntry("⏮ Prev", "media_prev"), KeyEntry("🔇 Mute", "media_mute"),
    KeyEntry("🔊 Vol+", "media_volume_up"), KeyEntry("🔉 Vol-", "media_volume_down")
)

private val KEY_TABS = listOf("Keyboard", "Mouse", "Media")

// ─── Dialog ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyBuilderDialog(
    initialKeys: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val selectedKeys = remember {
        mutableStateListOf<String>().also { list ->
            if (initialKeys.isNotBlank()) {
                initialKeys.split(",").forEach { k -> if (k.isNotBlank()) list += k.trim() }
            }
        }
    }
    var activeTab by remember { mutableStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // ── Header ────────────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Key Builder",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close", tint = Color(0xFF94A3B8))
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Selected Keys Preview ─────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .heightIn(min = 44.dp)
                ) {
                    if (selectedKeys.isEmpty()) {
                        Text(
                            "Tap keys below to build a combination…",
                            color = Color(0xFF94A3B8), fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            selectedKeys.forEachIndexed { i, key ->
                                if (i > 0) Text("+", color = Color(0xFF94A3B8), fontSize = 12.sp)
                                KeyChip(key = key.uppercase(), onRemove = { selectedKeys.remove(key) })
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Tab Bar ───────────────────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9)),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    KEY_TABS.forEachIndexed { idx, tab ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF4F46E5) else Color.Transparent)
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Color.White else Color(0xFF64748B)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── Key Grid ──────────────────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            KeyRow(ROW_MODIFIERS, selectedKeys)
                            KeyRow(ROW_FUNCTION, selectedKeys)
                            KeyRow(ROW_NUMBERS, selectedKeys)
                            KeyRow(ROW_QWERTY, selectedKeys)
                            KeyRow(ROW_ASDF, selectedKeys)
                            KeyRow(ROW_ZXCV, selectedKeys)
                            KeyRow(ROW_SPECIAL, selectedKeys)
                            KeyRow(ROW_ARROWS, selectedKeys)
                        }
                        1 -> KeyRow(ROW_MOUSE, selectedKeys)
                        2 -> KeyRow(ROW_MEDIA, selectedKeys)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Actions ───────────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { selectedKeys.clear() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Icon(
                            Icons.Default.Backspace,
                            contentDescription = "Clear",
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", color = Color(0xFF64748B), fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onConfirm(selectedKeys.joinToString(",")) },
                        modifier = Modifier.weight(2f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Confirm",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (selectedKeys.isEmpty()) "Set Empty" else "Use ${selectedKeys.size} Key(s)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ─── Key Row ──────────────────────────────────────────────────────────────────

@Composable
private fun KeyRow(
    keys: List<KeyEntry>,
    selectedKeys: MutableList<String>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        keys.forEach { entry ->
            val isSelected = entry.code in selectedKeys
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 42.dp, minHeight = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) Color(0xFF4F46E5) else Color(0xFFF1F5F9)
                    )
                    .border(
                        width = if (isSelected) 0.dp else 1.dp,
                        color = Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable {
                        if (isSelected) selectedKeys.remove(entry.code)
                        else selectedKeys += entry.code
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    entry.display,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) Color.White else Color(0xFF1E293B),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

// ─── Key Chip ─────────────────────────────────────────────────────────────────

@Composable
private fun KeyChip(key: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF4F46E5))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.White.copy(alpha = 0.3f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Text("×", color = Color.White, fontSize = 10.sp, lineHeight = 10.sp)
        }
    }
}
