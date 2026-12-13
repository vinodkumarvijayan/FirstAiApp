package com.vk.firstaiapp.presentation.chat

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import androidx.compose.ui.tooling.preview.Preview
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

data class ParsedRoast(val roast: String, val fix: String, val score: Int)

fun parseRoastContent(text: String): ParsedRoast? {
    if (!text.contains("Roast:") && !text.contains("Fix:") && !text.contains("Score:")) return null
    val r = text.indexOf("Roast:")
    val f = text.indexOf("Fix:")
    val s = text.indexOf("Score:")
    
    // We remove the labels to display them nicely in the UI
    val roast = if (r != -1) text.substring(r, listOf(f, s).filter { it > r }.minOrNull() ?: text.length).trim() else ""
    val fix = if (f != -1) text.substring(f, listOf(r, s).filter { it > f }.minOrNull() ?: text.length).trim() else ""
    val scoreText = if (s != -1) text.substring(s, listOf(r, f).filter { it > s }.minOrNull() ?: text.length).trim() else ""
    
    val scoreInt = scoreText.takeWhile { !it.isDigit() }.let { scoreText.substring(it.length) }.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    return ParsedRoast(roast, fix, scoreInt)
}

@Composable
fun RoastScreen(
    modifier: Modifier = Modifier,
    uiState: AiUiState,
    onUpdateStyle: (PROMPTSTYLE) -> Unit,
    onSendPrompt: (String) -> Unit,
    onRetry: () -> Unit = {},
    onCancelStream: () -> Unit
) {
    var codeSnippet by remember { mutableStateOf("") }

    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Day 4: System Instructions, Prompt Engineering, Zero/Few-shot, Prompt Injection", fontWeight = FontWeight.Bold)
        Text("System instructions set the persona. Prompt engineering crafts the input. Zero-shot uses no examples, Few-shot uses examples, and Prompt injection is bypassing rules.", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PROMPTSTYLE.entries.forEach { style ->
                FilterChip(
                    selected = uiState.currentPROMPTSTYLE == style,
                    onClick = { onUpdateStyle(style) },
                    label = { Text(style.name) },
                    enabled = !uiState.isLoading
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = codeSnippet,
            onValueChange = { codeSnippet = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            label = { Text("Paste Kotlin Code Here") },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            enabled = !uiState.isLoading,
            trailingIcon = {
                if (codeSnippet.isNotEmpty()) {
                    IconButton(onClick = { codeSnippet = "" }) {
                        Icon(Icons.Default.Clear, "Clear text")
                    }
                }
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onSendPrompt("Code:\n$codeSnippet") },
            enabled = codeSnippet.isNotBlank() && !uiState.isLoading,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (uiState.isLoading) "Roasting..." else "Roast me", fontSize = 18.sp)
        }
        if (uiState.isLoading && uiState.response == null) {
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onCancelStream, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancel")
            }
        }
        uiState.error?.let { error ->
            Spacer(modifier = Modifier.height(16.dp))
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
        }
        if (uiState.response != null) {
            Spacer(modifier = Modifier.height(16.dp))
            val parsed = parseRoastContent(uiState.response)
            if (parsed != null) {
                // Share Button
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            val cachePath = File(context.cacheDir, "images")
                            cachePath.mkdirs()
                            val file = File(cachePath, "roast.png")
                            val stream = FileOutputStream(file)
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                            stream.close()
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Roast"))
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Share, "Share Roast")
                }

                // Roast Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight() // Important: Ensures drawing bounds aren't clipped by scroll view
                        .drawWithContent {
                            graphicsLayer.record { this@drawWithContent.drawContent() }
                            drawContent()
                        }
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(Color(0xFF1A1C29), Color(0xFF11131A))
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(20.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically, 
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("🔥", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CODE ROAST", 
                            color = Color.White, 
                            fontSize = 18.sp, 
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("🔥", fontSize = 24.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text("THE CRIME:", color = Color(0xFFAAAAAA), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    val lines = codeSnippet.lines().take(6).joinToString("\n")
                    Text(
                        text = lines,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE0E0E0),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF000000), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text("THE ROAST:", color = Color(0xFFFF5252), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "“${parsed.roast}”",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        lineHeight = 24.sp
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text("THE REDEMPTION:", color = Color(0xFF4CAF50), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = parsed.fix,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF3DDC84),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E2622), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val animatedScore by animateIntAsState(
                        targetValue = parsed.score,
                        animationSpec = tween(durationMillis = 1500),
                        label = "score"
                    )
                    val scoreColor = when {
                        animatedScore <= 4 -> Color(0xFFFF5252)
                        animatedScore <= 7 -> Color(0xFFFFC107)
                        else -> Color(0xFF4CAF50)
                    }
                    
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .background(scoreColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "$animatedScore / 10",
                            color = scoreColor,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Roasted by my own AI app · #31DaysOfAndroidAI",
                        color = Color(0xFF757575),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            } else {
                Text(text = uiState.response)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoastScreen(
    modifier: Modifier = Modifier, 
    viewModel: AiViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Day 4") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        RoastScreen(
            modifier = modifier.padding(innerPadding),
            uiState = uiState,
            onUpdateStyle = { viewModel.updateStyle(it) },
            onSendPrompt = { viewModel.sendPrompt(it) },
            onRetry = { viewModel.retryLast() },
            onCancelStream = { viewModel.cancelStream() }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RoastScreenPreview() {
    FirstAiAppTheme {
        RoastScreen(
            uiState = AiUiState(
                isLoading = false,
                response = "Roast: Three !! in one line. That's not null safety, that's a trust exercise.\nFix: val name = user?.profile?.name ?: \"Guest\"\nScore: 2/10",
                tokenCount = 14,
                ttftMs = 245,
                totalTimeS = 1.2,
                currentPROMPTSTYLE = PROMPTSTYLE.PERSONA
            ),
            onUpdateStyle = {},
            onSendPrompt = {},
            onCancelStream = {}
        )
    }
}
