package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.LogoStorageManager
import com.example.core.VoiceController
import com.example.data.model.AiFeature
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppLanguage
import com.example.ui.components.NexoraBrandLogo
import com.example.ui.components.NexoraChatInputBar
import com.example.ui.components.NexoraFeatureCard
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmerald
import com.example.ui.theme.NexoraIndigo
import com.example.ui.theme.NexoraMagentaAccent
import com.example.ui.theme.NexoraPurple
import com.example.ui.theme.NexoraRoseError
import com.example.ui.theme.NexoraVioletGlow

private val QUICK_PROMPTS = listOf(
    "Explain quantum computing simply",
    "AI क्या है? सरल हिंदी में समझाएं",
    "5 viral YouTube Shorts ideas",
    "Write an Instagram reel hook"
)

@Composable
fun HomeScreen(
    branding: AppBrandingConfig,
    language: AppLanguage,
    isAdmin: Boolean,
    voiceController: VoiceController,
    onQuickPromptSubmit: (String) -> Unit,
    onFeatureClick: (AiFeature) -> Unit,
    onOpenAdmin: () -> Unit,
    onCycleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val customLogo by LogoStorageManager.customLogoFile.collectAsStateWithLifecycle()
    val logoVersion by LogoStorageManager.logoVersion.collectAsStateWithLifecycle()
    val voiceState by voiceController.state.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(language.code) { spoken ->
                inputText = spoken
                onQuickPromptSubmit(spoken)
            }
        }
    }

    fun triggerVoiceInput() {
        if (voiceState.listening) {
            voiceController.stopListening()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            voiceController.startListening(language.code) { spoken ->
                inputText = spoken
                onQuickPromptSubmit(spoken)
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val features = remember { AiFeature.entries }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_nexora_hero_1797074717872),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .alpha(0.32f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Top Brand Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NexoraBrandLogo(
                                customLogoFile = customLogo,
                                logoVersion = logoVersion,
                                size = 46.dp
                            )
                            Column {
                                Text(
                                    text = branding.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = branding.tagline,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexoraCyanGlow
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onCycleLanguage)
                                    .testTag("home_language_chip")
                            ) {
                                Text(
                                    text = language.nativeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            if (isAdmin) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NexoraPurple.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NexoraPurple.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenAdmin)
                                        .testTag("home_admin_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AdminPanelSettings,
                                            contentDescription = "Admin Panel",
                                            tint = NexoraVioletGlow,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Welcome Message
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = branding.welcomeMessage,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (language == AppLanguage.HINDI) {
                                "नमस्ते! हिंदी या अंग्रेज़ी में कुछ भी पूछें।"
                            } else {
                                "Ask anything, speak naturally, or launch an AI studio below."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Large AI Chat Input Box
                    NexoraChatInputBar(
                        value = if (voiceState.listening && voiceState.partialText.isNotBlank()) {
                            voiceState.partialText
                        } else {
                            inputText
                        },
                        onValueChange = { inputText = it },
                        onSend = {
                            val prompt = inputText.trim()
                            if (prompt.isNotBlank()) {
                                inputText = ""
                                onQuickPromptSubmit(prompt)
                            }
                        },
                        onMicClick = { triggerVoiceInput() },
                        isListening = voiceState.listening,
                        largeMode = true
                    )

                    if (voiceState.errorMessage != null) {
                        Text(
                            text = voiceState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Quick Prompt Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QUICK_PROMPTS) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onQuickPromptSubmit(prompt) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NexoraCyanGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Super Suite",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "8 MODULES",
                    style = MaterialTheme.typography.labelMedium,
                    color = NexoraElectricBlue
                )
            }
        }

        // 2-column grid of all 8 Main AI Feature Cards
        items(features.chunked(2)) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { feature ->
                    NexoraFeatureCard(
                        title = feature.title,
                        subtitle = feature.subtitle,
                        badge = feature.badge,
                        icon = featureIcon(feature),
                        accentColors = featureAccentColors(feature),
                        requiresExternalConfig = feature.requiresExternalConfig,
                        testTag = "feature_card_${feature.id}",
                        onClick = { onFeatureClick(feature) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

fun featureIcon(feature: AiFeature): ImageVector = when (feature) {
    AiFeature.ASSISTANT -> Icons.Default.AutoAwesome
    AiFeature.VOICE -> Icons.Default.GraphicEq
    AiFeature.SEARCH -> Icons.Default.TravelExplore
    AiFeature.PHOTO_STUDIO -> Icons.Default.PhotoCamera
    AiFeature.VIDEO_STUDIO -> Icons.Default.Videocam
    AiFeature.YOUTUBE_RESEARCH -> Icons.Default.PlayCircle
    AiFeature.AI_CREATOR -> Icons.Default.AutoFixHigh
    AiFeature.AI_TOOLS -> Icons.Default.Build
}

fun featureAccentColors(feature: AiFeature): List<Color> = when (feature) {
    AiFeature.ASSISTANT -> listOf(NexoraElectricBlue, NexoraPurple)
    AiFeature.VOICE -> listOf(NexoraCyanGlow, NexoraElectricBlue)
    AiFeature.SEARCH -> listOf(NexoraIndigo, NexoraCyanGlow)
    AiFeature.PHOTO_STUDIO -> listOf(NexoraPurple, NexoraMagentaAccent)
    AiFeature.VIDEO_STUDIO -> listOf(NexoraRoseError, NexoraPurple)
    AiFeature.YOUTUBE_RESEARCH -> listOf(Color(0xFFEF4444), NexoraVioletGlow)
    AiFeature.AI_CREATOR -> listOf(NexoraVioletGlow, NexoraElectricBlue)
    AiFeature.AI_TOOLS -> listOf(NexoraEmerald, NexoraElectricBlue)
}
