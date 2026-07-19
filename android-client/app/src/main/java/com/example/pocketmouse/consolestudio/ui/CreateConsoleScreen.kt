package com.example.pocketmouse.consolestudio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pocketmouse.consolestudio.data.model.*
import com.example.pocketmouse.consolestudio.data.repository.ConsoleRepository
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreateConsoleScreen(
    onNavigateBack: () -> Unit,
    onOpenBuilder: (ConsoleConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })

    // Wizard state
    var consoleName by remember { mutableStateOf("My Console") }
    var selectedTemplate by remember { mutableStateOf(ConsoleTemplate.BLANK) }
    var selectedOrientation by remember { mutableStateOf(ConsoleOrientation.LANDSCAPE) }
    var selectedBackground by remember { mutableStateOf<ConsoleBackground>(
        ConsoleBackground.SolidColor(0xFF1E293B)
    ) }
    var galleryImagePath by remember { mutableStateOf<String?>(null) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = saveUriToStudioFile(context, uri)
            if (path != null) {
                galleryImagePath = path
                selectedBackground = ConsoleBackground.GalleryImage(path)
            } else {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF1E293B))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "New Console",
                            fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B)
                        )
                        Text(
                            "Step ${pagerState.currentPage + 1} of 3",
                            fontSize = 12.sp, color = Color(0xFF94A3B8)
                        )
                    }
                    // Step indicators
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == pagerState.currentPage) 20.dp else 8.dp, 8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (idx <= pagerState.currentPage) Color(0xFF4F46E5)
                                        else Color(0xFFE2E8F0)
                                    )
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = false
            ) { page ->
                when (page) {
                    0 -> TemplateStepPage(
                        consoleName = consoleName,
                        onNameChange = { consoleName = it },
                        selectedTemplate = selectedTemplate,
                        onTemplateSelected = { selectedTemplate = it }
                    )
                    1 -> OrientationStepPage(
                        selectedOrientation = selectedOrientation,
                        onOrientationSelected = { selectedOrientation = it }
                    )
                    2 -> BackgroundStepPage(
                        selectedBackground = selectedBackground,
                        onBackgroundSelected = { selectedBackground = it },
                        onPickGallery = { pickImageLauncher.launch("image/*") },
                        galleryImagePath = galleryImagePath
                    )
                }
            }

            // Bottom CTA
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) {
                            Text("Back", color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = {
                            if (pagerState.currentPage < 2) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            } else {
                                // Final step: create config and open builder
                                val name = consoleName.trim().ifBlank { "My Console" }
                                val baseConfig = ConsoleConfig(
                                    name = name,
                                    templateId = selectedTemplate.id,
                                    orientation = selectedOrientation,
                                    background = selectedBackground
                                )
                                val repo = ConsoleRepository(context)
                                val finalConfig = repo.createFromTemplate(
                                    template = selectedTemplate,
                                    name = name,
                                    config = baseConfig
                                )
                                onOpenBuilder(finalConfig)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                        modifier = Modifier.weight(2f).height(52.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        Text(
                            if (pagerState.currentPage < 2) "Next" else "Open Builder",
                            fontWeight = FontWeight.Bold, fontSize = 15.sp
                        )
                        if (pagerState.currentPage == 2) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.Edit, "Builder", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

// ─── Step 1: Template ─────────────────────────────────────────────────────────

@Composable
private fun TemplateStepPage(
    consoleName: String,
    onNameChange: (String) -> Unit,
    selectedTemplate: ConsoleTemplate,
    onTemplateSelected: (ConsoleTemplate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        StepHeader(
            title = "Choose Template",
            subtitle = "Start from a pre-built layout or blank canvas"
        )

        // Console Name
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Console Name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
            OutlinedTextField(
                value = consoleName,
                onValueChange = onNameChange,
                singleLine = true,
                placeholder = { Text("e.g. GTA V, Valorant, Minecraft", color = Color(0xFF94A3B8)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF4F46E5),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Templates", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))

        // Template grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ConsoleTemplate.entries.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { template ->
                        TemplateCard(
                            template = template,
                            selected = selectedTemplate == template,
                            onClick = { onTemplateSelected(template) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: ConsoleTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(if (selected) 4.dp else 1.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = if (selected) BorderStroke(2.dp, Color(0xFF4F46E5)) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) Color(0xFFEEF2FF) else Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(template.emoji, fontSize = 28.sp)
            Text(
                template.label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color(0xFF4F46E5) else Color(0xFF1E293B)
            )
            Text(
                template.description,
                fontSize = 10.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
                lineHeight = 14.sp
            )
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle, "Selected",
                    tint = Color(0xFF4F46E5), modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Step 2: Orientation ──────────────────────────────────────────────────────

@Composable
private fun OrientationStepPage(
    selectedOrientation: ConsoleOrientation,
    onOrientationSelected: (ConsoleOrientation) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        StepHeader(
            title = "Choose Orientation",
            subtitle = "This will be locked when you enter Play Mode"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ConsoleOrientation.entries.forEach { orientation ->
                val selected = selectedOrientation == orientation
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .shadow(if (selected) 4.dp else 1.dp, RoundedCornerShape(20.dp))
                        .clickable { onOrientationSelected(orientation) },
                    shape = RoundedCornerShape(20.dp),
                    border = if (selected) BorderStroke(2.dp, Color(0xFF4F46E5)) else null,
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) Color(0xFFEEF2FF) else Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Phone preview
                        Box(
                            modifier = Modifier
                                .then(
                                    if (orientation == ConsoleOrientation.LANDSCAPE)
                                        Modifier.size(80.dp, 52.dp)
                                    else
                                        Modifier.size(52.dp, 80.dp)
                                )
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF4F46E5) else Color(0xFFE2E8F0))
                                .border(
                                    2.dp,
                                    if (selected) Color(0xFF4F46E5) else Color(0xFFCBD5E1),
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Gamepad, "Device",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            orientation.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color(0xFF4F46E5) else Color(0xFF1E293B)
                        )
                        if (selected) {
                            Icon(
                                Icons.Default.CheckCircle, "Selected",
                                tint = Color(0xFF4F46E5), modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFFDE68A))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, "Info", tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                Text(
                    "Orientation is locked in Play Mode for precise control. You can always rebuild with a different orientation.",
                    fontSize = 12.sp,
                    color = Color(0xFF92400E),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// ─── Step 3: Background ───────────────────────────────────────────────────────

@Composable
private fun BackgroundStepPage(
    selectedBackground: ConsoleBackground,
    onBackgroundSelected: (ConsoleBackground) -> Unit,
    onPickGallery: () -> Unit,
    galleryImagePath: String?
) {
    val solidColors = listOf(
        0xFF0F172AL to "Dark Navy",
        0xFF1E293BL to "Slate",
        0xFF1E1B4BL to "Deep Indigo",
        0xFF134E4AL to "Dark Teal",
        0xFF1C1917L to "Dark Stone",
        0xFF0F2027L to "Midnight"
    )
    val gradients = listOf(
        (0xFF0F172AL to 0xFF4F46E5L) to "Navy → Indigo",
        (0xFF134E4AL to 0xFF065F46L) to "Teal → Emerald",
        (0xFF1E1B4BL to 0xFF7C3AEDL) to "Indigo → Violet",
        (0xFF1F2937L to 0xFF111827L) to "Graphite Dark"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        StepHeader(
            title = "Choose Background",
            subtitle = "Sets the look of your controller canvas"
        )

        // Solid Colors
        SectionLabel("Solid Colors")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            solidColors.take(3).forEach { (argb, _) ->
                ColorSwatch(
                    color = Color(argb),
                    selected = selectedBackground is ConsoleBackground.SolidColor &&
                            (selectedBackground as ConsoleBackground.SolidColor).colorArgb == argb,
                    onClick = { onBackgroundSelected(ConsoleBackground.SolidColor(argb)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            solidColors.drop(3).forEach { (argb, _) ->
                ColorSwatch(
                    color = Color(argb),
                    selected = selectedBackground is ConsoleBackground.SolidColor &&
                            (selectedBackground as ConsoleBackground.SolidColor).colorArgb == argb,
                    onClick = { onBackgroundSelected(ConsoleBackground.SolidColor(argb)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Gradients
        SectionLabel("Gradients")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gradients.forEach { (pair, name) ->
                val (start, end) = pair
                val isSelected = selectedBackground is ConsoleBackground.Gradient &&
                        (selectedBackground as ConsoleBackground.Gradient).startColorArgb == start
                GradientSwatch(
                    startColor = Color(start),
                    endColor = Color(end),
                    name = name,
                    selected = isSelected,
                    onClick = {
                        onBackgroundSelected(ConsoleBackground.Gradient(start, end))
                    }
                )
            }
        }

        // Gallery
        SectionLabel("Gallery Image")
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clickable(onClick = onPickGallery),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.5.dp,
                if (galleryImagePath != null) Color(0xFF4F46E5) else Color(0xFFE2E8F0)
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (galleryImagePath != null) Color(0xFFEEF2FF) else Color.White
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    if (galleryImagePath != null) Icons.Default.CheckCircle else Icons.Default.Image,
                    "Gallery",
                    tint = if (galleryImagePath != null) Color(0xFF4F46E5) else Color(0xFF94A3B8),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    if (galleryImagePath != null) "Image selected ✓" else "Pick from Gallery",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (galleryImagePath != null) Color(0xFF4F46E5) else Color(0xFF64748B)
                )
            }
        }
    }
}

// ─── Shared Composables ───────────────────────────────────────────────────────

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
        Text(subtitle, fontSize = 13.sp, color = Color(0xFF64748B))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF94A3B8),
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = Color.White,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                Icons.Default.Check, "Selected",
                tint = Color.White, modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun GradientSwatch(
    startColor: Color,
    endColor: Color,
    name: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(startColor, endColor)))
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                name, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                color = Color.White, modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    Icons.Default.Check, "Selected",
                    tint = Color.White, modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun saveUriToStudioFile(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "studio_backgrounds")
        dir.mkdirs()
        val file = File(dir, "bg_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        }
        if (file.exists()) file.absolutePath else null
    } catch (e: Exception) {
        null
    }
}
