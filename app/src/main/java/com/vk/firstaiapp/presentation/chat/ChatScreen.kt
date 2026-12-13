package com.vk.firstaiapp.presentation.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ChatScreen(
    modifier: Modifier = Modifier, 
    viewModel: AiViewModel = viewModel(),
    onNavigateBack: () -> Unit = {} // Added for navigation
) {
    val uiState by viewModel.uiState.collectAsState()

    ChatScreenContent(
        uiState = uiState,
        onSendPrompt = viewModel::sendPrompt,
        onRetry = viewModel::retryLast,
        onCancelStream = viewModel::cancelStream,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreenContent(
    uiState: AiUiState,
    onSendPrompt: (String) -> Unit,
    onRetry: () -> Unit = {},
    onCancelStream: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var prompt by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Day 1 & 2") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
        // Day 1 & 2 Learning Header
        Text(
            text = "Day 1 & 2: Token, Inference, Context Window, Streaming, TTFT, Latency",
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Tokens are building blocks, Inference is the brain at work, Context Window is memory. Streaming delivers progressively, TTFT is time-to-first-token, Latency is total delay.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Text Input Field
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ask Gemini something...") },
            enabled = !uiState.isLoading,
            trailingIcon = {
                if (prompt.isNotEmpty()) {
                    IconButton(onClick = { prompt = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear text")
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Actions Row (Send / Cancel)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    onSendPrompt(prompt)
                },
                enabled = prompt.isNotBlank() && !uiState.isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (uiState.isLoading) "Sending..." else "Send")
            }

            if (uiState.isLoading) {
                Button(onClick = onCancelStream) {
                    Text("Cancel")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Response Area ---
        if (uiState.isLoading && uiState.response == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        uiState.error?.let { error ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = error.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.lastPrompt != null) {
                        Button(onClick = onRetry) {
                            Text("Retry")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (uiState.response != null) {
            Text(
                text = "Tokens: ${uiState.tokenCount}",
                style = MaterialTheme.typography.labelMedium
            )

            if (uiState.ttftMs != null) {
                val totalStr = uiState.totalTimeS?.let { "$it s" } ?: "..."
                Text(
                    text = "TTFT: ${uiState.ttftMs} ms · Total: $totalStr",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = uiState.response)
        }
    }
}
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun ChatScreenPreview() {
    com.vk.firstaiapp.ui.theme.FirstAiAppTheme {
        ChatScreenContent(
            uiState = AiUiState(
                isLoading = false,
                response = "This is a preview response from Gemini.",
                tokenCount = 10,
                ttftMs = 500,
                totalTimeS = 1.2,
                currentPROMPTSTYLE = PROMPTSTYLE.PLAIN
            ),
            onSendPrompt = {},
            onCancelStream = {},
            onNavigateBack = {}
        )
    }
}