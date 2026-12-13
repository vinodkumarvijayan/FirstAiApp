package com.vk.firstaiapp.presentation.sampler

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

@Composable
fun SamplerScreen(
    modifier: Modifier = Modifier,
    uiState: SamplerUiState,
    onUpdateTemperature: (Double) -> Unit,
    onUpdateTopK: (Int) -> Unit,
    onUpdateTopP: (Double) -> Unit,
    onPick20: () -> Unit
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        // Day 3 Learning Header
        Text(
            text = "Day 3: Temperature, Top-K, Top-P",
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Temperature controls creativity, Top-K limits choices to the top 'K' words, Top-P limits choices to a cumulative probability percentage.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "The best thing about Android is that it's ___",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Temperature Slider
        Text("Temperature: ${String.format(java.util.Locale.US, "%.2f", uiState.temperature)}")
        Slider(
            value = uiState.temperature.toFloat(),
            onValueChange = { onUpdateTemperature(it.toDouble()) },
            valueRange = 0.1f..2.0f
        )

        // Top-K Slider
        Text("Top-K: ${uiState.topK}")
        Slider(
            value = uiState.topK.toFloat(),
            onValueChange = { onUpdateTopK(it.toInt()) },
            valueRange = 1f..6f,
            steps = 4 // 1 to 6 with steps at 2, 3, 4, 5
        )

        // Top-P Slider
        Text("Top-P: ${String.format(java.util.Locale.US, "%.2f", uiState.topP)}")
        Slider(
            value = uiState.topP.toFloat(),
            onValueChange = { onUpdateTopP(it.toDouble()) },
            valueRange = 0.1f..1.0f
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { onPick20() }, modifier = Modifier.fillMaxWidth()) {
            Text("Pick 20 words")
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Word Bars
        uiState.wordStates.forEach { wordState ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Text(wordState.word, modifier = Modifier.width(80.dp))

                Box(modifier = Modifier.weight(1f).height(24.dp).background(Color.LightGray.copy(alpha = 0.3f))) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = wordState.displayProb.toFloat())
                            .background(if (wordState.isKept) MaterialTheme.colorScheme.primary else Color.Gray)
                    )
                    Text(
                        text = "${(wordState.displayProb * 100).toInt()}%",
                        color = if (wordState.isKept) Color.White else Color.Black,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Text(
                    text = "x${wordState.pickCount}",
                    modifier = Modifier.width(40.dp).padding(start = 8.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SamplerScreen(
    modifier: Modifier = Modifier, 
    viewModel: SamplerViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Day 3") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        SamplerScreen(
            modifier = modifier.padding(innerPadding),
            uiState = state,
            onUpdateTemperature = { viewModel.updateTemperature(it) },
            onUpdateTopK = { viewModel.updateTopK(it) },
            onUpdateTopP = { viewModel.updateTopP(it) },
            onPick20 = { viewModel.pick20() }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SamplerScreenPreview() {
    FirstAiAppTheme {
        SamplerScreen(
            uiState = SamplerUiState(
                temperature = 1.0,
                topK = 3,
                topP = 0.9,
                wordStates = listOf(
                    WordState("awesome", 0.6, true, 12),
                    WordState("fast", 0.3, true, 6),
                    WordState("smooth", 0.1, true, 2),
                    WordState("buggy", 0.0, false, 0)
                )
            ),
            onUpdateTemperature = {},
            onUpdateTopK = {},
            onUpdateTopP = {},
            onPick20 = {}
        )
    }
}
