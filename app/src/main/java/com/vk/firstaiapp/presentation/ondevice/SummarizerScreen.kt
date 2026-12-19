package com.vk.firstaiapp.presentation.ondevice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

private object SummarizerColors {
    val Green = Color(0xFF157447)
    val GreenContainer = Color(0xFFDFF5E8)
    val Blue = Color(0xFF1D4ED8)
    val BlueContainer = Color(0xFFDBEAFE)
    val Amber = Color(0xFFB45309)
    val AmberContainer = Color(0xFFFEF3C7)
    val Grey = Color(0xFF5F6368)
    val GreyContainer = Color(0xFFECEFF1)
}

/** Day 9 entry screen: summarizes text on-device with Gemini Nano or honest cloud fallback. */
@Composable
fun SummarizerScreen(
    modifier: Modifier = Modifier,
    viewModel: SummarizerViewModel = viewModel(),
    onNavigateBack: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    SummarizerScreenContent(
        uiState = uiState,
        onInputChange = viewModel::updateInput,
        onCloudAllowedChange = viewModel::setCloudAllowed,
        onSummarize = viewModel::summarize,
        onCancel = viewModel::cancel,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

/** Stateless UI for the "Offline summariser" screen, supporting previews and testing. */
@Composable
fun SummarizerScreenContent(
    uiState: SummarizerUiState,
    onInputChange: (String) -> Unit,
    onCloudAllowedChange: (Boolean) -> Unit,
    onSummarize: () -> Unit,
    onCancel: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Offline summariser") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NanoStatusChip(nanoSetup = uiState.nanoSetup)

            // Privacy control for honest cloud fallback
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Allow cloud when needed",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = uiState.cloudAllowed,
                    onCheckedChange = onCloudAllowedChange,
                    enabled = !uiState.isRunning,
                )
            }

            OutlinedTextField(
                value = uiState.inputText,
                onValueChange = onInputChange,
                label = { Text("Paste article text (400+ chars)") },
                enabled = !uiState.isRunning,
                minLines = 5,
                maxLines = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp),
                trailingIcon = {
                    if (uiState.inputText.isNotEmpty() && !uiState.isRunning) {
                        IconButton(onClick = { onInputChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear text")
                        }
                    }
                },
            )

            // Live character and token estimate counter
            val isOverLimit = uiState.exceedsOnDeviceLimit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${uiState.charCount} chars · ≈ ${uiState.estimatedTokens} tokens",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isOverLimit) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isOverLimit) FontWeight.Bold else FontWeight.Normal,
                )
                if (isOverLimit) {
                    Text(
                        text = "Will use the cloud",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSummarize,
                    enabled = !uiState.isRunning,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (uiState.isRunning) "Summarising..." else "Summarise")
                }
                if (uiState.isRunning) {
                    OutlinedButton(onClick = onCancel) {
                        Text("Cancel")
                    }
                }
            }

            uiState.message?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            if (uiState.sourceLabel != null || uiState.summary.isNotEmpty()) {
                OutlinedCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        uiState.sourceLabel?.let { label ->
                            SourceLabelBadge(
                                label = label,
                                isCloud = uiState.isCloudSource,
                            )
                        }
                        if (uiState.summary.isNotEmpty()) {
                            Text(
                                text = uiState.summary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else if (uiState.isRunning) {
                            Text(
                                text = "Writing bullets...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (uiState.firstWordsMs != null || uiState.totalTimeMs != null) {
                    val first = uiState.firstWordsMs?.let { "$it ms" } ?: "..."
                    val done = uiState.totalTimeMs?.let { "$it ms" } ?: "..."
                    Text(
                        text = "First words in $first · done in $done",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NanoStatusChip(nanoSetup: NanoSetupState) {
    val containerColor: Color
    val contentColor: Color
    val label: String
    when (nanoSetup) {
        NanoSetupState.Ready -> {
            containerColor = SummarizerColors.GreenContainer
            contentColor = SummarizerColors.Green
            label = "Gemini Nano ready"
        }
        is NanoSetupState.Downloading -> {
            containerColor = SummarizerColors.AmberContainer
            contentColor = SummarizerColors.Amber
            label = "Downloading Gemini Nano… ${(nanoSetup.progress * 100).toInt()}%"
        }
        NanoSetupState.Unavailable -> {
            containerColor = SummarizerColors.GreyContainer
            contentColor = SummarizerColors.Grey
            label = "No Gemini Nano on this phone"
        }
        NanoSetupState.Checking -> {
            containerColor = SummarizerColors.GreyContainer
            contentColor = SummarizerColors.Grey
            label = "Checking Gemini Nano…"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f)),
        ) {
            Text(
                text = label,
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        if (nanoSetup is NanoSetupState.Downloading) {
            LinearProgressIndicator(
                progress = { nanoSetup.progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SourceLabelBadge(
    label: String,
    isCloud: Boolean,
) {
    val container = if (isCloud) SummarizerColors.BlueContainer else SummarizerColors.GreenContainer
    val content = if (isCloud) SummarizerColors.Blue else SummarizerColors.Green
    Surface(
        color = container,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, content.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            color = content,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Preview(name = "Summariser On-Device", showBackground = true)
@Composable
fun SummarizerScreenOnDevicePreview() {
    FirstAiAppTheme {
        SummarizerScreenContent(
            uiState = SummarizerUiState(
                nanoSetup = NanoSetupState.Ready,
                inputText = "Sample article text. ".repeat(30),
                sourceLabel = "On this phone · Gemini Nano",
                isCloudSource = false,
                summary = "* First key takeaway from the article.\n* Second takeaway.\n* Third takeaway.",
                firstWordsMs = 620,
                totalTimeMs = 1480,
            ),
            onInputChange = {},
            onCloudAllowedChange = {},
            onSummarize = {},
            onCancel = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Summariser Cloud Fallback", showBackground = true)
@Composable
fun SummarizerScreenCloudPreview() {
    FirstAiAppTheme {
        SummarizerScreenContent(
            uiState = SummarizerUiState(
                nanoSetup = NanoSetupState.Downloading(0.42f),
                inputText = "Word ".repeat(3200),
                sourceLabel = "Cloud · Too long for on-device",
                isCloudSource = true,
                summary = "* Summary generated via cloud fallback.",
                firstWordsMs = 890,
                totalTimeMs = 1920,
            ),
            onInputChange = {},
            onCloudAllowedChange = {},
            onSummarize = {},
            onCancel = {},
            onNavigateBack = {},
        )
    }
}
