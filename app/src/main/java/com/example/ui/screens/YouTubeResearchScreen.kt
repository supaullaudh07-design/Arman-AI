package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.components.ExternalServiceNoticeBanner
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraPrimaryGradient
import com.example.ui.theme.NexoraPurple
import com.example.ui.viewmodel.StudiosViewModel
import com.example.ui.viewmodel.YouTubeUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeResearchScreen(
    language: AppLanguage,
    studiosViewModel: StudiosViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by studiosViewModel.youtubeState.collectAsStateWithLifecycle()
    var topic by rememberSaveable { mutableStateOf("") }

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
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("youtube_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column {
                Text(
                    text = "YouTube Research",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "IDEAS • HIGH-CTR TITLES • SEO DESCRIPTIONS • TAGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexoraCyanGlow
                )
            }
        }

        ExternalServiceNoticeBanner(
            title = "AI Strategy Live • Live YouTube Metrics Optional",
            description = "Trending ideas, CTR titles, SEO descriptions, and thumbnail briefs run live via Gemini AI. Real-time YouTube channel view counts require configuring the YouTube Data API v3 on a backend.",
            isLiveViaFirebase = true
        )

        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("Channel niche or video topic") },
            placeholder = { Text("e.g., AI Tools for Students in Hindi, Budget Tech Reviews 2026") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("youtube_topic_input")
        )

        Button(
            onClick = { studiosViewModel.runYouTubeResearch(topic, language) },
            enabled = topic.isNotBlank() && state !is YouTubeUiState.Loading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("youtube_research_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NexoraPrimaryGradient, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (state is YouTubeUiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = Color.White)
                        Text("Generate YouTube Research Brief", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        when (val current = state) {
            is YouTubeUiState.Idle -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Enter your niche above to receive structured video angles, 5 clickable titles, a ready-to-paste SEO description, keyword tags, and a thumbnail concept.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is YouTubeUiState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NexoraElectricBlue)
                        Text("Researching titles, SEO & thumbnail hooks…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            is YouTubeUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            is YouTubeUiState.Success -> {
                val res = current.result

                ResearchSectionCard(
                    title = "Topic Strategy",
                    onCopy = { copyToClipboard(context, res.topicSummary) }
                ) {
                    Text(text = res.topicSummary, style = MaterialTheme.typography.bodyLarge)
                }

                ResearchSectionCard(
                    title = "High-CTR Titles (Tap to copy)",
                    onCopy = { copyToClipboard(context, res.highCtrTitles.joinToString("\n")) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        res.highCtrTitles.forEachIndexed { idx, title ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { copyToClipboard(context, title) }
                            ) {
                                Text(
                                    text = "${idx + 1}. $title",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                ResearchSectionCard(
                    title = "Trending Video Angles",
                    onCopy = { copyToClipboard(context, res.trendingAngles.joinToString("\n• ", prefix = "• ")) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        res.trendingAngles.forEach { angle ->
                            Text(text = "• $angle", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                ResearchSectionCard(
                    title = "SEO Description",
                    onCopy = { copyToClipboard(context, res.seoDescription) }
                ) {
                    Text(text = res.seoDescription, style = MaterialTheme.typography.bodyMedium)
                }

                ResearchSectionCard(
                    title = "Thumbnail Concept",
                    onCopy = { copyToClipboard(context, res.thumbnailIdea) }
                ) {
                    Text(text = res.thumbnailIdea, style = MaterialTheme.typography.bodyMedium)
                }

                ResearchSectionCard(
                    title = "Keyword Tags",
                    onCopy = { copyToClipboard(context, res.tags.joinToString(", ")) }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        res.tags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = NexoraPurple.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, NexoraPurple.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexoraCyanGlow,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ResearchSectionCard(
    title: String,
    onCopy: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NexoraElectricBlue
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_text),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}
