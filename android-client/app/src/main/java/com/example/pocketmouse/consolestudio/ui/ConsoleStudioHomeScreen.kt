package com.example.pocketmouse.consolestudio.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pocketmouse.consolestudio.data.model.*
import com.example.pocketmouse.consolestudio.viewmodel.ConsoleListViewModel
import com.example.pocketmouse.network.NetworkClient
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleStudioHomeScreen(
    onNavigateBack: () -> Unit,
    onCreateConsole: () -> Unit,
    onEditConsole: (String) -> Unit,
    onPlayConsole: (String) -> Unit,
    listViewModel: ConsoleListViewModel = viewModel()
) {
    val uiState by listViewModel.uiState.collectAsState()
    val isConnected by NetworkClient.isConnected.collectAsState()
    var deletingId by remember { mutableStateOf<String?>(null) }

    // Re-load when screen becomes visible
    LaunchedEffect(Unit) { listViewModel.loadConsoles() }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            Surface(
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack, "Back",
                            tint = Color(0xFF1E293B)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Console Studio",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            "Design your controller",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    // Connection indicator
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isConnected) Color(0xFFECFDF5) else Color(0xFFFFF1F2)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444)
                                    )
                            )
                            Text(
                                if (isConnected) "Online" else "Offline",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444)
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateConsole,
                containerColor = Color(0xFF4F46E5),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(Icons.Default.Add, "Create Console", modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Console", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF4F46E5)
                    )
                }
                uiState.consoles.isEmpty() -> {
                    EmptyConsoleState(
                        onCreateConsole = onCreateConsole,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp,
                            top = 16.dp, bottom = 100.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            StudioBanner(consoleCount = uiState.consoles.size)
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "MY CONSOLES",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        items(uiState.consoles, key = { it.id }) { console ->
                            ConsoleCard(
                                console = console,
                                onPlay = { onPlayConsole(console.id) },
                                onEdit = { onEditConsole(console.id) },
                                onDelete = { deletingId = console.id },
                                onDuplicate = { listViewModel.duplicateConsole(console.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (deletingId != null) {
        AlertDialog(
            onDismissRequest = { deletingId = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    "Delete Console",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
            },
            text = {
                Text(
                    "This console will be permanently deleted. This action cannot be undone.",
                    color = Color(0xFF64748B),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        listViewModel.deleteConsole(deletingId!!)
                        deletingId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { deletingId = null },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }
}

// ─── Studio Banner ────────────────────────────────────────────────────────────

@Composable
private fun StudioBanner(consoleCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))
                )
            )
            .padding(20.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    "Your Controller Studio",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "$consoleCount ${if (consoleCount == 1) "console" else "consoles"} designed",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SportsEsports, "Studio",
                    tint = Color.White, modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

// ─── Console Card ─────────────────────────────────────────────────────────────

@Composable
private fun ConsoleCard(
    console: ConsoleConfig,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Console color swatch
            Box(
                modifier = run {
                    val bg = console.background
                    val base = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                    when (bg) {
                        is ConsoleBackground.SolidColor ->
                            base.background(Color(bg.colorArgb))
                        is ConsoleBackground.Gradient ->
                            base.background(
                                Brush.linearGradient(
                                    colors = listOf(Color(bg.startColorArgb), Color(bg.endColorArgb))
                                )
                            )
                        else ->
                            base.background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))
                                )
                            )
                    }
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SportsEsports, "Console",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    console.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InfoChip(console.orientation.label)
                    InfoChip("${console.widgets.size} widgets")
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Edited ${dateFormat.format(Date(console.updatedAt))}",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            // Play button
            IconButton(
                onClick = onPlay,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4F46E5))
            ) {
                Icon(
                    Icons.Default.PlayArrow, "Play",
                    tint = Color.White, modifier = Modifier.size(22.dp)
                )
            }

            // More menu
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.MoreVert, "More",
                        tint = Color(0xFF94A3B8), modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit", fontSize = 14.sp, color = Color(0xFF1E293B)) },
                        leadingIcon = {
                            Icon(Icons.Default.Edit, "Edit", tint = Color(0xFF4F46E5), modifier = Modifier.size(18.dp))
                        },
                        onClick = { showMenu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate", fontSize = 14.sp, color = Color(0xFF1E293B)) },
                        leadingIcon = {
                            Icon(Icons.Default.ContentCopy, "Duplicate", tint = Color(0xFF64748B), modifier = Modifier.size(18.dp))
                        },
                        onClick = { showMenu = false; onDuplicate() }
                    )
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    DropdownMenuItem(
                        text = { Text("Delete", fontSize = 14.sp, color = Color(0xFFEF4444)) },
                        leadingIcon = {
                            Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                        },
                        onClick = { showMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}

// ─── Info Chip ────────────────────────────────────────────────────────────────

@Composable
private fun InfoChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFF1F5F9))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(label, fontSize = 10.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
    }
}

// ─── Empty State ─────────────────────────────────────────────────────────────

@Composable
private fun EmptyConsoleState(onCreateConsole: () -> Unit, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "empty_anim")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale_anim"
    )

    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFEEF2FF), Color(0xFFF5F3FF))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.SportsEsports, "Empty",
                tint = Color(0xFF4F46E5),
                modifier = Modifier.size(48.dp)
            )
        }
        Text(
            "No consoles yet",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E293B)
        )
        Text(
            "Design your first custom controller.\nChoose a template, add buttons, and play!",
            fontSize = 14.sp,
            color = Color(0xFF94A3B8),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 20.sp
        )
        Button(
            onClick = onCreateConsole,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Icon(Icons.Default.Add, "Create", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Build First Console", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
