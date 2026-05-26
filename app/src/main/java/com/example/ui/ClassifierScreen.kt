package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.api.GeminiClassificationResult
import com.example.data.AnimalScan
import com.example.viewmodel.AnimalClassifierViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Custom Sleek Interface color tokens based on Material 3 guidelines
val SleekBackground = Color(0xFFFBF8FD) // Clean, light background with soft lilac undertones
val SleekCardBg = Color(0xFFF3EDF7) // Soft purple-grey card background
val SleekTextDark = Color(0xFF1D1B20) // Deep near-black typography
val SleekTextMuted = Color(0xFF49454F) // Muted slate gray description text
val SleekPrimaryPurple = Color(0xFF6750A4) // Main violet key color
val SleekAccentLavender = Color(0xFFD0BCFF) // Highlight soft lavender
val SleekAccentDarkPurple = Color(0xFF381E72) // Lowlight plum accent tone
val SleekActiveHighlight = Color(0xFFEADDFF) // M3 violet active highlights
val SleekBorderOutline = Color(0xFFCAC4D0) // Delicate light gray boundaries
val SleekScannerLine = Color(0xFFA08BC7) // Light-purple scanning beam
val SleekScaffoldBorder = Color(0xFFF3EDF7) // Thick viewfinder frame color #F3EDF7

val HighContrastOrange = Color(0xFFD84315) // Eye-safe warm orange alert
val ConservationRed = Color(0xFFC62828) // High visibility red indicator
val SoftGrayText = Color(0xFF5A5864) // Medium gray label/body text
val GlassBg = Color(0xFFFFFFFF) // High polished light card background
val BorderOutline = Color(0xFFE7E0EC) // Seamless card borders


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassifierScreen(
    viewModel: AnimalClassifierViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val history by viewModel.historyState.collectAsState()
    val selectedImageUri by viewModel.selectedImageUri.collectAsState()
    val localImagePath by viewModel.localImagePath.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scanResult by viewModel.scanResult.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Setup photo capture camera temporary URI builder
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.selectUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && tempCameraUri != null) {
            viewModel.selectUri(tempCameraUri)
        }
    }

    fun triggerCameraCapture() {
        try {
            val cacheDir = context.cacheDir
            val tempFile = File.createTempFile("animal_capture_", ".jpg", cacheDir)
            val uri = FileProvider.getUriForFile(
                context,
                "com.aistudio.animalclassifier.zqympl.fileprovider",
                tempFile
            )
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Dynamic scanning sweep line animation percentage
    val infiniteTransition = rememberInfiniteTransition(label = "Laser")
    val scanLineYPercent by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LaserLineY"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SleekBackground),
        contentPadding = PaddingValues(bottom = 56.dp)
    ) {
        // 1. BRAND HEADER & STATUS
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isScanning) SleekPrimaryPurple else SleekAccentLavender)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "FAUNA TRACKER AI",
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Black,
                                color = SleekPrimaryPurple
                            )
                        )
                    }
                    Text(
                        text = "Animal Species Classifier",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = SleekTextDark
                        )
                    )
                }

                // Stats bubble
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(SleekCardBg)
                        .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "History Log",
                            tint = SleekPrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${history.size} Scanned",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = SleekTextDark
                            )
                        )
                    }
                }
            }
        }

        // 2. MAIN VIEWFINDER (Active Scanner Lens)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val hasPhoto = localImagePath != null

                // Viewfinder Container Card as specified in Sleek Design specifications
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)), // Always dark camera screen interior
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 6.dp,
                            color = SleekScaffoldBorder,
                            shape = RoundedCornerShape(32.dp)
                        )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (hasPhoto) {
                            // Selected or historic Image
                            AsyncImage(
                                model = localImagePath,
                                contentDescription = "Specimen Subject",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("specimen_viewfinder"),
                                contentScale = ContentScale.Crop
                              )

                            // Glass Darken Gradient Vignette overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0x99000000)
                                            )
                                        )
                                    )
                            )
                        } else {
                            // Viewfinder Empty Reticle Screen
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Scanner Eye",
                                    tint = SleekAccentLavender,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .padding(bottom = 12.dp)
                                )
                                Text(
                                    text = "Ready to Classify",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Place a clear wild animal subject inside the lens or import a digital capture from your photo archives to decode taxonomic identities.",
                                    textAlign = TextAlign.Center,
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        // Retro Sci-Fi Hologram Viewfinder Corners (White / Soft Lavender)
                        ScannerCorners()

                        // Laser Sweep Line Animation Overlay (if currently scanning via Gemini REST API)
                        if (isScanning) {
                            LaserScanSweep(lineYPercent = scanLineYPercent)
                        }
                    }
                }
            }
        }

        // 3. INPUT SELECTION BAR (Float glass controls)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Camera Selector button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SleekCardBg)
                        .border(1.dp, BorderOutline, RoundedCornerShape(24.dp))
                        .clickable { triggerCameraCapture() }
                        .padding(vertical = 14.dp)
                        .testTag("camera_selector_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Take Photo",
                            tint = SleekPrimaryPurple
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Camera",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekTextDark
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Gallery Selector button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SleekCardBg)
                        .border(1.dp, BorderOutline, RoundedCornerShape(24.dp))
                        .clickable { galleryLauncher.launch("image/*") }
                        .padding(vertical = 14.dp)
                        .testTag("gallery_selector_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Select from Gallery",
                            tint = SleekPrimaryPurple
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gallery",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekTextDark
                        )
                    }
                }
            }
        }

        // 4. BIG ACTION TRIGGER BUTTON & PROMPTS
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (localImagePath != null && !isScanning) {
                    Button(
                        onClick = { viewModel.runClassification() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (scanResult != null) SleekCardBg else SleekPrimaryPurple,
                            contentColor = if (scanResult != null) SleekPrimaryPurple else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .border(
                                1.dp,
                                if (scanResult != null) SleekPrimaryPurple else Color.Transparent,
                                RoundedCornerShape(28.dp)
                            )
                            .testTag("classify_species_action_button"),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Run Scan",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (scanResult != null) "RE-SCAN SPECIMEN SUBJECT" else "ANALYZE SPECIES BIOLOGY",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                // Error Indicator
                errorMessage?.let { error ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x0DC62828))
                            .border(1.dp, ConservationRed, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Error",
                                tint = ConservationRed
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = error,
                                color = SleekTextDark,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Scanning active state loader
                if (isScanning) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = SleekPrimaryPurple,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "DECODING BIOLOGY PROFILE VIA GEMINI AI...",
                            color = SleekPrimaryPurple,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 5. CLASSIFICATION ANALYSIS REPORT
        scanResult?.let { result ->
            item {
                Spacer(modifier = Modifier.height(20.dp))
                ClassificationReport(result = result)
            }
        }

        // 6. HISTORIC SPECIMENS GALLERY LIST (Room History Logs)
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MenuOpen,
                        contentDescription = "Specimens Log",
                        tint = SleekPrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scanned Specimen History",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = SleekTextDark
                        )
                    )
                }

                if (history.isNotEmpty()) {
                    Text(
                        text = "Recent Scans",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftGrayText
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SleekCardBg)
                        .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = "No Specimens",
                            tint = SoftGrayText.copy(alpha = 0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "History Catalog is Empty",
                            color = SleekTextDark,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Scanned animals will persist here for offline lookup.",
                            color = SoftGrayText,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    items(history) { scan ->
                        HistoryCardItem(
                            scan = scan,
                            onSelect = { viewModel.loadScanFromHistory(scan) },
                            onDelete = { viewModel.deleteHistoryEntry(scan) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScannerCorners() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 3.dp.toPx()
        val len = 24.dp.toPx()
        val cornerColor = SleekAccentLavender.copy(alpha = 0.85f)

        // Top Left corner
        drawLine(cornerColor, Offset(0f, 0f), Offset(len, 0f), strokeWidth)
        drawLine(cornerColor, Offset(0f, 0f), Offset(0f, len), strokeWidth)

        // Top Right corner
        drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width - len, 0f), strokeWidth)
        drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width, len), strokeWidth)

        // Bottom Left corner
        drawLine(cornerColor, Offset(0f, size.height), Offset(len, size.height), strokeWidth)
        drawLine(cornerColor, Offset(0f, size.height), Offset(0f, size.height - len), strokeWidth)

        // Bottom Right corner
        drawLine(cornerColor, Offset(size.width, size.height), Offset(size.width - len, size.height), strokeWidth)
        drawLine(cornerColor, Offset(size.width, size.height), Offset(size.width, size.height - len), strokeWidth)
    }
}

@Composable
fun LaserScanSweep(lineYPercent: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val y = size.height * lineYPercent
        
        // Solid thick sleeping violet laser beam
        drawLine(
            color = SleekAccentLavender,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 3.dp.toPx()
        )

        // Volumetric lavender laser sweep glow
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    SleekAccentLavender.copy(alpha = 0.35f),
                    Color.Transparent
                )
            ),
            topLeft = Offset(0f, y - 40.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width, 40.dp.toPx())
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassificationReport(result: GeminiClassificationResult) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = SleekCardBg),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(1.dp, BorderOutline, RoundedCornerShape(28.dp))
            .testTag("classification_report_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Title Header & Confidence Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.commonName ?: "Unknown Specimen",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = SleekTextDark
                    )
                    Text(
                        text = result.scientificName ?: "Unknown Taxa",
                        fontSize = 15.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        color = SleekPrimaryPurple,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // Confidence floating pill
                val confidence = result.confidenceClassified ?: "low"
                val pillColor = when (confidence.lowercase()) {
                    "high" -> Color(0xFF2E7D32)
                    "medium" -> HighContrastOrange
                    else -> SoftGrayText
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillColor.copy(alpha = 0.12f))
                        .border(1.dp, pillColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${confidence.uppercase()} CONF.",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillColor,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // General Description text
            Text(
                text = result.description ?: "Analyzing visual biology metrics completed. Ready to explore data elements.",
                color = SleekTextMuted,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            HorizontalDivider(
                color = BorderOutline,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            // Diet and Habitat indicators
            Row(modifier = Modifier.fillMaxWidth()) {
                // Habitat block
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Habitat Icon",
                        tint = SleekPrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "HABITAT",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftGrayText,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = result.habitat ?: "Unknown Location",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SleekTextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Diet block
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = "Diet Icon",
                        tint = SleekPrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "DIET CATEGORY",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftGrayText,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = result.diet ?: "Unknown Class",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SleekTextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Conservation pill indicator
            val status = result.conservationStatus ?: "Least Concern"
            val statusColor = when {
                status.contains("Least Concern", ignoreCase = true) -> Color(0xFF2E7D32)
                status.contains("Near Threatened", ignoreCase = true) -> SleekPrimaryPurple
                status.contains("Vulnerable", ignoreCase = true) -> HighContrastOrange
                status.contains("Endangered", ignoreCase = true) || status.contains("Extinct", ignoreCase = true) -> ConservationRed
                else -> HighContrastOrange
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.08f))
                    .border(1.dp, statusColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Conservation Check",
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "IUCN CONSERVATION STATUS",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftGrayText,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = status.uppercase(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = statusColor
                    )
                }
            }

            HorizontalDivider(
                color = BorderOutline,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            // Dynamic Taxonomy Tree Label
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = "Tree",
                    tint = SleekPrimaryPurple,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "TAXONOMICAL HIERARCHY",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = SleekTextDark
                )
            }

            // Flex Taxonomy display grids
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TaxonomyPill(rank = "Kingdom", name = result.kingdom ?: "Animalia")
                TaxonomyPill(rank = "Phylum", name = result.phylum ?: "Chordata")
                TaxonomyPill(rank = "Class", name = result.clazz ?: "Mammalia")
                TaxonomyPill(rank = "Order", name = result.order ?: "Carnivora")
                TaxonomyPill(rank = "Family", name = result.family ?: "Felidae")
                TaxonomyPill(rank = "Genus", name = result.genus ?: "Panthera")
                TaxonomyPill(rank = "Species", name = result.species ?: "P. leo")
            }

            val facts = result.funFacts ?: emptyList()
            if (facts.isNotEmpty()) {
                HorizontalDivider(
                    color = BorderOutline,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )

                // Fun Facts section
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Secrets icon",
                        tint = SleekPrimaryPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BIOSCALER SPECIES ANOMALIES & FACTS",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        fontWeight = FontWeight.Bold,
                        color = SleekTextDark
                    )
                }

                facts.forEach { fact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "✦",
                            color = SleekPrimaryPurple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = fact,
                            color = SleekTextMuted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaxonomyPill(rank: String, name: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.dp, BorderOutline, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column {
            Text(
                text = rank.uppercase(),
                fontSize = 7.sp,
                color = SoftGrayText,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = name,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = AccentRankColor(rank)
            )
        }
    }
}

// Visual accent hues for taxons to present gorgeous variety
fun AccentRankColor(rank: String): Color {
    return when (rank.lowercase()) {
        "kingdom" -> Color(0xFF8E24AA) // magenta-purple
        "phylum" -> Color(0xFF1565C0) // marine blue
        "class" -> Color(0xFF00838F) // deep cyan
        "order" -> Color(0xFF2E7D32) // deep forest green
        "family" -> Color(0xFFE65100) // sharp pumpkin orange
        "genus" -> Color(0xFFD84315) // bold terracotta red-orange
        else -> SleekTextDark
    }
}

@Composable
fun HistoryCardItem(
    scan: AnimalScan,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SleekCardBg),
        modifier = Modifier
            .width(190.dp)
            .height(210.dp)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .testTag("history_item_${scan.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Miniature snapshot card rendering
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp)
                ) {
                    AsyncImage(
                        model = scan.localImagePath,
                        contentDescription = scan.commonName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    )
                    
                    // Small date bottom pill
                    val dateFormatted = remember(scan.timestamp) {
                        try {
                            val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                            sdf.format(Date(scan.timestamp))
                        } catch (e: Exception) {
                            "Recent"
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x99000000))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = dateFormatted,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Text labels describing common & taxonomy values
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = scan.commonName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scan.scientificName,
                        fontSize = 10.sp,
                        fontStyle = FontStyle.Italic,
                        color = SleekPrimaryPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                    )

                    // Habitat mini chip details
                    Text(
                        text = scan.habitat,
                        fontSize = 9.sp,
                        color = SoftGrayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            // Floating Delete specimen bubble
            IconButton(
                onClick = { onDelete() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .background(Color(0x19C62828), shape = CircleShape)
                    .border(0.5.dp, BorderOutline, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Purge entry",
                    tint = ConservationRed,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
