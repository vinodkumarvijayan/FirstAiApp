package com.vk.firstaiapp.presentation.ondevice

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private object DeviceCheckColors {
    val Green = Color(0xFF157447)
    val GreenContainer = Color(0xFFDFF5E8)
    val Amber = Color(0xFFB45309)
    val AmberContainer = Color(0xFFFEF3C7)
    val Red = Color(0xFFC62828)
    val RedContainer = Color(0xFFFEE2E2)
    val Grey = Color(0xFF5F6368)
}

/** Entry screen for Day 8: displays hardware capabilities, Nano status, and model fit. */
@Composable
fun DeviceCheckScreen(
    modifier: Modifier = Modifier,
    viewModel: DeviceCheckViewModel = viewModel(),
    onNavigateBack: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    DeviceCheckScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

/** Stateless UI for the "Can my phone run AI?" screen, supporting previews and sharing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceCheckScreenContent(
    uiState: DeviceCheckUiState,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val reportCardLayer = rememberGraphicsLayer()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Can my phone run AI?") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        val facts = uiState.deviceFacts
        if (facts == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header card with phone name, chip, and Android version
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = facts.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Chip: ${facts.chip}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Text(
                        text = "Android SDK ${facts.android}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            // Three stat tiles: total RAM, free RAM, free storage (1 decimal GB)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile(
                    label = "Total RAM",
                    value = formatGbOneDecimal(facts.totalRamGb),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Free RAM",
                    value = formatGbOneDecimal(facts.freeRamGb),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Free Storage",
                    value = formatGbOneDecimal(facts.freeStorageGb),
                    modifier = Modifier.weight(1f),
                )
            }

            // Big Gemini Nano badge with spinner while checkNano runs
            OutlinedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Gemini Nano (AICore)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (uiState.isCheckingNano) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        Text(
                            text = "Checking AICore feature status...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val status = uiState.nanoStatus ?: NanoStatus.UNAVAILABLE
                        NanoStatusBadge(status = status)
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Local model catalogue list
            Text(
                text = "Local Models (LiteRT-LM)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.modelFits.forEach { item ->
                    ModelFitRow(item = item)
                }
            }

            // Shareable Report Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Shareable Report Card",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        coroutineScope.launch {
                            shareReportCard(context, reportCardLayer)
                        }
                    },
                    enabled = !uiState.isCheckingNano,
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share", maxLines = 1)
                }
            }

            ShareableReportCard(
                phoneName = facts.name,
                nanoStatus = uiState.nanoStatus,
                isCheckingNano = uiState.isCheckingNano,
                biggestFit = uiState.biggestFittingModel,
                graphicsLayer = reportCardLayer,
            )

            // Rule-of-thumb footer
            Text(
                text = "Rule of thumb: model + KV cache ≈ 1.3 × file size; one app should use at most about a third of RAM.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NanoStatusBadge(
    status: NanoStatus,
    modifier: Modifier = Modifier,
) {
    val (bgColor, textColor, badgeTitle) = when (status) {
        NanoStatus.AVAILABLE -> Triple(DeviceCheckColors.Green, Color.White, "AVAILABLE")
        NanoStatus.DOWNLOADABLE -> Triple(DeviceCheckColors.Amber, Color.White, "DOWNLOADABLE")
        NanoStatus.DOWNLOADING -> Triple(DeviceCheckColors.Amber, Color.White, "DOWNLOADING")
        NanoStatus.UNAVAILABLE -> Triple(DeviceCheckColors.Grey, Color.White, "UNAVAILABLE")
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Text(
            text = "Gemini Nano · $badgeTitle",
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun ModelFitRow(item: ModelFitItem) {
    OutlinedCard(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.model.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.model.fileGb} GB · ${item.model.measured}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            FitChip(fit = item.fit)
        }
    }
}

@Composable
private fun FitChip(fit: Fit) {
    val (container, content, text) = when (fit) {
        Fit.FITS -> Triple(DeviceCheckColors.GreenContainer, DeviceCheckColors.Green, "Fits")
        Fit.TIGHT -> Triple(DeviceCheckColors.AmberContainer, DeviceCheckColors.Amber, "Tight")
        Fit.NO_ROOM -> Triple(DeviceCheckColors.RedContainer, DeviceCheckColors.Red, "No room")
    }

    Surface(
        color = container,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, content.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            color = content,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ShareableReportCard(
    phoneName: String,
    nanoStatus: NanoStatus?,
    isCheckingNano: Boolean,
    biggestFit: LocalModel?,
    graphicsLayer: GraphicsLayer,
) {
    // Capture only this card into graphicsLayer for PNG sharing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .drawWithContent {
                graphicsLayer.record { this@drawWithContent.drawContent() }
                drawContent()
            }
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E2938), Color(0xFF071721)),
                ),
                shape = RoundedCornerShape(20.dp),
            )
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "ON-DEVICE AI REPORT CARD",
            color = Color(0xFF93C5FD),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
        Text(
            text = phoneName,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (isCheckingNano) {
            Text(
                text = "Checking Gemini Nano...",
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
            )
        } else {
            NanoStatusBadge(status = nanoStatus ?: NanoStatus.UNAVAILABLE)
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "BIGGEST MODEL THAT FITS",
                color = Color(0xFF94A3B8),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = biggestFit?.let { "${it.name} (${it.fileGb} GB)" } ?: "None fits",
                color = if (biggestFit != null) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Checked by my own AI app · #31DaysOfAndroidAI",
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatGbOneDecimal(gb: Double): String =
    String.format(Locale.US, "%.1f GB", gb)

/** Renders the recorded report card bitmap to cache and launches the Android share sheet. */
private suspend fun shareReportCard(
    context: Context,
    graphicsLayer: GraphicsLayer,
) {
    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
    val uri = withContext(Dispatchers.IO) {
        val cachePath = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(cachePath, "device_report_card.png")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Report Card"))
}

@Preview(name = "Device Check Ready", showBackground = true)
@Composable
fun DeviceCheckScreenReadyPreview() {
    val sampleFacts = DeviceFacts(
        name = "Google Pixel 9 Pro",
        chip = "Google Tensor G4",
        android = 35,
        totalRamGb = 16.0,
        freeRamGb = 7.4,
        freeStorageGb = 48.2,
        lowRam = false,
    )
    FirstAiAppTheme {
        DeviceCheckScreenContent(
            uiState = DeviceCheckUiState(
                deviceFacts = sampleFacts,
                isCheckingNano = false,
                nanoStatus = NanoStatus.AVAILABLE,
                modelFits = catalogue.map { ModelFitItem(it, fitOf(it, sampleFacts)) },
            ),
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Device Check Checking", showBackground = true)
@Composable
fun DeviceCheckScreenCheckingPreview() {
    val sampleFacts = DeviceFacts(
        name = "Android Emulator",
        chip = "Unknown",
        android = 34,
        totalRamGb = 8.0,
        freeRamGb = 3.1,
        freeStorageGb = 6.5,
        lowRam = false,
    )
    FirstAiAppTheme {
        DeviceCheckScreenContent(
            uiState = DeviceCheckUiState(
                deviceFacts = sampleFacts,
                isCheckingNano = true,
                nanoStatus = null,
                modelFits = catalogue.map { ModelFitItem(it, fitOf(it, sampleFacts)) },
            ),
            onNavigateBack = {},
        )
    }
}
