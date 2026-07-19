package com.example.pocketmouse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pocketmouse.network.NetworkClient
import com.example.pocketmouse.ui.theme.*




@Composable
fun MediaControlPanel(
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    val accentColor = theme.btnGlow
    val gradient = Brush.horizontalGradient(colors = listOf(theme.btnGlow, theme.btnGlow.copy(alpha = 0.5f)))

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // D-Pad Circle
        Box(
            modifier = Modifier
                .size(210.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = theme.btnGlow.copy(alpha = 0.5f),
                    spotColor = theme.btnGlow.copy(alpha = 0.7f)
                )
                .border(
                    width = 3.dp, 
                    brush = gradient, 
                    shape = CircleShape
                )
                .background(Color(0xEE1E293B), CircleShape)
        ) {
            // UP
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendDpad("up")
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Up",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // DOWN
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendDpad("down")
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Down",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // LEFT
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendDpad("left")
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Left",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // RIGHT
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendDpad("right")
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Right",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // OK CENTER
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(60.dp)
                    .shadow(4.dp, CircleShape)
                    .border(1.5.dp, theme.btnGlow.copy(alpha = 0.5f), CircleShape)
                    .background(Color(0xFF0F172A), CircleShape)
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendDpad("ok")
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OK",
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        // Back & Home Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ConsoleActionBtn(
                text = "BACK",
                iconStr = "←",
                theme = theme,
                modifier = Modifier.weight(1f),
                onClick = {
                    triggerVibration()
                    NetworkClient.sendKey("escape")
                }
            )
            ConsoleActionBtn(
                text = "HOME",
                iconStr = "🏠",
                theme = theme,
                modifier = Modifier.weight(1f),
                onClick = {
                    triggerVibration()
                    NetworkClient.sendKey("win")
                }
            )
        }

        // Play / Pause & Prev / Next
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = theme.btnGlow.copy(alpha = 0.4f),
                        spotColor = theme.btnGlow.copy(alpha = 0.6f)
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(theme.btnGlow.copy(alpha = 0.7f), theme.btnGlow.copy(alpha = 0.2f))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendMedia("prevtrack")
                    },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B))
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("⏮", fontSize = 18.sp, color = Color.White)
                }
            }

            Card(
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = theme.btnGlow.copy(alpha = 0.6f),
                        spotColor = theme.btnGlow.copy(alpha = 0.8f)
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.1f))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendMedia("playpause")
                    },
                shape = RoundedCornerShape(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(gradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⏸", fontSize = 22.sp, color = Color.White)
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = theme.btnGlow.copy(alpha = 0.4f),
                        spotColor = theme.btnGlow.copy(alpha = 0.6f)
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(theme.btnGlow.copy(alpha = 0.7f), theme.btnGlow.copy(alpha = 0.2f))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        triggerVibration()
                        NetworkClient.sendMedia("nexttrack")
                    },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B))
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("⏭", fontSize = 18.sp, color = Color.White)
                }
            }
        }

        // Volume Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ConsoleActionBtn(
                text = "VOL -",
                iconStr = "🔈",
                theme = theme,
                modifier = Modifier.weight(1f),
                onClick = {
                    triggerVibration()
                    NetworkClient.sendMedia("volumedown")
                }
            )
            ConsoleActionBtn(
                text = "VOL +",
                iconStr = "🔊",
                theme = theme,
                modifier = Modifier.weight(1f),
                onClick = {
                    triggerVibration()
                    NetworkClient.sendMedia("volumeup")
                }
            )
        }
    }
}

@Composable
fun LaunchPanel(
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Launch PC Apps & Websites",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
        )

        val launchItems = listOf(
            Triple("Browser", "🌐", "https://google.com"),
            Triple("YouTube", "📺", "https://youtube.com"),
            Triple("Netflix", "🎬", "https://netflix.com"),
            Triple("Spotify", "🎵", "https://spotify.com"),
            Triple("Calculator", "🧮", "calc"),
            Triple("Notepad", "📝", "notepad")
        )

        val launchColors = listOf(
            listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            listOf(Color(0xFFF87171), Color(0xFFDC2626)),
            listOf(Color(0xFFEF4444), Color(0xFF7F1D1D)),
            listOf(Color(0xFF34D399), Color(0xFF059669)),
            listOf(Color(0xFF94A3B8), Color(0xFF475569)),
            listOf(Color(0xFFFBBF24), Color(0xFFD97706))
        )

        for (i in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val leftIdx = i * 2
                val rightIdx = i * 2 + 1

                LauncherCard(
                    title = launchItems[leftIdx].first,
                    icon = launchItems[leftIdx].second,
                    command = launchItems[leftIdx].third,
                    gradient = Brush.verticalGradient(launchColors[leftIdx]),
                    modifier = Modifier.weight(1f),
                    theme = theme,
                    triggerVibration = triggerVibration
                )

                LauncherCard(
                    title = launchItems[rightIdx].first,
                    icon = launchItems[rightIdx].second,
                    command = launchItems[rightIdx].third,
                    gradient = Brush.verticalGradient(launchColors[rightIdx]),
                    modifier = Modifier.weight(1f),
                    theme = theme,
                    triggerVibration = triggerVibration
                )
            }
        }
    }
}

@Composable
fun SystemPanel(
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Control Windows System Shortcuts",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
        )

        val systemItems = listOf(
            Triple("Show Desktop", "💻", "win,d"),
            Triple("Task Manager", "⚙️", "ctrl,shift,escape"),
            Triple("Lock PC", "🔒", "win,l"),
            Triple("Close App", "❌", "alt,f4"),
            Triple("App Switcher", "🔁", "alt,tab"),
            Triple("Search PC", "🔍", "win,s")
        )

        for (i in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val leftIdx = i * 2
                val rightIdx = i * 2 + 1

                SystemShortcutCard(
                    title = systemItems[leftIdx].first,
                    icon = systemItems[leftIdx].second,
                    shortcut = systemItems[leftIdx].third,
                    modifier = Modifier.weight(1f),
                    theme = theme,
                    triggerVibration = triggerVibration
                )

                SystemShortcutCard(
                    title = systemItems[rightIdx].first,
                    icon = systemItems[rightIdx].second,
                    shortcut = systemItems[rightIdx].third,
                    modifier = Modifier.weight(1f),
                    theme = theme,
                    triggerVibration = triggerVibration
                )
            }
        }
    }
}

@Composable
fun SlidesPanel(
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Presenter Remote / Slide Control",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SlideControlCard(
                title = "Start Show",
                subtitle = "F5 Key",
                icon = "⏵",
                action = { NetworkClient.sendKey("f5") },
                color = Color(0xFF0EA5E9),
                modifier = Modifier.weight(1f),
                theme = theme,
                triggerVibration = triggerVibration
            )
            SlideControlCard(
                title = "End Show",
                subtitle = "ESC Key",
                icon = "⏹",
                action = { NetworkClient.sendKey("escape") },
                color = Color(0xFFEF4444),
                modifier = Modifier.weight(1f),
                theme = theme,
                triggerVibration = triggerVibration
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SlideControlCard(
                title = "Prev Slide",
                subtitle = "PageUp",
                icon = "◀",
                action = { NetworkClient.sendKey("pageup") },
                color = Color(0xFF8B5CF6),
                modifier = Modifier.weight(1f),
                theme = theme,
                triggerVibration = triggerVibration
            )
            SlideControlCard(
                title = "Next Slide",
                subtitle = "PageDown",
                icon = "▶",
                action = { NetworkClient.sendKey("pagedown") },
                color = Color(0xFF10B981),
                modifier = Modifier.weight(1f),
                theme = theme,
                triggerVibration = triggerVibration
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SlideControlCard(
                title = "Black Screen",
                subtitle = "Blank Toggle",
                icon = "⬛",
                action = { NetworkClient.sendKey("b") },
                color = Color(0xFF1E293B),
                modifier = Modifier.weight(1f),
                theme = theme,
                triggerVibration = triggerVibration
            )
            SlideControlCard(
                title = "Laser Pointer",
                subtitle = "Draw Ctrl+P",
                icon = "🔴",
                action = { NetworkClient.sendHotkey("ctrl,p") },
                color = Color(0xFFF43F5E),
                modifier = Modifier.weight(1f),
                theme = theme,
                triggerVibration = triggerVibration
            )
        }
    }
}

@Composable
fun ConsoleActionBtn(
    text: String,
    iconStr: String,
    modifier: Modifier = Modifier,
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(50.dp)
            .shadow(
                elevation = 6.dp, 
                shape = RoundedCornerShape(12.dp),
                ambientColor = theme.btnGlow.copy(alpha = 0.4f),
                spotColor = theme.btnGlow.copy(alpha = 0.6f)
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(theme.btnGlow.copy(alpha = 0.8f), theme.btnGlow.copy(alpha = 0.2f))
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
            Text(iconStr, fontSize = 16.sp, color = theme.btnGlow)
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
fun LauncherCard(
    title: String,
    icon: String,
    command: String,
    gradient: Brush,
    modifier: Modifier = Modifier,
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    Card(
        modifier = modifier
            .height(84.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = theme.btnGlow.copy(alpha = 0.5f),
                spotColor = theme.btnGlow.copy(alpha = 0.7f)
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.4f), Color.White.copy(alpha = 0.1f))
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable {
                triggerVibration()
                NetworkClient.send("LAUNCH:$command")
            },
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(icon, fontSize = 24.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun SystemShortcutCard(
    title: String,
    icon: String,
    shortcut: String,
    modifier: Modifier = Modifier,
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    Card(
        modifier = modifier
            .height(84.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = theme.btnGlow.copy(alpha = 0.4f),
                spotColor = theme.btnGlow.copy(alpha = 0.6f)
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(theme.btnGlow.copy(alpha = 0.7f), theme.btnGlow.copy(alpha = 0.2f))
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable {
                triggerVibration()
                NetworkClient.sendHotkey(shortcut)
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(icon, fontSize = 24.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SlideControlCard(
    title: String,
    subtitle: String,
    icon: String,
    action: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    theme: ConsoleTheme = ConsoleTheme.MIDNIGHT,
    triggerVibration: () -> Unit
) {
    Card(
        modifier = modifier
            .height(84.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = color.copy(alpha = 0.4f),
                spotColor = color.copy(alpha = 0.6f)
            )
            .border(1.5.dp, color.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable {
                triggerVibration()
                action()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 20.sp, color = color)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}
