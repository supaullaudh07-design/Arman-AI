package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiFeature
import com.example.ui.components.ExternalServiceNoticeBanner
import com.example.ui.components.NexoraFeatureCard
import com.example.ui.theme.NexoraCyanGlow

@Composable
fun StudiosHubScreen(
    onFeatureClick: (AiFeature) -> Unit
) {
    val studioFeatures = remember {
        listOf(
            AiFeature.VOICE,
            AiFeature.SEARCH,
            AiFeature.PHOTO_STUDIO,
            AiFeature.VIDEO_STUDIO,
            AiFeature.YOUTUBE_RESEARCH,
            AiFeature.AI_CREATOR,
            AiFeature.AI_TOOLS
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studios_hub_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AI Studios & Tools",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "POWERED BY FIREBASE AI LOGIC + APP CHECK",
                    style = MaterialTheme.typography.labelMedium,
                    color = NexoraCyanGlow
                )
            }
        }

        item {
            ExternalServiceNoticeBanner(
                title = "Secure Cloud AI Active",
                description = "Chat, Voice, Vision Photo Analysis, Video Direction, YouTube SEO, AI Creator, and AI Tools run live via Firebase AI Logic with no exposed client API keys. External optional services (Live Web Search API, Cloud Video Rendering, YouTube Data API) are clearly marked inside their respective studios.",
                isLiveViaFirebase = true
            )
        }

        items(studioFeatures.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        testTag = "studio_hub_${feature.id}",
                        onClick = { onFeatureClick(feature) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
