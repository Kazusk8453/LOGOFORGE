package com.example

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.BasicTextField
import com.example.model.BrainstormSuggestion
import com.example.data.PatchEntity
import com.example.ui.PatchDrawingEngine
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.PatchViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color(0xFFFEF7FF) // Lumina light theme background
                ) { innerPadding ->
                    WorkspaceScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

// Pre-packaged color palette representations matching NASA programs
data class PalettePreset(
    val name: String,
    val primary: String,
    val secondary: String,
    val accent: String,
    val bg: String,
    val text: String
)

val PRESET_PALETTES = listOf(
    PalettePreset("Apollo Retro", "#0B3D91", "#FC3D21", "#F1C40F", "#0B3D91", "#FFFFFF"),
    PalettePreset("Artemis Deep Space", "#0D1B2A", "#E63946", "#A8DADC", "#111827", "#F1FAEE"),
    PalettePreset("Voyager Golden", "#1C2541", "#E0A96D", "#5BC0BE", "#0B132B", "#FFFFFF"),
    PalettePreset("Soviet Cosmic", "#9B2226", "#E9D8A6", "#EE9B00", "#001219", "#FFFFFF"),
    PalettePreset("Neon Nebula", "#4D194D", "#00F5D4", "#7B2CBF", "#10002B", "#FFFFFF"),
    PalettePreset("Mars Colony", "#3E1F1F", "#E07A5F", "#F4F1DE", "#1F1111", "#F4F1DE")
)

val PRESET_FONTS = listOf("Orbitron", "Russo One", "Space Mono", "Voyager Classical", "Futurism Heavy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    modifier: Modifier = Modifier,
    viewModel: PatchViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Observe active states from ViewModel
    val name by viewModel.name.collectAsState()
    val motto by viewModel.motto.collectAsState()
    val primaryColor by viewModel.primaryColor.collectAsState()
    val secondaryColor by viewModel.secondaryColor.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()
    val backgroundColor by viewModel.backgroundColor.collectAsState()
    val textColor by viewModel.textColor.collectAsState()
    val fontName by viewModel.fontName.collectAsState()
    val iconType by viewModel.iconType.collectAsState()
    val iconColor by viewModel.iconColor.collectAsState()
    val iconScale by viewModel.iconScale.collectAsState()
    val iconRotation by viewModel.iconRotation.collectAsState()
    val iconXOffset by viewModel.iconXOffset.collectAsState()
    val iconYOffset by viewModel.iconYOffset.collectAsState()
    val starCount by viewModel.starCount.collectAsState()
    val starSeed by viewModel.starSeed.collectAsState()
    val orbitCount by viewModel.orbitCount.collectAsState()
    val orbitRotation by viewModel.orbitRotation.collectAsState()
    val orbitWidth by viewModel.orbitWidth.collectAsState()
    val orbitHeight by viewModel.orbitHeight.collectAsState()
    val borderStyle by viewModel.borderStyle.collectAsState()
    val gridOverlay by viewModel.gridOverlay.collectAsState()
    val embroidery by viewModel.embroidery.collectAsState()
    val customIconBitmap by viewModel.customIconBitmap.collectAsState()

    val savedPatches by viewModel.savedPatches.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val aiThemeInput by viewModel.aiThemeInput.collectAsState()
    val aiSuggestions by viewModel.aiSuggestions.collectAsState()
    val brainstorming by viewModel.brainstorming.collectAsState()

    val imagenPromptInput by viewModel.imagenPromptInput.collectAsState()
    val drawingWithAI by viewModel.drawingWithAI.collectAsState()

    // File Photo System Picker
    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.loadCustomImageFromUri(uri, context)
        }
    }

    // Standard high-res picture saving trigger
    val performExportPng = {
        try {
            // Instantiate 1500x1500px Bitmap for gorgeous digital printing resolution
            val highResBitmap = Bitmap.createBitmap(1500, 1500, Bitmap.Config.ARGB_8888)
            val rawCanvas = android.graphics.Canvas(highResBitmap)
            
            // Draw vector primitives
            PatchDrawingEngine.drawPatch(
                canvas = rawCanvas,
                size = 1500f,
                context = context,
                name = name,
                motto = motto,
                primaryColorHex = primaryColor,
                secondaryColorHex = secondaryColor,
                accentColorHex = accentColor,
                backgroundColorHex = backgroundColor,
                textColorHex = textColor,
                fontName = fontName,
                iconType = iconType,
                iconColorHex = iconColor,
                iconScale = iconScale,
                iconRotation = iconRotation,
                iconXOffset = iconXOffset,
                iconYOffset = iconYOffset,
                starCount = starCount,
                starSeed = starSeed,
                orbitCount = orbitCount,
                orbitRotation = orbitRotation,
                orbitWidth = orbitWidth,
                orbitHeight = orbitHeight,
                borderStyle = borderStyle,
                gridOverlay = gridOverlay,
                embroidery = embroidery,
                customIconBitmap = customIconBitmap
            )

            // Save directly into the Public gallery relative media store bounds (Pictures/LogoForge)
            val resolver = context.contentResolver
            val contentValues = android.content.ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "LogoForge_${name.replace(" ", "_")}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LogoForge")
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { stream ->
                    highResBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                Toast.makeText(context, "Export complete! Saved to Pictures/LogoForge/", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Error saving to MediaStore gallery.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Export failure: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Active error prompt monitor
    LaunchedEffect(errorMessage) {
        errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFEF7FF))
    ) {
        // App Custom Bar
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "App Icon",
                        tint = Color(0xFF6750A4),
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Column {
                        Text(
                            text = "LOGOFORGE",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF6750A4),
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "NASA SPACE PATCH DESIGNER",
                            fontSize = 9.sp,
                            color = Color(0xFF49454F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFFEADDFF),
                titleContentColor = Color(0xFF6750A4)
            )
        )

        // Main Adaptive screen splitter
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth > 720.dp

            if (isWideScreen) {
                // Wide Screen Display layout (Landscape side-by-side)
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Column: Live SVG/Patch rendering preview (constant locked view)
                    Box(
                        modifier = Modifier
                            .weight(4.5f)
                            .fillMaxHeight()
                            .background(Color(0xFFF3EDF7))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PreviewAndExportPanel(
                            name = name,
                            motto = motto,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor,
                            accentColor = accentColor,
                            backgroundColor = backgroundColor,
                            textColor = textColor,
                            fontName = fontName,
                            iconType = iconType,
                            iconColor = iconColor,
                            iconScale = iconScale,
                            iconRotation = iconRotation,
                            iconXOffset = iconXOffset,
                            iconYOffset = iconYOffset,
                            starCount = starCount,
                            starSeed = starSeed,
                            orbitCount = orbitCount,
                            orbitRotation = orbitRotation,
                            orbitWidth = orbitWidth,
                            orbitHeight = orbitHeight,
                            borderStyle = borderStyle,
                            gridOverlay = gridOverlay,
                            embroidery = embroidery,
                            customIconBitmap = customIconBitmap,
                            viewModel = viewModel,
                            onExportPng = performExportPng
                        )
                    }

                    // Right Column: Controls vertical scroll forms
                    Box(
                        modifier = Modifier
                            .weight(5.5f)
                            .fillMaxHeight()
                            .background(Color(0xFFFEF7FF))
                    ) {
                        ControlsVerticalScroll(
                            name = name,
                            motto = motto,
                            fontName = fontName,
                            iconType = iconType,
                            iconScale = iconScale,
                            iconRotation = iconRotation,
                            iconXOffset = iconXOffset,
                            iconYOffset = iconYOffset,
                            starCount = starCount,
                            orbitCount = orbitCount,
                            orbitRotation = orbitRotation,
                            orbitWidth = orbitWidth,
                            orbitHeight = orbitHeight,
                            borderStyle = borderStyle,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor,
                            accentColor = accentColor,
                            backgroundColor = backgroundColor,
                            textColor = textColor,
                            iconColor = iconColor,
                            aiThemeInput = aiThemeInput,
                            aiSuggestions = aiSuggestions,
                            brainstorming = brainstorming,
                            imagenPromptInput = imagenPromptInput,
                            drawingWithAI = drawingWithAI,
                            savedPatches = savedPatches,
                            photoLauncher = photoLauncher,
                            viewModel = viewModel
                        )
                    }
                }
            } else {
                // Handheld regular display layout (Standard top-to-bottom scroll)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.1f)
                            .background(Color(0xFFF3EDF7))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PreviewAndExportPanel(
                            name = name,
                            motto = motto,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor,
                            accentColor = accentColor,
                            backgroundColor = backgroundColor,
                            textColor = textColor,
                            fontName = fontName,
                            iconType = iconType,
                            iconColor = iconColor,
                            iconScale = iconScale,
                            iconRotation = iconRotation,
                            iconXOffset = iconXOffset,
                            iconYOffset = iconYOffset,
                            starCount = starCount,
                            starSeed = starSeed,
                            orbitCount = orbitCount,
                            orbitRotation = orbitRotation,
                            orbitWidth = orbitWidth,
                            orbitHeight = orbitHeight,
                            borderStyle = borderStyle,
                            gridOverlay = gridOverlay,
                            embroidery = embroidery,
                            customIconBitmap = customIconBitmap,
                            viewModel = viewModel,
                            onExportPng = performExportPng
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 2000.dp)
                            .background(Color(0xFFFEF7FF))
                    ) {
                        ControlsVerticalScroll(
                            name = name,
                            motto = motto,
                            fontName = fontName,
                            iconType = iconType,
                            iconScale = iconScale,
                            iconRotation = iconRotation,
                            iconXOffset = iconXOffset,
                            iconYOffset = iconYOffset,
                            starCount = starCount,
                            orbitCount = orbitCount,
                            orbitRotation = orbitRotation,
                            orbitWidth = orbitWidth,
                            orbitHeight = orbitHeight,
                            borderStyle = borderStyle,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor,
                            accentColor = accentColor,
                            backgroundColor = backgroundColor,
                            textColor = textColor,
                            iconColor = iconColor,
                            aiThemeInput = aiThemeInput,
                            aiSuggestions = aiSuggestions,
                            brainstorming = brainstorming,
                            imagenPromptInput = imagenPromptInput,
                            drawingWithAI = drawingWithAI,
                            savedPatches = savedPatches,
                            photoLauncher = photoLauncher,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PreviewAndExportPanel(
    name: String,
    motto: String,
    primaryColor: String,
    secondaryColor: String,
    accentColor: String,
    backgroundColor: String,
    textColor: String,
    fontName: String,
    iconType: String,
    iconColor: String,
    iconScale: Float,
    iconRotation: Float,
    iconXOffset: Float,
    iconYOffset: Float,
    starCount: Int,
    starSeed: Int,
    orbitCount: Int,
    orbitRotation: Float,
    orbitWidth: Float,
    orbitHeight: Float,
    borderStyle: String,
    gridOverlay: Boolean,
    embroidery: Boolean,
    customIconBitmap: Bitmap?,
    viewModel: PatchViewModel,
    onExportPng: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Immersive Canvas frame
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF13101C)) // Glowing space purple card for beautiful dark-canvas contrast
                .border(2.dp, Color(0xFF6750A4), RoundedCornerShape(28.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("patch_preview_canvas")
            ) {
                drawIntoCanvas { composeCanvas ->
                    PatchDrawingEngine.drawPatch(
                        canvas = composeCanvas.nativeCanvas,
                        size = size.width,
                        context = context,
                        name = name,
                        motto = motto,
                        primaryColorHex = primaryColor,
                        secondaryColorHex = secondaryColor,
                        accentColorHex = accentColor,
                        backgroundColorHex = backgroundColor,
                        textColorHex = textColor,
                        fontName = fontName,
                        iconType = iconType,
                        iconColorHex = iconColor,
                        iconScale = iconScale,
                        iconRotation = iconRotation,
                        iconXOffset = iconXOffset,
                        iconYOffset = iconYOffset,
                        starCount = starCount,
                        starSeed = starSeed,
                        orbitCount = orbitCount,
                        orbitRotation = orbitRotation,
                        orbitWidth = orbitWidth,
                        orbitHeight = orbitHeight,
                        borderStyle = borderStyle,
                        gridOverlay = gridOverlay,
                        embroidery = embroidery,
                        customIconBitmap = customIconBitmap
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Toggle helpers row
        Row(
            modifier = Modifier.fillMaxWidth(0.9f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.toggleGridOverlay() },
                modifier = Modifier.weight(1f).testTag("grid_overlay_toggle"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (gridOverlay) Color(0xFFD0BCFF) else Color(0xFFECE6F0),
                    contentColor = if (gridOverlay) Color(0xFF21005D) else Color(0xFF49454F)
                ),
                shape = RoundedCornerShape(24.dp),
                border = if (gridOverlay) BorderStroke(1.5.dp, Color(0xFF6750A4)) else BorderStroke(1.dp, Color(0xFF79747E))
            ) {
                Icon(Icons.Default.Done, contentDescription = "Grid", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Align Grid", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { viewModel.toggleEmbroidery() },
                modifier = Modifier.weight(1f).testTag("embroidery_toggle"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (embroidery) Color(0xFFD0BCFF) else Color(0xFFECE6F0),
                    contentColor = if (embroidery) Color(0xFF21005D) else Color(0xFF49454F)
                ),
                shape = RoundedCornerShape(24.dp),
                border = if (embroidery) BorderStroke(1.5.dp, Color(0xFF6750A4)) else BorderStroke(1.dp, Color(0xFF79747E))
            ) {
                Icon(Icons.Default.Check, contentDescription = "Stitch", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Stitched FX", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Major output launcher
        Button(
            onClick = onExportPng,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(54.dp)
                .testTag("export_png_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF6750A4),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(27.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = "Download")
            Spacer(modifier = Modifier.width(8.dp))
            Text("EXPORT HIGH-RES PNG (1.5K)", fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}

@Composable
fun ControlsVerticalScroll(
    name: String,
    motto: String,
    fontName: String,
    iconType: String,
    iconScale: Float,
    iconRotation: Float,
    iconXOffset: Float,
    iconYOffset: Float,
    starCount: Int,
    orbitCount: Int,
    orbitRotation: Float,
    orbitWidth: Float,
    orbitHeight: Float,
    borderStyle: String,
    primaryColor: String,
    secondaryColor: String,
    accentColor: String,
    backgroundColor: String,
    textColor: String,
    iconColor: String,
    aiThemeInput: String,
    aiSuggestions: List<BrainstormSuggestion>,
    brainstorming: Boolean,
    imagenPromptInput: String,
    drawingWithAI: Boolean,
    savedPatches: List<PatchEntity>,
    photoLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    viewModel: PatchViewModel
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // --- 1. CORE THEMES PRESETS ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Create, contentDescription = "Themes", tint = Color(0xFF6750A4), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("1. CHOOSE PROGRAM PATTERN", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PRESET_PALETTES) { preset ->
                        Box(
                            modifier = Modifier
                                .width(115.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEADDFF))
                                .border(
                                    2.dp,
                                    if (primaryColor == preset.primary) Color(0xFF6750A4) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    viewModel.applyPalette(
                                        preset.primary,
                                        preset.secondary,
                                        preset.accent,
                                        preset.bg,
                                        preset.text
                                    )
                                }
                                .padding(8.dp)
                        ) {
                            Column {
                                Text(preset.name, color = Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(preset.primary))))
                                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(preset.secondary))))
                                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(preset.accent))))
                                }
                            }
                        }
                    }
                }

                // Custom Color Hex Overrides Inputs
                Spacer(modifier = Modifier.height(10.dp))
                Text("CUSTOM COLOR OVERRIDES", color = Color(0xFF49454F), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorOverrideField("Primary", primaryColor, modifier = Modifier.weight(1f)) { viewModel.setPrimaryColor(it) }
                    ColorOverrideField("Secondary", secondaryColor, modifier = Modifier.weight(1f)) { viewModel.setSecondaryColor(it) }
                    ColorOverrideField("Accent", accentColor, modifier = Modifier.weight(1f)) { viewModel.setAccentColor(it) }
                }
            }
        }

        // --- 2. TYPOGRAPHY TEXT CONTROLS ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = "Texts", tint = Color(0xFF6750A4), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("2. EMBROIDERED TEXT WORDS", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { viewModel.setName(it) },
                    label = { Text("Top Mission Name") },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("name_text_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFF79747E),
                        focusedBorderColor = Color(0xFF6750A4),
                        unfocusedLabelColor = Color(0xFF49454F),
                        focusedLabelColor = Color(0xFF6750A4)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = motto,
                    onValueChange = { viewModel.setMotto(it) },
                    label = { Text("Bottom Mission Motto") },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("motto_text_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFF79747E),
                        focusedBorderColor = Color(0xFF6750A4),
                        unfocusedLabelColor = Color(0xFF49454F),
                        focusedLabelColor = Color(0xFF6750A4)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("CHOOSE TYPEFACE", color = Color(0xFF49454F), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PRESET_FONTS) { font ->
                        val isSelected = fontName == font
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFF6750A4) else Color(0xFFECE6F0))
                                .clickable { viewModel.setFontName(font) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(font, color = if (isSelected) Color.White else Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- 3. GEOMETRIC ORBITS & BACKGROUND STARS ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Refresh, contentDescription = "Orbits", tint = Color(0xFF6750A4), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("3. ORBIT FIELDS & STARS", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Stars density
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Star Density: $starCount", color = Color(0xFF1D1B20), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = { viewModel.randomizeStarSeed() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF6750A4))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "reseed", modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Reseed positions", fontSize = 10.sp)
                    }
                }
                Slider(
                    value = starCount.toFloat(),
                    onValueChange = { viewModel.setStarCount(it.toInt()) },
                    valueRange = 0f..60f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF6750A4),
                        activeTrackColor = Color(0xFFD0BCFF)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))
                // Orbit Count selector
                Text("Orbit Paths: $orbitCount", color = Color(0xFF1D1B20), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 2).forEach { count ->
                        val isSelected = orbitCount == count
                        Button(
                            onClick = { viewModel.setOrbitCount(count) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(0xFF6750A4) else Color(0xFFECE6F0),
                                contentColor = if (isSelected) Color.White else Color(0xFF21005D)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (count == 0) "None" else "$count Line", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (orbitCount > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Orbit Orientation Angle ($orbitRotation°)", color = Color(0xFF49454F), fontSize = 10.sp)
                    Slider(
                        value = orbitRotation,
                        onValueChange = { viewModel.setOrbitRotation(it) },
                        valueRange = 0f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF6750A4),
                            activeTrackColor = Color(0xFFD0BCFF)
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Orbit Width ($orbitWidth)", color = Color(0xFF49454F), fontSize = 10.sp)
                            Slider(
                                value = orbitWidth,
                                onValueChange = { viewModel.setOrbitWidth(it) },
                                valueRange = 80f..220f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF6750A4),
                                    activeTrackColor = Color(0xFFD0BCFF)
                                )
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Eccentricity ($orbitHeight)", color = Color(0xFF49454F), fontSize = 10.sp)
                            Slider(
                                value = orbitHeight,
                                onValueChange = { viewModel.setOrbitHeight(it) },
                                valueRange = 10f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF6750A4),
                                    activeTrackColor = Color(0xFFD0BCFF)
                                )
                            )
                        }
                    }
                }

                // Border Stitch style
                Spacer(modifier = Modifier.height(12.dp))
                Text("OUTER SEWING STITCH STYLE", color = Color(0xFF49454F), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("solid" to "Solid Thick", "dashed" to "Stitched", "gear" to "Tech Gear").forEach { (styleId, label) ->
                        val isSelected = borderStyle == styleId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFF6750A4) else Color(0xFFECE6F0))
                                .clickable { viewModel.setBorderStyle(styleId) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (isSelected) Color.White else Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- 4. CENTERPIECE EMBLEM CONFIGURATOR ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = "Emblems", tint = Color(0xFF6750A4), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("4. EMBLEM & TRANSFORMS", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Emblem Preset list
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(
                        "rocket" to "Rocket",
                        "shuttle" to "Shuttle",
                        "astronaut" to "Helmet",
                        "saturn" to "Saturn",
                        "eagle" to "Eagle",
                        "atom" to "Atom",
                        "star" to "Polaris"
                    )) { (typeId, label) ->
                        val isSelected = iconType == typeId
                        Box(
                            modifier = Modifier
                                .width(65.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFF6750A4) else Color(0xFFECE6F0))
                                .clickable { viewModel.setIconType(typeId) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (isSelected) Color.White else Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Photo upload launcher
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFECE6F0))
                        .border(1.dp, Color(0xFF79747E), RoundedCornerShape(10.dp))
                        .clickable { photoLauncher.launch("image/*") }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = "upload", tint = Color(0xFF6750A4), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (iconType == "custom") "Custom Emblem Active - Tap to replace" else "Upload Custom Graphic Silhouettes",
                            color = Color(0xFF6750A4),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                // Micro transforms
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scale (${"%.2f".format(iconScale)}x)", color = Color(0xFF49454F), fontSize = 10.sp)
                        Slider(
                            value = iconScale,
                            onValueChange = { viewModel.setIconScale(it) },
                            valueRange = 0.5f..2.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF6750A4),
                                activeTrackColor = Color(0xFFD0BCFF)
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rotation ($iconRotation°)", color = Color(0xFF49454F), fontSize = 10.sp)
                        Slider(
                            value = iconRotation,
                            onValueChange = { viewModel.setIconRotation(it) },
                            valueRange = -180f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF6750A4),
                                activeTrackColor = Color(0xFFD0BCFF)
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offset X (${iconXOffset.toInt()}px)", color = Color(0xFF49454F), fontSize = 10.sp)
                        Slider(
                            value = iconXOffset,
                            onValueChange = { viewModel.setIconXOffset(it) },
                            valueRange = -80f..80f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF6750A4),
                                activeTrackColor = Color(0xFFD0BCFF)
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offset Y (${iconYOffset.toInt()}px)", color = Color(0xFF49454F), fontSize = 10.sp)
                        Slider(
                            value = iconYOffset,
                            onValueChange = { viewModel.setIconYOffset(it) },
                            valueRange = -80f..80f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF6750A4),
                                activeTrackColor = Color(0xFFD0BCFF)
                            )
                        )
                    }
                }
            }
        }

        // --- 5. GEMINI CO-PILOT BRAINSTORMER ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, Color(0xFF6750A4).copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = "AI", tint = Color(0xFF6750A4), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("5. AI MISSION PLANNER (GEMINI)", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Insert visual thematic descriptions to brainstorm names, mottos & palettes cleanly with Gemini 3.5.",
                    color = Color(0xFF49454F),
                    fontSize = 9.sp,
                    lineHeight = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = aiThemeInput,
                        onValueChange = { viewModel.setAiThemeInput(it) },
                        placeholder = { Text("e.g. Jovian ocean mission to Europa") },
                        modifier = Modifier.weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF1D1B20), fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFF79747E),
                            focusedBorderColor = Color(0xFF6750A4)
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { 
                            viewModel.brainstormMissions() 
                            focusManager.clearFocus()
                        })
                    )

                    Button(
                        onClick = { 
                            viewModel.brainstormMissions()
                            focusManager.clearFocus()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp),
                        enabled = !brainstorming && aiThemeInput.isNotBlank()
                    ) {
                        if (brainstorming) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Brainstorm", fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // AI suggestions list mapping
                if (aiSuggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("GEMINI PROPOSALS:", color = Color(0xFF6750A4), fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(8.dp))

                    aiSuggestions.forEach { suggestion ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFEADDFF))
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(suggestion.name, color = Color(0xFF21005D), fontSize = 12.sp, fontWeight = FontWeight.Black)
                                Button(
                                    onClick = { viewModel.applySuggestion(suggestion) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Text("APPLY Setup", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("\"${suggestion.tagline}\"", color = Color(0xFF6750A4), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            suggestion.explanation?.let {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(it, color = Color(0xFF49454F), fontSize = 9.sp, lineHeight = 11.sp)
                            }

                            // Presets Preview
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(suggestion.primaryColor))))
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(suggestion.secondaryColor))))
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(suggestion.accentColor))))
                            }
                        }
                    }
                }
            }
        }

        // --- 6. GEMINI IMAGEN DRAWING PANEL ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.5.dp, Color(0xFF6750A4).copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = "Imagen", tint = Color(0xFF6750A4), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("6. DRAW CENTERPIECE WITH IMAGE AI", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Request a vintage or vector space sticker visual from Imagen to incorporate directly into the patch center.",
                    color = Color(0xFF49454F),
                    fontSize = 9.sp,
                    lineHeight = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = imagenPromptInput,
                    onValueChange = { viewModel.setImagenPromptInput(it) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF1D1B20), fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFF79747E),
                        focusedBorderColor = Color(0xFF6750A4)
                    ),
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { 
                        viewModel.generateImagenArtwork()
                        focusManager.clearFocus()
                    })
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { 
                        viewModel.generateImagenArtwork()
                        focusManager.clearFocus()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    enabled = !drawingWithAI && imagenPromptInput.isNotBlank()
                ) {
                    if (drawingWithAI) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Drafting Artifact image...", fontSize = 10.sp)
                    } else {
                        Text("Draw with Gemini Image Generator", fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // --- 7. ROOM HISTORIC DATABASE ARCHIVES ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, contentDescription = "History", tint = Color(0xFF6750A4), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SAVED MISSIONS HISTORY", color = Color(0xFF1D1B20), fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }

                    Button(
                        onClick = { viewModel.saveCurrentPatch() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Save Current", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (savedPatches.isEmpty()) {
                    Text(
                        text = "Your blueprints vault is empty. Complete a design above and hit 'Save Current' to start your mission archives list.",
                        color = Color(0xFF49454F),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(savedPatches) { patch ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEADDFF))
                                    .clickable { viewModel.loadPatch(patch) }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Custom visual swatch circular representation
                                    Canvas(modifier = Modifier.size(24.dp).clip(CircleShape)) {
                                        drawCircle(Color(android.graphics.Color.parseColor(patch.primaryColor)))
                                        drawCircle(
                                            Color(android.graphics.Color.parseColor(patch.accentColor)),
                                            radius = size.width * 0.25f
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(patch.name, color = Color(0xFF21005D), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(patch.motto, color = Color(0xFF49454F), fontSize = 9.sp, maxLines = 1)
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.loadPatch(patch) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "load", tint = Color(0xFF6750A4), modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deletePatch(patch) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFB3261E), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorOverrideField(
    label: String,
    hexValue: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    var textState by remember(hexValue) { mutableStateOf(hexValue) }
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier) {
        Text(label, color = Color(0xFF49454F), fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFECE6F0))
                .border(1.dp, Color(0xFF79747E), RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        try {
                            Color(android.graphics.Color.parseColor(hexValue))
                        } catch (e: Exception) {
                            Color.Gray
                        }
                    )
            )
            Spacer(modifier = Modifier.width(6.dp))
            BasicTextField(
                value = textState,
                onValueChange = {
                    textState = it
                    if (it.startsWith("#") && (it.length == 7 || it.length == 9)) {
                        onValueChange(it)
                    }
                },
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color(0xFF1D1B20),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
