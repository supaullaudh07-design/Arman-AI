package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.VoiceController
import com.example.data.model.AppLanguage
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraPrimaryGradient
import com.example.ui.theme.NexoraPurple
import com.example.ui.theme.NexoraVioletGlow
import com.example.ui.viewmodel.ActiveChatUiState

@Composable
fun VoiceAssistantScreen(
    language: AppLanguage,
    autoSpeak: Boolean,
    chatState: ActiveChatUiState,
    voiceController: VoiceController,
    onLanguageChange: (AppLanguage) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onSubmitVoiceQuery: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceState by voiceController.state.collectAsStateWithLifecycle()
    var lastSpokenToken by remember { mutableStateOf(0L) }
    var lastUserQuery by remember { mutableStateOf("") }
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    // Speak completed AI replies automatically when auto-speak is enabled
    LaunchedEffect(chatState.lastCompletedMessageToken) {
        val reply = chatState.lastCompletedAssistantText
        if (autoSpeak &&
            !reply.isNullOrBlank() &&
            chatState.lastCompletedMessageToken != 0L &&
            chatState.lastCompletedMessageToken != lastSpokenToken
        ) {
            lastSpokenToken = chatState.lastCompletedMessageToken
            voiceController.speak(reply, language.code)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            voiceController.startListening(language.code) { spoken ->
                lastUserQuery = spoken
                onSubmitVoiceQuery(spoken)
            }
        } else {
            permissionDeniedMsg = "Microphone permission was denied. Enable RECORD_AUDIO in system settings to use voice input."
        }
    }

    fun toggleMic() {
        if (voiceState.listening) {
            voiceController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionDeniedMsg = null
            voiceController.startListening(language.code) { spoken ->
                lastUserQuery = spoken
                onSubmitVoiceQuery(spoken)
            }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voiceOrb")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )
    val dynamicRms by animateFloatAsState(
        targetValue = if (voiceState.listening) voiceState.rmsLevel else 0f,
        animationSpec = spring(stiffness = 220f),
        label = "rmsAnim"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    voiceController.stopListening()
                    voiceController.stopSpeaking()
                    onBack()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("voice_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Voice Assistant",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "SPEAK & HEAR ANSWERS",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexoraCyanGlow
                )
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        // Language chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang.nativeLabel) }
                )
            }
        }

        // Animated Neural Voice Orb
        Box(
            modifier = Modifier
                .size(240.dp)
                .clickable { toggleMic() }
                .testTag("voice_orb_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.28f
                val activeBoost = if (voiceState.listening) (dynamicRms * 34f) else 0f
                val scale = if (voiceState.listening || chatState.sending || voiceState.speaking) idlePulse else 1f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NexoraElectricBlue.copy(alpha = 0.35f),
                            NexoraPurple.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = (baseRadius * 1.9f + activeBoost) * scale
                    ),
                    radius = (baseRadius * 1.9f + activeBoost) * scale,
                    center = center
                )

                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(NexoraCyanGlow, NexoraElectricBlue, NexoraPurple, NexoraVioletGlow, NexoraCyanGlow)
                    ),
                    radius = (baseRadius * 1.32f + activeBoost * 0.6f) * scale,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NexoraCyanGlow.copy(alpha = 0.25f), Color.Transparent),
                        center = center,
                        radius = baseRadius * 1.15f
                    ),
                    radius = baseRadius * 1.15f,
                    center = center
                )
            }

            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(NexoraPrimaryGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (voiceState.listening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = stringResource(R.string.cd_voice_input),
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // Status label
        Text(
            text = when {
                voiceState.listening -> "Listening… tap orb to stop"
                chatState.sending -> "Arman AI is thinking…"
                voiceState.speaking -> "Speaking answer aloud…"
                else -> "Tap the orb and ask anything"
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (voiceState.listening) NexoraCyanGlow else MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        // Live transcript / response card
        val displayTranscript = voiceState.partialText.ifBlank { lastUserQuery }
        if (displayTranscript.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "YOU SAID",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexoraElectricBlue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = displayTranscript,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        val aiText = chatState.streamingReply ?: chatState.lastCompletedAssistantText
        if (!aiText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, NexoraPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ARMAN VOICE REPLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexoraCyanGlow
                        )
                        IconButton(
                            onClick = {
                                if (voiceState.speaking) voiceController.stopSpeaking()
                                else voiceController.speak(aiText, language.code)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (voiceState.speaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_speak_response),
                                tint = NexoraCyanGlow
                            )
                        }
                    }
                    Text(
                        text = aiText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        val err = permissionDeniedMsg ?: voiceState.errorMessage ?: chatState.errorMessage
        if (!err.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Auto-speak toggle & quick voice test prompts
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Speak AI Answers",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Reads replies aloud using Android Text-to-Speech",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoSpeak,
                    onCheckedChange = onAutoSpeakChange,
                    modifier = Modifier.testTag("voice_autospeak_switch")
                )
            }
        }

        // Quick tap prompts for emulator or quiet environments
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Or tap a quick voice prompt:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf(
                "Give me a 20-second motivational boost",
                "आज के लिए एक अच्छा सुविचार हिंदी में सुनाओ"
            ).forEach { quick ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            lastUserQuery = quick
                            onSubmitVoiceQuery(quick)
                        }
                ) {
                    Text(
                        text = quick,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
