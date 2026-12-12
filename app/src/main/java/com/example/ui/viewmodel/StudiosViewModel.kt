package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiStreamState
import com.example.data.model.AppLanguage
import com.example.data.model.YouTubeResearchResult
import com.example.data.repository.NexoraAiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val STUDIO_VM_TAG = "StudiosVM"

sealed interface YouTubeUiState {
    data object Idle : YouTubeUiState
    data object Loading : YouTubeUiState
    data class Success(val result: YouTubeResearchResult) : YouTubeUiState
    data class Error(val message: String) : YouTubeUiState
}

sealed interface PhotoEditUiState {
    data object Idle : PhotoEditUiState
    data object Loading : PhotoEditUiState
    data class Success(val bitmap: Bitmap) : PhotoEditUiState
    data class Error(val message: String) : PhotoEditUiState
}

class StudiosViewModel(
    private val aiRepository: NexoraAiRepository
) : ViewModel() {

    private val _searchState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val searchState: StateFlow<AiStreamState> = _searchState.asStateFlow()

    private val _videoState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val videoState: StateFlow<AiStreamState> = _videoState.asStateFlow()

    private val _creatorState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val creatorState: StateFlow<AiStreamState> = _creatorState.asStateFlow()

    private val _toolsState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val toolsState: StateFlow<AiStreamState> = _toolsState.asStateFlow()

    private val _youtubeState = MutableStateFlow<YouTubeUiState>(YouTubeUiState.Idle)
    val youtubeState: StateFlow<YouTubeUiState> = _youtubeState.asStateFlow()

    private val _photoAnalysisState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val photoAnalysisState: StateFlow<AiStreamState> = _photoAnalysisState.asStateFlow()

    private val _photoEditState = MutableStateFlow<PhotoEditUiState>(PhotoEditUiState.Idle)
    val photoEditState: StateFlow<PhotoEditUiState> = _photoEditState.asStateFlow()

    fun runAiSearch(query: String, language: AppLanguage) {
        if (query.isBlank()) return
        launchStreaming(
            target = _searchState,
            directive = "You are Arman AI Search Assistant. Provide a thorough, structured research brief with Key Summary, Core Facts, Context, and Suggested Verification Queries. Be transparent if the user asks for breaking news or live real-time prices since an external live Web Search API is not yet connected.",
            input = query,
            language = language
        )
    }

    fun runVideoStudio(mode: String, prompt: String, duration: String, language: AppLanguage) {
        if (prompt.isBlank()) return
        launchStreaming(
            target = _videoState,
            directive = "You are Arman AI Video Director & Editor. Output a crisp, production-ready $mode for a $duration video. Include timestamps, visual framing, audio/music cues, and retention hooks.",
            input = prompt,
            language = language
        )
    }

    fun runAiCreator(format: String, tone: String, topic: String, language: AppLanguage) {
        if (topic.isBlank()) return
        launchStreaming(
            target = _creatorState,
            directive = "You are Arman AI Creative Copywriter. Create high-performing $format in a $tone tone. Format cleanly for immediate copy-paste.",
            input = topic,
            language = language
        )
    }

    fun runAiTool(toolName: String, inputText: String, language: AppLanguage) {
        if (inputText.isBlank()) return
        val directive = when (toolName) {
            "Hindi ↔ English" -> "Translate the user's text naturally between Hindi and English. If input is English, translate to natural Hindi (Devanagari) + Hinglish pronunciation. If input is Hindi/Hinglish, translate to polished English."
            "Summarizer" -> "Provide an executive summary with 3-5 bullet takeaways and 1 key action item."
            "Grammar & Polish" -> "Fix grammar, improve clarity and flow, and return the polished text followed by a brief list of key improvements."
            else -> "Act as a senior software & tech assistant. Explain, debug, or write clean, accurate solutions."
        }
        launchStreaming(
            target = _toolsState,
            directive = directive,
            input = inputText,
            language = language
        )
    }

    fun runYouTubeResearch(topic: String, language: AppLanguage) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _youtubeState.value = YouTubeUiState.Loading
            try {
                val result = aiRepository.generateYouTubeResearch(topic.trim(), language)
                _youtubeState.value = YouTubeUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(STUDIO_VM_TAG, "YouTube research timed out", e)
                _youtubeState.value = YouTubeUiState.Error("Research timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_VM_TAG, "YouTube research failed", e)
                _youtubeState.value = YouTubeUiState.Error(
                    e.localizedMessage ?: "Failed to generate YouTube research."
                )
            }
        }
    }

    fun analyzePhoto(bitmap: Bitmap, instruction: String, language: AppLanguage) {
        viewModelScope.launch {
            _photoAnalysisState.value = AiStreamState.Loading
            try {
                val result = aiRepository.analyzePhoto(
                    bitmap = bitmap,
                    instruction = instruction.ifBlank { "Describe this photo, suggest color/lighting edits, and write 3 social captions." },
                    language = language,
                    onChunk = { partial ->
                        _photoAnalysisState.value = AiStreamState.Streaming(partial)
                    }
                )
                if (result.isNotBlank()) {
                    _photoAnalysisState.value = AiStreamState.Success(result)
                } else {
                    _photoAnalysisState.value = AiStreamState.Error("No vision analysis was returned.")
                }
            } catch (e: TimeoutCancellationException) {
                _photoAnalysisState.value = AiStreamState.Error("Photo analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_VM_TAG, "Photo analysis failed", e)
                _photoAnalysisState.value = AiStreamState.Error(
                    e.localizedMessage ?: "Photo analysis failed."
                )
            }
        }
    }

    fun generateOrEditPhoto(prompt: String, sourceBitmap: Bitmap?) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _photoEditState.value = PhotoEditUiState.Loading
            try {
                val outputBitmap = aiRepository.generateOrEditImage(prompt.trim(), sourceBitmap)
                _photoEditState.value = PhotoEditUiState.Success(outputBitmap)
            } catch (e: TimeoutCancellationException) {
                _photoEditState.value = PhotoEditUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_VM_TAG, "AI image edit failed", e)
                _photoEditState.value = PhotoEditUiState.Error(
                    e.localizedMessage ?: "Image generation failed. Ensure Firebase Blaze billing is active."
                )
            }
        }
    }

    private fun launchStreaming(
        target: MutableStateFlow<AiStreamState>,
        directive: String,
        input: String,
        language: AppLanguage
    ) {
        viewModelScope.launch {
            target.value = AiStreamState.Loading
            try {
                val fullText = aiRepository.streamStudioPrompt(
                    studioDirective = directive,
                    userInput = input.trim(),
                    language = language,
                    onChunk = { partial ->
                        target.value = AiStreamState.Streaming(partial)
                    }
                )
                if (fullText.isNotBlank()) {
                    target.value = AiStreamState.Success(fullText)
                } else {
                    target.value = AiStreamState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(STUDIO_VM_TAG, "Studio stream timed out", e)
                target.value = AiStreamState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_VM_TAG, "Studio generation failed", e)
                target.value = AiStreamState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }
}
