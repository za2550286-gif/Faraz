package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CommandActionType
import com.example.ai.CommandRouteResult
import com.example.ai.GeminiOrchestrator
import com.example.ai.MessageDraftResult
import com.example.ai.YouTubePlanResult
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.CorePilotDatabase
import com.example.data.local.LocalWorkspaceRepository
import com.example.data.local.MessageDraftEntity
import com.example.data.local.YouTubeBookmarkEntity
import com.example.device.DeviceControlManager
import com.example.device.DeviceTelemetry
import com.example.device.YouTubeIntentLauncher
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CorePilotViewModel"

object Routes {
    const val COMMAND = "command"
    const val MESSAGES = "messages"
    const val YOUTUBE = "youtube"
    const val ENGINEER = "engineer"
}

sealed interface CommandAiState {
    data object Idle : CommandAiState
    data object Loading : CommandAiState
    data class Executed(
        val summary: String,
        val actionType: CommandActionType,
        val targetRoute: String? = null
    ) : CommandAiState
    data class Error(val message: String) : CommandAiState
}

sealed interface MessageAiState {
    data object Idle : MessageAiState
    data object Loading : MessageAiState
    data class Success(val result: MessageDraftResult) : MessageAiState
    data class Error(val message: String) : MessageAiState
}

sealed interface YouTubeAiState {
    data object Idle : YouTubeAiState
    data object Loading : YouTubeAiState
    data class Success(val result: YouTubePlanResult) : YouTubeAiState
    data class Error(val message: String) : YouTubeAiState
}

class CorePilotViewModel(application: Application) : AndroidViewModel(application) {

    private val deviceManager = DeviceControlManager(application)
    private val orchestrator = GeminiOrchestrator()
    private val repository = LocalWorkspaceRepository(
        CorePilotDatabase.getInstance(application).corePilotDao()
    )

    private val _darkTheme = MutableStateFlow(true)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _telemetry = MutableStateFlow(deviceManager.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _windowBrightness = MutableStateFlow(-1f)
    val windowBrightness: StateFlow<Float> = _windowBrightness.asStateFlow()

    private val _commandPrompt = MutableStateFlow("")
    val commandPrompt: StateFlow<String> = _commandPrompt.asStateFlow()

    private val _commandAiState = MutableStateFlow<CommandAiState>(CommandAiState.Idle)
    val commandAiState: StateFlow<CommandAiState> = _commandAiState.asStateFlow()

    private val _pendingRoute = MutableStateFlow<String?>(null)
    val pendingRoute: StateFlow<String?> = _pendingRoute.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Messaging Studio State
    private val _messageRecipient = MutableStateFlow("")
    val messageRecipient: StateFlow<String> = _messageRecipient.asStateFlow()

    private val _messageTone = MutableStateFlow("Friendly")
    val messageTone: StateFlow<String> = _messageTone.asStateFlow()

    private val _messageIncoming = MutableStateFlow("")
    val messageIncoming: StateFlow<String> = _messageIncoming.asStateFlow()

    private val _messageContext = MutableStateFlow("")
    val messageContext: StateFlow<String> = _messageContext.asStateFlow()

    private val _messageBody = MutableStateFlow("")
    val messageBody: StateFlow<String> = _messageBody.asStateFlow()

    private val _messageAiState = MutableStateFlow<MessageAiState>(MessageAiState.Idle)
    val messageAiState: StateFlow<MessageAiState> = _messageAiState.asStateFlow()

    val savedDrafts: StateFlow<List<MessageDraftEntity>> = repository.messageDrafts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // YouTube Hub State
    private val _youtubeQuery = MutableStateFlow("")
    val youtubeQuery: StateFlow<String> = _youtubeQuery.asStateFlow()

    private val _youtubeAiState = MutableStateFlow<YouTubeAiState>(YouTubeAiState.Idle)
    val youtubeAiState: StateFlow<YouTubeAiState> = _youtubeAiState.asStateFlow()

    val savedBookmarks: StateFlow<List<YouTubeBookmarkEntity>> = repository.youtubeBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Engineer Lab State
    private val _selectedDomain = MutableStateFlow("Kotlin / Android")
    val selectedDomain: StateFlow<String> = _selectedDomain.asStateFlow()

    private val _engineerPrompt = MutableStateFlow("")
    val engineerPrompt: StateFlow<String> = _engineerPrompt.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isEngineerStreaming = MutableStateFlow(false)
    val isEngineerStreaming: StateFlow<Boolean> = _isEngineerStreaming.asStateFlow()

    private val _engineerError = MutableStateFlow<String?>(null)
    val engineerError: StateFlow<String?> = _engineerError.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedSnippets: StateFlow<List<CodeSnippetEntity>> = repository.codeSnippets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            deviceManager.torchState.collect { enabled ->
                _telemetry.update { it.copy(isTorchOn = enabled) }
            }
        }
    }

    fun toggleTheme() {
        _darkTheme.update { !it }
    }

    fun consumePendingRoute() {
        _pendingRoute.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun refreshTelemetry() {
        _telemetry.value = deviceManager.readTelemetry()
    }

    fun updateWindowBrightness(value: Float) {
        _windowBrightness.value = value
    }

    fun toggleTorch() {
        val next = !_telemetry.value.isTorchOn
        deviceManager.setTorch(next)
            .onSuccess { enabled ->
                _telemetry.update { it.copy(isTorchOn = enabled) }
                _statusBanner.value = if (enabled) "Flashlight turned ON" else "Flashlight turned OFF"
            }
            .onFailure { err ->
                _statusBanner.value = err.message ?: "Flashlight unavailable on this device"
            }
    }

    fun setMediaVolume(percent: Int) {
        val applied = deviceManager.setMediaVolumePercent(percent)
        _telemetry.update { it.copy(mediaVolumePercent = applied) }
    }

    fun setRingVolume(percent: Int) {
        val applied = deviceManager.setRingVolumePercent(percent)
        _telemetry.update { it.copy(ringVolumePercent = applied) }
    }

    fun setRingerMode(context: Context, mode: Int) {
        deviceManager.setRingerMode(mode)
            .onSuccess { updated ->
                _telemetry.update { it.copy(ringerMode = updated) }
            }
            .onFailure {
                _statusBanner.value = "Ringer policy requires Sound settings on this device"
                deviceManager.openVolumePanel(context)
            }
    }

    fun openWifiPanel(context: Context) {
        deviceManager.openWifiPanel(context)
    }

    fun openInternetPanel(context: Context) {
        deviceManager.openInternetPanel(context)
    }

    fun openBluetoothSettings(context: Context) {
        deviceManager.openBluetoothSettings(context)
    }

    fun openDisplaySettings(context: Context) {
        deviceManager.openDisplaySettings(context)
    }

    fun openBatterySettings(context: Context) {
        deviceManager.openBatterySettings(context)
    }

    fun openVolumePanel(context: Context) {
        deviceManager.openVolumePanel(context)
    }

    fun openDeveloperOptions(context: Context) {
        deviceManager.openDeveloperOptions(context)
    }

    fun updateCommandPrompt(value: String) {
        _commandPrompt.value = value
    }

    fun runGeminiCommand(context: Context, overridePrompt: String? = null) {
        val prompt = (overridePrompt ?: _commandPrompt.value).trim()
        if (prompt.isEmpty()) return
        if (overridePrompt != null) {
            _commandPrompt.value = prompt
        }

        viewModelScope.launch {
            _commandAiState.value = CommandAiState.Loading
            try {
                val result = orchestrator.routeCommand(prompt)
                applyCommandRoute(context, result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command routing timed out", e)
                _commandAiState.value = CommandAiState.Error(
                    "Gemini command timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command routing failed", e)
                _commandAiState.value = CommandAiState.Error(
                    e.localizedMessage ?: "Failed to process command."
                )
            }
        }
    }

    private fun applyCommandRoute(context: Context, result: CommandRouteResult) {
        var targetRoute: String? = null
        when (result.action) {
            CommandActionType.FLASHLIGHT_ON -> {
                deviceManager.setTorch(true)
                    .onSuccess { _telemetry.update { t -> t.copy(isTorchOn = true) } }
                    .onFailure { _statusBanner.value = it.message }
            }
            CommandActionType.FLASHLIGHT_OFF -> {
                deviceManager.setTorch(false)
                    .onSuccess { _telemetry.update { t -> t.copy(isTorchOn = false) } }
                    .onFailure { _statusBanner.value = it.message }
            }
            CommandActionType.OPEN_WIFI_PANEL -> deviceManager.openWifiPanel(context)
            CommandActionType.OPEN_INTERNET_PANEL -> deviceManager.openInternetPanel(context)
            CommandActionType.OPEN_BLUETOOTH_SETTINGS -> deviceManager.openBluetoothSettings(context)
            CommandActionType.OPEN_DISPLAY_SETTINGS -> deviceManager.openDisplaySettings(context)
            CommandActionType.OPEN_BATTERY_SETTINGS -> deviceManager.openBatterySettings(context)
            CommandActionType.OPEN_VOLUME_PANEL -> deviceManager.openVolumePanel(context)
            CommandActionType.OPEN_DEVELOPER_OPTIONS -> deviceManager.openDeveloperOptions(context)
            CommandActionType.SET_MEDIA_VOLUME -> {
                val pct = result.parameter.filter { it.isDigit() }.toIntOrNull() ?: 50
                setMediaVolume(pct)
            }
            CommandActionType.MUTE_RINGER -> {
                setRingerMode(context, android.media.AudioManager.RINGER_MODE_VIBRATE)
            }
            CommandActionType.DRAFT_MESSAGE -> {
                if (result.parameter.isNotBlank()) {
                    _messageRecipient.value = result.parameter
                }
                if (result.messageBody.isNotBlank()) {
                    _messageBody.value = result.messageBody
                }
                targetRoute = Routes.MESSAGES
                _pendingRoute.value = Routes.MESSAGES
            }
            CommandActionType.SEARCH_YOUTUBE -> {
                val query = result.parameter.ifBlank { _commandPrompt.value }
                _youtubeQuery.value = query
                targetRoute = Routes.YOUTUBE
                _pendingRoute.value = Routes.YOUTUBE
                planYouTubeSearch(query)
            }
            CommandActionType.ENGINEERING_QUERY -> {
                val query = result.parameter.ifBlank { _commandPrompt.value }
                targetRoute = Routes.ENGINEER
                _pendingRoute.value = Routes.ENGINEER
                sendEngineeringMessage(query)
            }
        }
        _commandAiState.value = CommandAiState.Executed(
            summary = result.summary,
            actionType = result.action,
            targetRoute = targetRoute
        )
        refreshTelemetry()
    }

    // Messaging Studio Actions
    fun updateMessageRecipient(value: String) { _messageRecipient.value = value }
    fun updateMessageTone(value: String) { _messageTone.value = value }
    fun updateMessageIncoming(value: String) { _messageIncoming.value = value }
    fun updateMessageContext(value: String) { _messageContext.value = value }
    fun updateMessageBody(value: String) { _messageBody.value = value }

    fun generateMessageDraft() {
        val contextText = _messageContext.value.trim()
        val incomingText = _messageIncoming.value.trim()
        if (contextText.isEmpty() && incomingText.isEmpty()) {
            _messageAiState.value = MessageAiState.Error("Enter an intent or paste an incoming message.")
            return
        }
        viewModelScope.launch {
            _messageAiState.value = MessageAiState.Loading
            try {
                val result = orchestrator.generateMessageDrafts(
                    recipient = _messageRecipient.value,
                    contextPrompt = contextText,
                    incomingMessage = incomingText,
                    tone = _messageTone.value
                )
                if (result.primaryDraft.isNotBlank()) {
                    _messageBody.value = result.primaryDraft
                }
                _messageAiState.value = MessageAiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Message draft generation timed out", e)
                _messageAiState.value = MessageAiState.Error("Draft generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Message draft generation failed", e)
                _messageAiState.value = MessageAiState.Error(
                    e.localizedMessage ?: "Failed to generate draft."
                )
            }
        }
    }

    fun saveCurrentDraft(channel: String = "SMS") {
        val body = _messageBody.value.trim()
        if (body.isEmpty()) return
        viewModelScope.launch {
            repository.saveMessageDraft(
                MessageDraftEntity(
                    recipient = _messageRecipient.value.trim(),
                    tone = _messageTone.value,
                    body = body,
                    channel = channel
                )
            )
            _statusBanner.value = "Draft saved locally"
        }
    }

    fun loadDraft(draft: MessageDraftEntity) {
        _messageRecipient.value = draft.recipient
        _messageTone.value = draft.tone
        _messageBody.value = draft.body
    }

    fun deleteDraft(id: Long) {
        viewModelScope.launch {
            repository.deleteMessageDraft(id)
        }
    }

    // YouTube Hub Actions
    fun updateYouTubeQuery(value: String) {
        _youtubeQuery.value = value
    }

    fun planYouTubeSearch(overrideTopic: String? = null) {
        val raw = (overrideTopic ?: _youtubeQuery.value).trim()
        if (raw.isEmpty()) return
        if (overrideTopic != null) _youtubeQuery.value = raw

        val topicForAi = if (YouTubeIntentLauncher.extractVideoId(raw) != null) {
            "Video link $raw — suggest related study queries and key engineering topics"
        } else {
            raw
        }

        viewModelScope.launch {
            _youtubeAiState.value = YouTubeAiState.Loading
            try {
                val result = orchestrator.architectYouTubeSearch(topicForAi)
                _youtubeAiState.value = YouTubeAiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "YouTube topic planning timed out", e)
                _youtubeAiState.value = YouTubeAiState.Error("YouTube topic planning timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "YouTube topic planning failed", e)
                _youtubeAiState.value = YouTubeAiState.Error(
                    e.localizedMessage ?: "Failed to plan YouTube topics."
                )
            }
        }
    }

    fun saveYouTubeBookmark(title: String, queryOrUrl: String, category: String) {
        val isDirect = YouTubeIntentLauncher.extractVideoId(queryOrUrl) != null ||
            queryOrUrl.startsWith("http")
        viewModelScope.launch {
            repository.saveYouTubeBookmark(
                YouTubeBookmarkEntity(
                    title = title,
                    queryOrUrl = queryOrUrl,
                    isDirectVideo = isDirect,
                    category = category
                )
            )
            _statusBanner.value = "Saved to YouTube bookmarks"
        }
    }

    fun deleteYouTubeBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteYouTubeBookmark(id)
        }
    }

    // Engineer Lab Actions
    fun selectDomain(domain: String) {
        _selectedDomain.value = domain
    }

    fun updateEngineerPrompt(value: String) {
        _engineerPrompt.value = value
    }

    fun sendEngineeringMessage(overridePrompt: String? = null) {
        val prompt = (overridePrompt ?: _engineerPrompt.value).trim()
        if (prompt.isEmpty() || _isEngineerStreaming.value) return
        if (overridePrompt == null) {
            _engineerPrompt.value = ""
        }
        val activeDomain = _selectedDomain.value

        viewModelScope.launch {
            _engineerError.value = null
            _isEngineerStreaming.value = true
            _streamingReply.value = ""

            val priorMessages = chatMessages.value.takeLast(14).map { msg ->
                content(msg.role) { text(msg.content) }
            }

            repository.addChatMessage(
                ChatMessageEntity(
                    role = "user",
                    content = prompt,
                    domain = activeDomain
                )
            )

            try {
                var finalText = ""
                orchestrator.streamEngineeringChat(
                    history = priorMessages,
                    domain = activeDomain,
                    userPrompt = prompt
                ).collect { accumulated ->
                    finalText = accumulated
                    _streamingReply.value = accumulated
                }

                if (finalText.isNotBlank()) {
                    repository.addChatMessage(
                        ChatMessageEntity(
                            role = "model",
                            content = finalText,
                            domain = activeDomain
                        )
                    )
                } else {
                    _engineerError.value = "Gemini returned an empty response."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Engineering chat timed out", e)
                _engineerError.value = "Response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Engineering chat failed", e)
                _engineerError.value = e.localizedMessage ?: "Engineering query failed."
            } finally {
                _streamingReply.value = null
                _isEngineerStreaming.value = false
            }
        }
    }

    fun clearEngineeringChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _engineerError.value = null
        }
    }

    fun saveCodeSnippet(title: String, language: String, code: String, notes: String = "") {
        if (code.isBlank()) return
        viewModelScope.launch {
            repository.saveCodeSnippet(
                CodeSnippetEntity(
                    title = title.ifBlank { "$language Snippet" },
                    language = language.ifBlank { "code" },
                    code = code.trim(),
                    notes = notes
                )
            )
            _statusBanner.value = "Snippet saved to Engineer Vault"
        }
    }

    fun deleteCodeSnippet(id: Long) {
        viewModelScope.launch {
            repository.deleteCodeSnippet(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        deviceManager.release()
    }
}
