package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.YouTubeResearchResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "NexoraAiRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class NexoraAiRepository {

    private fun createGeneralModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun languageInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> "Respond clearly and naturally in English."
        AppLanguage.HINDI -> "Respond clearly and naturally in Hindi (Devanagari script), keeping technical terms understandable."
        AppLanguage.BILINGUAL -> "Respond in the same language the user writes in (Hindi, Hinglish, or English). You are fluent in both Hindi and English."
    }

    private val primaryChatModel by lazy {
        createGeneralModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemPrompt = "You are Arman AI ('One AI. Every Task.'), a sharp, helpful, premium AI super assistant. Give accurate, well-structured, concise, and practical answers. Never fabricate real-time web browsing results if you do not have live internet search data."
        )
    }

    private val fallbackChatModel by lazy {
        createGeneralModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = "You are Arman AI ('One AI. Every Task.'), a sharp, helpful, premium AI super assistant. Give accurate, well-structured, concise, and practical answers. Never fabricate real-time web browsing results if you do not have live internet search data."
        )
    }

    private val youtubeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "topicSummary" to Schema.string(description = "Brief 2-sentence strategic overview of the niche/topic"),
                "trendingAngles" to Schema.array(
                    items = Schema.string(),
                    description = "4 to 5 compelling, current video angle ideas"
                ),
                "highCtrTitles" to Schema.array(
                    items = Schema.string(),
                    description = "5 catchy, high click-through-rate YouTube titles"
                ),
                "seoDescription" to Schema.string(description = "SEO-optimized YouTube video description with hook and CTA"),
                "tags" to Schema.array(
                    items = Schema.string(),
                    description = "8 to 12 searchable YouTube keyword tags"
                ),
                "thumbnailIdea" to Schema.string(description = "High-contrast visual thumbnail concept with short overlay text")
            )
        )
    }

    private fun youtubeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = youtubeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryYouTubeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = youtubeConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackYouTubeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = youtubeConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        voiceFriendly: Boolean = false,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = historyMessages.takeLast(14).map { msg ->
            val role = if (msg.sender == "assistant") "model" else "user"
            content(role) { text(msg.content) }
        }

        val decoratedPrompt = buildString {
            append(languageInstruction(language))
            if (voiceFriendly) {
                append(" Keep the response conversational, natural, and concise so it sounds great when spoken aloud.")
            }
            append("\n\nUser: ")
            append(userPrompt)
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(decoratedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamStudioPrompt(
        studioDirective: String,
        userInput: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = buildString {
            append(studioDirective)
            append("\n")
            append(languageInstruction(language))
            append("\n\nRequest:\n")
            append(userInput)
        }

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateYouTubeResearch(
        topic: String,
        language: AppLanguage
    ): YouTubeResearchResult {
        val prompt = buildString {
            append("Act as a top YouTube growth strategist and SEO researcher. ")
            append(languageInstruction(language))
            append(" Create a structured YouTube research brief for the topic: \"$topic\".")
        }

        val jsonString = runWithFallback(
            primary = primaryYouTubeModel,
            fallback = fallbackYouTubeModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        require(jsonString.isNotBlank()) { "Model returned an empty research response." }
        val json = JSONObject(jsonString)

        fun readStringList(key: String): List<String> {
            val array = json.optJSONArray(key) ?: return emptyList()
            return (0 until array.length()).mapNotNull { idx ->
                array.optString(idx).takeIf { it.isNotBlank() }
            }
        }

        return YouTubeResearchResult(
            topicSummary = json.optString("topicSummary"),
            trendingAngles = readStringList("trendingAngles"),
            highCtrTitles = readStringList("highCtrTitles"),
            seoDescription = json.optString("seoDescription"),
            tags = readStringList("tags"),
            thumbnailIdea = json.optString("thumbnailIdea")
        )
    }

    suspend fun analyzePhoto(
        bitmap: Bitmap,
        instruction: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val multimodalPrompt = content {
            image(bitmap)
            text(
                "${languageInstruction(language)} Analyze this photo carefully and respond to: $instruction"
            )
        }

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(multimodalPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        sourceBitmap: Bitmap? = null
    ): Bitmap {
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (sourceBitmap != null) {
                imageModel.generateContent(
                    content {
                        image(sourceBitmap)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            imagePart?.image ?: error(
                "No edited image was returned by the model. Note: Gemini image generation requires the Firebase Blaze plan."
            )
        }
    }
}
