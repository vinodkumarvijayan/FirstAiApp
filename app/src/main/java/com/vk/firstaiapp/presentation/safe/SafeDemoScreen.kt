package com.vk.firstaiapp.presentation.safe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

/** Day 7 screen for testing retries, 30s timeout, offline guard, single-flight lock, and App Check. */
@Composable
fun SafeDemoScreen(
    modifier: Modifier = Modifier,
    viewModel: SafeDemoViewModel = viewModel(),
    onNavigateBack: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    SafeDemoScreenContent(
        uiState = uiState,
        onPromptChange = viewModel::updatePrompt,
        onToggleWrongModel = viewModel::setUseWrongModel,
        onSend = { viewModel.send() },
        onRetry = viewModel::retryLast,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeDemoScreenContent(
    uiState: SafeDemoUiState,
    onPromptChange: (String) -> Unit,
    onToggleWrongModel: (Boolean) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Day 7: Production-Safe AI") },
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
            Text(
                text = "Retries (backoff + jitter), 30s timeout, offline check & App Check",
                fontWeight = FontWeight.Bold,
            )
            OutlinedCard(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "App Check: ${uiState.appCheckMode}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Requests fired this session: ${uiState.requestCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Simulate wrong model name",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Tests permanent/config failure without crashing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = uiState.useWrongModel,
                    onCheckedChange = onToggleWrongModel,
                    enabled = !uiState.isLoading,
                )
            }

            OutlinedTextField(
                value = uiState.prompt,
                onValueChange = onPromptChange,
                label = { Text("Prompt") },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (uiState.prompt.isNotEmpty() && !uiState.isLoading) {
                        IconButton(onClick = { onPromptChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear prompt")
                        }
                    }
                },
            )

            Button(
                onClick = onSend,
                enabled = uiState.prompt.isNotBlank() && !uiState.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (uiState.isLoading) "Sending..." else "Send")
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            uiState.error?.let { error ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = error.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        if (error.canRetry && uiState.lastPrompt != null) {
                            Button(onClick = onRetry) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            uiState.reply?.let { reply ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Response",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = reply, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Preview(name = "Day 7 Ready", showBackground = true)
@Composable
fun SafeDemoScreenReadyPreview() {
    FirstAiAppTheme {
        SafeDemoScreenContent(
            uiState = SafeDemoUiState(
                reply = "Exponential backoff doubles the wait after each failed retry, and jitter adds a small random delay so devices do not hit the server at the exact same instant.",
                requestCount = 1,
            ),
            onPromptChange = {},
            onToggleWrongModel = {},
            onSend = {},
            onRetry = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Day 7 Error", showBackground = true)
@Composable
fun SafeDemoScreenErrorPreview() {
    FirstAiAppTheme {
        SafeDemoScreenContent(
            uiState = SafeDemoUiState(
                error = SafeDemoUiState.Error("No internet. Connect and tap Retry.", canRetry = true),
                lastPrompt = "Explain backoff",
            ),
            onPromptChange = {},
            onToggleWrongModel = {},
            onSend = {},
            onRetry = {},
            onNavigateBack = {},
        )
    }
}
