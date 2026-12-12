package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.VoiceController
import com.example.data.model.AiStreamState
import com.example.data.model.AppLanguage
import com.example.ui.components.ExternalServiceNoticeBanner
import com.example.ui.components.StreamingAiOutputCard
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraEmerald
import com.example.ui.theme.NexoraPrimaryGradient
import com.example.ui.viewmodel.StudiosViewModel

@Composable
fun AiSearchScreen(
    language: AppLanguage,
    studiosViewModel: StudiosViewModel,
    voiceController: VoiceController,
    onBack: () -> Unit
) {
    val state by studiosViewModel.searchState.collectAsStateWithLifecycle()
    val voiceState by voiceController.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    StudioScaffoldLayout(
        title = "AI Search",
        subtitle = "DEEP SYNTHESIS • EXTERNAL WEB API STATUS",
        onBack = onBack
    ) {
        ExternalServiceNoticeBanner(
            title = "Live Web Search API: Not Configured",
            description = "To crawl live real-time internet results, configure a backend Web Search service (e.g., Google Programmable Search, Tavily, or SerpAPI). Meanwhile, Arman AI runs real Gemini Knowledge Research below without faking live URLs."
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("What would you like to research?") },
            placeholder = { Text("e.g., Compare Kotlin Compose vs Flutter for startups") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_search_input")
        )

        GradientActionButton(
            text = "Run AI Research",
            enabled = query.isNotBlank() && state !is AiStreamState.Loading,
            testTag = "ai_search_submit",
            onClick = { studiosViewModel.runAiSearch(query, language) }
        )

        StreamingAiOutputCard(
            state = state,
            idleHint = "Enter any topic or question to get a structured research summary, key facts, and verification queries.",
            onSpeak = { voiceController.speak(it, language.code) },
            isSpeaking = voiceState.speaking,
            onStopSpeaking = { voiceController.stopSpeaking() }
        )
    }
}

@Composable
fun VideoStudioScreen(
    language: AppLanguage,
    studiosViewModel: StudiosViewModel,
    onBack: () -> Unit
) {
    val state by studiosViewModel.videoState.collectAsStateWithLifecycle()
    val modes = listOf("Full Video Script", "Shot List & B-Roll", "Editing Cut Sheet", "Viral Intro Hooks")
    val durations = listOf("30s Short/Reel", "60s Reel", "5-Min YouTube", "10-Min Deep Dive")

    var selectedMode by rememberSaveable { mutableStateOf(modes.first()) }
    var selectedDuration by rememberSaveable { mutableStateOf(durations[1]) }
    var topic by rememberSaveable { mutableStateOf("") }

    StudioScaffoldLayout(
        title = "Video Studio",
        subtitle = "AI DIRECTOR • SCRIPTS • EDITING ASSISTANT",
        onBack = onBack
    ) {
        ExternalServiceNoticeBanner(
            title = "AI Pre-Production Active • Cloud Video Rendering External",
            description = "Scripts, shot lists, voiceover cues, and editing cut sheets are powered live by Gemini AI. Direct MP4/AI video rendering requires connecting an external video generation API (e.g., Veo or Runway).",
            isLiveViaFirebase = true
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(modes) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(durations) { dur ->
                FilterChip(
                    selected = selectedDuration == dur,
                    onClick = { selectedDuration = dur },
                    label = { Text(dur) }
                )
            }
        }

        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("Describe your video concept") },
            placeholder = { Text("e.g., Cinematic smartphone unboxing with fast transitions") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_studio_input")
        )

        GradientActionButton(
            text = "Generate $selectedMode",
            enabled = topic.isNotBlank() && state !is AiStreamState.Loading,
            testTag = "video_studio_submit",
            onClick = { studiosViewModel.runVideoStudio(selectedMode, topic, selectedDuration, language) }
        )

        StreamingAiOutputCard(
            state = state,
            idleHint = "Choose a video production format and duration to generate a timestamped script, shot list, or editing guide."
        )
    }
}

@Composable
fun AiCreatorScreen(
    language: AppLanguage,
    studiosViewModel: StudiosViewModel,
    onBack: () -> Unit
) {
    val state by studiosViewModel.creatorState.collectAsStateWithLifecycle()
    val formats = listOf("Instagram Captions", "Reels/Shorts Script", "Viral Hashtags", "X / LinkedIn Thread", "Brand Pitch")
    val tones = listOf("Bold & Viral", "Professional", "Storytelling", "Witty", "Inspirational")

    var selectedFormat by rememberSaveable { mutableStateOf(formats.first()) }
    var selectedTone by rememberSaveable { mutableStateOf(tones.first()) }
    var topic by rememberSaveable { mutableStateOf("") }

    StudioScaffoldLayout(
        title = "AI Creator",
        subtitle = "CAPTIONS • SCRIPTS • HASHTAGS • COPY",
        onBack = onBack
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(formats) { format ->
                FilterChip(
                    selected = selectedFormat == format,
                    onClick = { selectedFormat = format },
                    label = { Text(format) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tones) { tone ->
                FilterChip(
                    selected = selectedTone == tone,
                    onClick = { selectedTone = tone },
                    label = { Text(tone) }
                )
            }
        }

        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("What are you creating content about?") },
            placeholder = { Text("e.g., Launching my new AI app Arman AI in India") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("creator_input")
        )

        GradientActionButton(
            text = "Create $selectedFormat",
            enabled = topic.isNotBlank() && state !is AiStreamState.Loading,
            testTag = "creator_submit",
            onClick = { studiosViewModel.runAiCreator(selectedFormat, selectedTone, topic, language) }
        )

        StreamingAiOutputCard(
            state = state,
            idleHint = "Select a format and tone above to generate polished, ready-to-post creative content in English or Hindi."
        )
    }
}

@Composable
fun AiToolsScreen(
    language: AppLanguage,
    studiosViewModel: StudiosViewModel,
    onBack: () -> Unit
) {
    val state by studiosViewModel.toolsState.collectAsStateWithLifecycle()
    val tools = listOf("Hindi ↔ English", "Summarizer", "Grammar & Polish", "Code & Tech")
    var selectedTool by rememberSaveable { mutableStateOf(tools.first()) }
    var inputText by rememberSaveable { mutableStateOf("") }

    StudioScaffoldLayout(
        title = "AI Tools",
        subtitle = "TRANSLATE • SUMMARIZE • REWRITE • CODE",
        onBack = onBack
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tools) { tool ->
                FilterChip(
                    selected = selectedTool == tool,
                    onClick = { selectedTool = tool },
                    label = { Text(tool) }
                )
            }
        }

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Paste text, code, or message for $selectedTool") },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_tools_input")
        )

        GradientActionButton(
            text = "Run $selectedTool",
            enabled = inputText.isNotBlank() && state !is AiStreamState.Loading,
            testTag = "ai_tools_submit",
            onClick = { studiosViewModel.runAiTool(selectedTool, inputText, language) }
        )

        StreamingAiOutputCard(
            state = state,
            idleHint = "Pick a utility above and paste any text or question to process it instantly with Arman AI."
        )

        // Transparent Service & External API Readiness Matrix
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AI Services & API Status",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ServiceStatusRow("Gemini AI & Vision", "Active (Firebase AI Logic)", isReady = true)
                ServiceStatusRow("Cloud Auth & Chat Sync", "Active (Firestore + Google)", isReady = true)
                ServiceStatusRow("Voice Input & TTS", "Active (On-Device Android)", isReady = true)
                ServiceStatusRow("Live Web Search API", "Requires External Search Key", isReady = false)
                ServiceStatusRow("AI Image Rendering", "Requires Firebase Blaze Plan", isReady = false)
                ServiceStatusRow("Cloud Video Rendering", "Requires External Video API", isReady = false)
            }
        }
    }
}

@Composable
private fun ServiceStatusRow(name: String, status: String, isReady: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (isReady) NexoraEmerald else NexoraAmber
        )
    }
}

@Composable
private fun StudioScaffoldLayout(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NexoraCyanGlow
                )
            }
        }
        content()
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun GradientActionButton(
    text: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) NexoraPrimaryGradient
                    else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(text = text, color = Color.White, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
