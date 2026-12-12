package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val label: String, val nativeLabel: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    BILINGUAL("bilingual", "Bilingual", "EN + हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BILINGUAL
    }
}

enum class DarkModeStyle(val code: String, val label: String) {
    OBSIDIAN("obsidian", "Obsidian Blue-Black"),
    AMOLED("amoled", "Pure AMOLED Black");

    companion object {
        fun fromCode(code: String?): DarkModeStyle =
            entries.firstOrNull { it.code == code } ?: OBSIDIAN
    }
}

enum class AiFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val requiresExternalConfig: Boolean = false
) {
    ASSISTANT(
        id = "assistant",
        title = "AI Assistant",
        subtitle = "Smart answers in Hindi & English",
        badge = "Live AI"
    ),
    VOICE(
        id = "voice",
        title = "Voice Assistant",
        subtitle = "Speak naturally & hear replies",
        badge = "Voice + TTS"
    ),
    SEARCH(
        id = "search",
        title = "AI Search",
        subtitle = "Deep research & web API status",
        badge = "Web API Optional",
        requiresExternalConfig = true
    ),
    PHOTO_STUDIO(
        id = "photo",
        title = "Photo Studio",
        subtitle = "Upload, analyze & AI edit photos",
        badge = "Vision + Edit"
    ),
    VIDEO_STUDIO(
        id = "video",
        title = "Video Studio",
        subtitle = "Scripts, shot lists & edit plans",
        badge = "Studio AI"
    ),
    YOUTUBE_RESEARCH(
        id = "youtube",
        title = "YouTube Research",
        subtitle = "Trending ideas, titles & SEO",
        badge = "Creator SEO"
    ),
    AI_CREATOR(
        id = "creator",
        title = "AI Creator",
        subtitle = "Captions, scripts & viral tags",
        badge = "Content Suite"
    ),
    AI_TOOLS(
        id = "tools",
        title = "AI Tools",
        subtitle = "Translate, summarize & polish",
        badge = "Toolkit"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = AppLanguage.BILINGUAL.code,
    val darkModeStyle: String = DarkModeStyle.OBSIDIAN.code,
    val voiceAutoSpeak: Boolean = true,
    val accountStatus: String = "active",
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val title: String = "New Conversation",
    val featureMode: String = "assistant",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val sender: String = "user",
    val content: String = "",
    val language: String = AppLanguage.BILINGUAL.code,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppBrandingConfig(
    @DocumentId val id: String = "",
    val appName: String = "Arman AI",
    val tagline: String = "One AI. Every Task.",
    val welcomeMessage: String = "Hello! How can I help you today?",
    val ownerName: String = "Arman Founder",
    val ownerTitle: String = "App Owner & Administrator",
    val ownerBio: String = "Building Arman AI — One AI. Every Task.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class YouTubeResearchResult(
    val topicSummary: String,
    val trendingAngles: List<String>,
    val highCtrTitles: List<String>,
    val seoDescription: String,
    val tags: List<String>,
    val thumbnailIdea: String
)

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}
