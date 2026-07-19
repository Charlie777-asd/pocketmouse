package com.example.pocketmouse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.pocketmouse.network.NetworkClient
import com.example.pocketmouse.ui.components.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import com.example.pocketmouse.ui.theme.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.widget.Toast
import android.content.Context
import androidx.compose.material.icons.filled.Palette
import java.io.File

@Composable
fun HomeScreen(
    onNavigateToTouchpad: () -> Unit,
    onNavigateToAirMouse: () -> Unit,
    onNavigateToConsole: () -> Unit,
    onNavigateToVirtualConsole: () -> Unit = {}
) {
    val ipAddress by NetworkClient.ipAddress.collectAsState()
    val isConnected by NetworkClient.isConnected.collectAsState()
    val connectionFailed by NetworkClient.connectionFailed.collectAsState()
    
    var showIpDialog by remember { mutableStateOf(false) }
    var showInstructionsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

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

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = saveUriToFile(context, uri)
            if (path != null) {
                sharedPrefs.edit().putString("custom_background_path", path).apply()
                Toast.makeText(context, "Background updated successfully!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to copy image", Toast.LENGTH_SHORT).show()
            }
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
                .padding(bottom = 80.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Section (Clean and minimalist layout)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Title and Subtitle Left-aligned
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pocket Mouse",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasCustomBg) Color.White else Color(0xFF0F172A),
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your Mobile Computer Console",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (hasCustomBg) Color.White.copy(alpha = 0.7f) else TextMuted
                    )
                }

                // Palette/Wallpaper Customization Button
                var showBgMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { showBgMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Customize Background",
                            tint = if (hasCustomBg) Color.White else PrimaryBlue
                        )
                    }
                    DropdownMenu(
                        expanded = showBgMenu,
                        onDismissRequest = { showBgMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("🎨 Choose Background Image") },
                            onClick = {
                                showBgMenu = false
                                pickImageLauncher.launch("image/*")
                            }
                        )
                        if (hasCustomBg) {
                            DropdownMenuItem(
                                text = { Text("❌ Remove Background Image") },
                                onClick = {
                                    showBgMenu = false
                                    sharedPrefs.edit().remove("custom_background_path").apply()
                                    try {
                                        val file = File(context.filesDir, "custom_background.jpg")
                                        if (file.exists()) file.delete()
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                    Toast.makeText(context, "Background restored to default", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }

            // Sleek Premium Cover Banner (Minimalist)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(horizontal = 24.dp)
                    .shadow(4.dp, RoundedCornerShape(24.dp))
                    .border(BorderStroke(1.dp, Color(0xFFF1F5F9)), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = if (hasCustomBg) Color.White.copy(alpha = 0.85f) else Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Top row badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFEFF6FF))
                                .border(0.5.dp, Color(0xFFBFDBFE), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "AIR CONTROL v2.0",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2563EB),
                                letterSpacing = 0.5.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Pocket Mouse",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A),
                            letterSpacing = 0.2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Next-Generation Air Mouse Controller",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF64748B)
                        )
                    }

                    // Mouse illustration on the right
                    Box(
                        modifier = Modifier
                            .weight(1.0f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.example.pocketmouse.R.drawable.mouse_cover),
                            contentDescription = "Pocket Mouse",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 4.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Connection Section (Mockup white connection card)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .shadow(2.dp, RoundedCornerShape(24.dp))
                    .border(BorderStroke(1.dp, Color(0xFFF1F5F9)), RoundedCornerShape(24.dp))
                    .clickable { showIpDialog = true },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = if (hasCustomBg) Color.White.copy(alpha = 0.85f) else Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Wi-Fi Icon Circle (gradient/blue)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = "WiFi",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) ConnectedGreen else DisconnectedRed)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isConnected) "CONNECTED" else "DISCONNECTED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isConnected) ConnectedGreen else DisconnectedRed,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ipAddress,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Wi-Fi Network",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }

                    // Circle Arrow Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF8FAFC)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = "Edit IP",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Choose Mode Section Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vertical blue indicator bar
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PrimaryBlue)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Choose Mode",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasCustomBg) Color.White else TextDark
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Modes Section — 2×2 Grid for a cleaner, lighter feel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Touchpad + Air Mouse
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeButton(
                        title = "Touchpad",
                        subtitle = "Cursor & gestures",
                        icon = Icons.Default.TouchApp,
                        iconColor = PrimaryBlue,
                        iconBgColor = Color(0xFFEFF6FF),
                        onClick = onNavigateToTouchpad,
                        modifier = Modifier.weight(1f)
                    )
                    ModeButton(
                        title = "Air Mouse",
                        subtitle = "Motion control",
                        icon = Icons.Default.Navigation,
                        iconColor = Color(0xFFF43F5E),
                        iconBgColor = Color(0xFFFFF1F2),
                        onClick = onNavigateToAirMouse,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Row 2: Console + Virtual Console
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeButton(
                        title = "Console",
                        subtitle = "Media & system",
                        icon = Icons.Default.Tv,
                        iconColor = Color(0xFF10B981),
                        iconBgColor = Color(0xFFECFDF5),
                        onClick = onNavigateToConsole,
                        modifier = Modifier.weight(1f)
                    )
                    ModeButton(
                        title = "Console Studio",
                        subtitle = "Design your controller",
                        icon = Icons.Default.Gamepad,
                        iconColor = Color(0xFF4F46E5),
                        iconBgColor = Color(0xFFEEF2FF),
                        onClick = onNavigateToVirtualConsole,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))


        }



        // Redesigned Bottom Navigation Bar (Home, Instructions, Help)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .align(Alignment.BottomCenter)
                .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = Icons.Default.Home,
                    label = "Home",
                    selected = true,
                    onClick = {}
                )
                BottomNavItem(
                    icon = Icons.Default.Menu,
                    label = "Instructions",
                    selected = false,
                    onClick = { showInstructionsDialog = true }
                )
                BottomNavItem(
                    icon = Icons.Default.Person,
                    label = "Help",
                    selected = false,
                    onClick = { showHelpDialog = true }
                )
            }
        }
    }

    // IP Configuration Dialog
    if (showIpDialog) {
        var ipInput by remember { mutableStateOf(ipAddress) }
        Dialog(onDismissRequest = { showIpDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Server Configuration",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = { ipInput = it },
                        label = { Text("Server IP Address") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = BorderLight
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            NetworkClient.setIpAddress(ipInput)
                            showIpDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Connect", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                showIpDialog = false
                                startQrCodeScanner(context)
                            },
                            border = BorderStroke(1.dp, PrimaryBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).height(44.dp)
                        ) {
                            Text("📸 Scan QR Code", fontSize = 13.sp, color = PrimaryBlue, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showIpDialog = false },
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDark),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Cancel", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    // Connection Error Dialog (Checkouts & Reconnect)
    if (connectionFailed) {
        Dialog(onDismissRequest = { NetworkClient.clearConnectionFailure() }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFF1F2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⚠️", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Connection Failed",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE11D48)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Unable to connect to the PC server at ${ipAddress}.",
                        fontSize = 12.sp,
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Please check the following:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val checkouts = listOf(
                        "1. Is the PC server running? (Check tray/taskbar)",
                        "2. Are both devices on the exact same Wi-Fi?",
                        "3. Does the IP address match the one on the PC server?",
                        "4. Is Windows Firewall blocking the server?"
                    )
                    checkouts.forEach { item ->
                        Text(
                            text = item,
                            fontSize = 11.sp,
                            color = TextMuted,
                            modifier = Modifier.align(Alignment.Start).padding(vertical = 2.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                NetworkClient.connect()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("🔄 Reconnect", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    NetworkClient.clearConnectionFailure()
                                    showIpDialog = true
                                },
                                border = BorderStroke(1.dp, PrimaryBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("✏️ Edit IP Address", fontSize = 13.sp, color = PrimaryBlue, maxLines = 1)
                            }
                            
                            OutlinedButton(
                                onClick = {
                                    NetworkClient.clearConnectionFailure()
                                    startQrCodeScanner(context)
                                },
                                border = BorderStroke(1.dp, PrimaryBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("📸 Scan QR Code", fontSize = 13.sp, color = PrimaryBlue, maxLines = 1)
                            }
                        }
                        
                        TextButton(
                            onClick = { NetworkClient.clearConnectionFailure() },
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("Close", color = TextMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    // Instructions Dialog
    if (showInstructionsDialog) {
        Dialog(onDismissRequest = { showInstructionsDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEEF2FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📖", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Instructions to Handle",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val steps = listOf(
                        Triple("1. Start Server", "Run the 'Pocket-Mouse-Server' shortcut on your Windows PC. A command console and QR window will open.", "💻"),
                        Triple("2. Connect", "Ensure your phone and PC are on the same Wi-Fi. Enter the PC's IP address or scan the QR code to connect.", "🔗"),
                        Triple("3. Select Mode", "Choose from Touchpad, Air Mouse, or Console controllers to start remote control.", "🕹️"),
                        Triple("4. Touchpad", "Slide your finger to move the PC cursor. Tap for Left Click, double-tap for Double Click, and two-finger drag to scroll.", "🖱️"),
                        Triple("5. Air Mouse", "Calibrate first, then hold your phone and move it in the air to direct the cursor. Tap the big buttons to click.", "🚀"),
                        Triple("6. Console Tabs", "Switch between Media (D-Pad), Launch (PC apps), System (shortcuts), and Slides (presentations) on any page.", "🎮")
                    )
                    
                    steps.forEach { step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF1F5F9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(step.third, fontSize = 18.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = step.first,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = step.second,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showInstructionsDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("Got It", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Help Dialog
    if (showHelpDialog) {
        Dialog(onDismissRequest = { showHelpDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFECFDF5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("❓", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Help & Troubleshooting",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Trouble connecting to the server? Try these checkouts to confirm and reconnect.",
                        fontSize = 12.sp,
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val checkouts = listOf(
                        "1. PC Server Running: Ensure the server terminal or tray icon is active.",
                        "2. Same Local Network: Verify Wi-Fi is active and on the same subnet.",
                        "3. Firewall: Verify ports 5000 (UDP) and 8080 (TCP) are open in your firewall.",
                        "4. Re-Scan: Scan the server QR code again to force a refresh."
                    )
                    checkouts.forEach { item ->
                        Text(
                            text = item,
                            fontSize = 11.sp,
                            color = TextMuted,
                            modifier = Modifier.align(Alignment.Start).padding(vertical = 3.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showHelpDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ModeButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    iconBgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(92.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = iconColor.copy(alpha = 0.4f),
                spotColor = iconColor.copy(alpha = 0.6f)
            )
            .border(
                BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(
                        colors = listOf(iconColor.copy(alpha = 0.8f), iconColor.copy(alpha = 0.1f))
                    )
                ),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            // Text
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModeButtonWide(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    iconBgColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = iconColor.copy(alpha = 0.4f),
                spotColor = iconColor.copy(alpha = 0.6f)
            )
            .border(
                BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(
                        colors = listOf(iconColor.copy(alpha = 0.8f), iconColor.copy(alpha = 0.1f))
                    )
                ),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.3.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Open",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) PrimaryBlue else TextMuted,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (selected) PrimaryBlue else TextMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

fun startQrCodeScanner(context: android.content.Context) {
    val scanner = com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(context)
    scanner.startScan()
        .addOnSuccessListener { barcode ->
            val rawValue = barcode.rawValue
            if (rawValue != null) {
                val cleanValue = rawValue.trim()
                var ip = ""
                
                if (cleanValue.startsWith("pocketmouse://")) {
                    val hostPort = cleanValue.replace("pocketmouse://", "")
                    val parts = hostPort.split(":")
                    if (parts.isNotEmpty()) {
                        ip = parts[0]
                    }
                } else if (cleanValue.matches(Regex("""^(?:[0-9]{1,3}\.){3}[0-9]{1,3}(?::[0-9]+)?$"""))) {
                    // Raw IP Address with optional port
                    ip = cleanValue.split(":")[0]
                } else if (cleanValue.startsWith("http://") || cleanValue.startsWith("https://")) {
                    // Extract IP from URL if scanned
                    val host = cleanValue.substringAfter("://").substringBefore("/")
                    ip = host.split(":")[0]
                }
                
                if (ip.isNotEmpty() && ip.matches(Regex("""^(?:[0-9]{1,3}\.){3}[0-9]{1,3}$"""))) {
                    com.example.pocketmouse.network.NetworkClient.setIpAddress(ip)
                    android.widget.Toast.makeText(context, "Connected to: $ip", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Unsupported format: $cleanValue", android.widget.Toast.LENGTH_SHORT).show()
                }
            } else {
                android.widget.Toast.makeText(context, "Scanned QR code is empty", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        .addOnFailureListener { e ->
            android.widget.Toast.makeText(context, "Scanning failed: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
}

private fun saveUriToFile(context: Context, uri: Uri): String? {
    return try {
        val file = File(context.filesDir, "custom_background.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}


