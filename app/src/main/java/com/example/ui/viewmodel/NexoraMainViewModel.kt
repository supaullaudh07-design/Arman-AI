package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.DarkModeStyle
import com.example.data.model.DataUiState
import com.example.data.model.UserProfile
import com.example.data.repository.NexoraAiRepository
import com.example.data.repository.NexoraFirestoreRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val MAIN_VM_TAG = "NexoraMainVM"
private const val STOP_TIMEOUT_MS = 5000L

data class ActiveChatUiState(
    val activeChatId: String? = null,
    val streamingReply: String? = null,
    val sending: Boolean = false,
    val errorMessage: String? = null,
    val lastCompletedAssistantText: String? = null,
    val lastCompletedMessageToken: Long = 0L
)

@OptIn(ExperimentalCoroutinesApi::class)
class NexoraMainViewModel(
    private val firestoreRepository: NexoraFirestoreRepository,
    private val aiRepository: NexoraAiRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminBannerMessage = MutableStateFlow<String?>(null)
    val adminBannerMessage: StateFlow<String?> = _adminBannerMessage.asStateFlow()

    private val _chatUiState = MutableStateFlow(ActiveChatUiState())
    val chatUiState: StateFlow<ActiveChatUiState> = _chatUiState.asStateFlow()

    private val _activeChatIdFlow = MutableStateFlow<String?>(null)

    val userProfile: StateFlow<DataUiState<UserProfile?>> =
        firestoreRepository.observeUserProfile(currentUserId)
            .map<UserProfile?, DataUiState<UserProfile?>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(MAIN_VM_TAG, "Error observing profile", root)
                emit(DataUiState.Error(root.localizedMessage ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val appBranding: StateFlow<AppBrandingConfig> =
        firestoreRepository.observeAppBranding()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(MAIN_VM_TAG, "Error observing branding", firestoreError ?: error)
                emit(AppBrandingConfig())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppBrandingConfig())

    val chatSessions: StateFlow<DataUiState<List<ChatSession>>> =
        firestoreRepository.observeChatSessions(currentUserId)
            .map<List<ChatSession>, DataUiState<List<ChatSession>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(MAIN_VM_TAG, "Error observing chat sessions", root)
                emit(DataUiState.Error(root.localizedMessage ?: "Failed to load chat history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val activeChatMessages: StateFlow<List<ChatMessage>> =
        _activeChatIdFlow
            .flatMapLatest { chatId ->
                if (chatId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    firestoreRepository.observeChatMessages(currentUserId, chatId)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            Log.w(MAIN_VM_TAG, "Error observing messages", firestoreError ?: error)
                            emit(emptyList())
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminUsers: StateFlow<DataUiState<List<UserProfile>>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) {
                    flowOf(DataUiState.Success(emptyList()))
                } else {
                    firestoreRepository.observeAllUsersForAdmin()
                        .map<List<UserProfile>, DataUiState<List<UserProfile>>> { DataUiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            emit(DataUiState.Error(root.localizedMessage ?: "Failed to load users"))
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    init {
        viewModelScope.launch {
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null && currentUser.uid == currentUserId) {
                firestoreRepository.ensureUserProfile(currentUser)
                _isAdmin.value = firestoreRepository.checkIsAdmin(currentUser)
            }
        }
    }

    fun selectChat(chatId: String?) {
        _activeChatIdFlow.value = chatId
        _chatUiState.value = _chatUiState.value.copy(
            activeChatId = chatId,
            errorMessage = null
        )
    }

    fun startNewChat() {
        _activeChatIdFlow.value = null
        _chatUiState.value = ActiveChatUiState()
    }

    fun clearChatError() {
        _chatUiState.value = _chatUiState.value.copy(errorMessage = null)
    }

    fun sendChatMessage(
        prompt: String,
        featureMode: String = "assistant",
        voiceFriendly: Boolean = false
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() || _chatUiState.value.sending) return

        val profileData = (userProfile.value as? DataUiState.Success)?.data
        val language = AppLanguage.fromCode(profileData?.preferredLanguage)

        viewModelScope.launch {
            _chatUiState.value = _chatUiState.value.copy(
                sending = true,
                streamingReply = "",
                errorMessage = null
            )

            try {
                val existingHistory = activeChatMessages.value
                var chatId = _activeChatIdFlow.value
                if (chatId.isNullOrBlank()) {
                    val created = firestoreRepository.createChatSession(
                        userId = currentUserId,
                        title = cleanPrompt.take(48),
                        featureMode = featureMode,
                        initialPreview = cleanPrompt
                    )
                    chatId = created.getOrThrow()
                    _activeChatIdFlow.value = chatId
                    _chatUiState.value = _chatUiState.value.copy(activeChatId = chatId)
                }

                firestoreRepository.appendMessage(
                    userId = currentUserId,
                    chatId = chatId,
                    sender = "user",
                    content = cleanPrompt,
                    language = language
                ).getOrThrow()

                val reply = aiRepository.streamChatReply(
                    historyMessages = existingHistory,
                    userPrompt = cleanPrompt,
                    language = language,
                    voiceFriendly = voiceFriendly,
                    onChunk = { accumulated ->
                        _chatUiState.value = _chatUiState.value.copy(streamingReply = accumulated)
                    }
                )

                if (reply.isNotBlank()) {
                    firestoreRepository.appendMessage(
                        userId = currentUserId,
                        chatId = chatId,
                        sender = "assistant",
                        content = reply,
                        language = language
                    )
                    _chatUiState.value = _chatUiState.value.copy(
                        sending = false,
                        streamingReply = null,
                        lastCompletedAssistantText = reply,
                        lastCompletedMessageToken = System.currentTimeMillis()
                    )
                } else {
                    _chatUiState.value = _chatUiState.value.copy(
                        sending = false,
                        streamingReply = null,
                        errorMessage = "Arman AI returned an empty response. Please try again."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(MAIN_VM_TAG, "AI chat timed out", e)
                _chatUiState.value = _chatUiState.value.copy(
                    sending = false,
                    streamingReply = null,
                    errorMessage = "Response timed out. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(MAIN_VM_TAG, "AI chat failed", e)
                _chatUiState.value = _chatUiState.value.copy(
                    sending = false,
                    streamingReply = null,
                    errorMessage = e.localizedMessage ?: "Failed to generate AI response."
                )
            }
        }
    }

    fun deleteChatSession(chatId: String) {
        viewModelScope.launch {
            val result = firestoreRepository.deleteChatSession(currentUserId, chatId)
            if (result.isSuccess && _activeChatIdFlow.value == chatId) {
                startNewChat()
            }
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(
                userId = currentUserId,
                preferredLanguage = language
            )
        }
    }

    fun updateDarkModeStyle(style: DarkModeStyle) {
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(
                userId = currentUserId,
                darkModeStyle = style
            )
        }
    }

    fun updateVoiceAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(
                userId = currentUserId,
                voiceAutoSpeak = enabled
            )
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(
                userId = currentUserId,
                displayName = name
            )
        }
    }

    fun saveAdminBranding(
        appName: String,
        tagline: String,
        welcomeMessage: String,
        ownerName: String,
        ownerTitle: String,
        ownerBio: String
    ) {
        viewModelScope.launch {
            val result = firestoreRepository.saveAppBranding(
                appName = appName,
                tagline = tagline,
                welcomeMessage = welcomeMessage,
                ownerName = ownerName,
                ownerTitle = ownerTitle,
                ownerBio = ownerBio
            )
            _adminBannerMessage.value = if (result.isSuccess) {
                "Branding & owner profile saved to Firestore."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Unable to save branding settings."
            }
        }
    }

    fun toggleUserStatusByAdmin(targetUser: UserProfile) {
        viewModelScope.launch {
            val nextStatus = if (targetUser.accountStatus == "active") "suspended" else "active"
            val result = firestoreRepository.updateUserByAdmin(
                targetUserId = targetUser.userId,
                accountStatus = nextStatus,
                role = targetUser.role
            )
            _adminBannerMessage.value = if (result.isSuccess) {
                "Updated ${targetUser.displayName} status to $nextStatus."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update user status."
            }
        }
    }

    fun clearAdminBanner() {
        _adminBannerMessage.value = null
    }
}
