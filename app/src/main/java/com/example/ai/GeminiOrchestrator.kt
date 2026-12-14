package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiOrchestrator"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

enum class CommandActionType {
    FLASHLIGHT_ON,
    FLASHLIGHT_OFF,
    OPEN_WIFI_PANEL,
    OPEN_INTERNET_PANEL,
    OPEN_BLUETOOTH_SETTINGS,
    OPEN_DISPLAY_SETTINGS,
    OPEN_BATTERY_SETTINGS,
    OPEN_VOLUME_PANEL,
    OPEN_DEVELOPER_OPTIONS,
    SET_MEDIA_VOLUME,
    MUTE_RINGER,
    DRAFT_MESSAGE,
    SEARCH_YOUTUBE,
    ENGINEERING_QUERY;

    companion object {
        fun fromRaw(raw: String): CommandActionType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: ENGINEERING_QUERY
    }
}

data class CommandRouteResult(
    val action: CommandActionType,
    val summary: String,
    val parameter: String,
    val messageBody: String
)

data class MessageDraftResult(
    val primaryDraft: String,
    val quickReplies: List<String>,
    val subjectHint: String
)

data class YouTubeQuerySuggestion(
    val title: String,
    val searchQuery: String,
    val categoryTag: String
)

data class YouTubePlanResult(
    val studySummary: String,
    val suggestions: List<YouTubeQuerySuggestion>,
    val keyConcepts: List<String>
)

class GeminiOrchestrator {

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = CommandActionType.entries.map { it.name },
                description = "The action category matching the user's intent"
            ),
            "summary" to Schema.string(
                description = "Short, clear confirmation or action summary for the user"
            ),
            "parameter" to Schema.string(
                description = "Target value: volume percentage 0-100, recipient name/phone, YouTube search query, or coding topic"
            ),
            "messageBody" to Schema.string(
                description = "Polished SMS or chat message text if action is DRAFT_MESSAGE, otherwise empty string"
            )
        ),
        optionalProperties = listOf("messageBody")
    )

    private val messageSchema = Schema.obj(
        properties = mapOf(
            "primaryDraft" to Schema.string(
                description = "Ready-to-send message matching the requested tone and recipient"
            ),
            "quickReplies" to Schema.array(
                items = Schema.string(),
                description = "3 concise alternative replies or variations"
            ),
            "subjectHint" to Schema.string(
                description = "Short 3-5 word summary of the message intent"
            )
        )
    )

    private val youtubeSchema = Schema.obj(
        properties = mapOf(
            "studySummary" to Schema.string(
                description = "Helpful overview of what to look for and learn on this topic"
            ),
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Human-friendly card title"),
                        "searchQuery" to Schema.string(description = "Optimized YouTube search query"),
                        "categoryTag" to Schema.string(description = "Short tag like Crash Course, Deep Dive, Lab, or Playlist")
                    )
                ),
                description = "3 to 4 curated YouTube search queries"
            ),
            "keyConcepts" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 key takeaways or technical checkpoints to watch for"
            )
        )
    )

    private val commandSystemInstruction = content {
        text(
            "You are CorePilot, an Android 11 command assistant optimized for Oppo A5 2020. " +
                "Classify the user's prompt into one action. Use FLASHLIGHT_ON/OFF for torch requests, " +
                "OPEN_WIFI_PANEL, OPEN_INTERNET_PANEL, OPEN_BLUETOOTH_SETTINGS, OPEN_DISPLAY_SETTINGS, " +
                "OPEN_BATTERY_SETTINGS, OPEN_VOLUME_PANEL, OPEN_DEVELOPER_OPTIONS, SET_MEDIA_VOLUME " +
                "(parameter = integer 0..100), MUTE_RINGER, DRAFT_MESSAGE (parameter = recipient, " +
                "messageBody = drafted text), SEARCH_YOUTUBE (parameter = search query), or " +
                "ENGINEERING_QUERY (parameter = the full coding/engineering question)."
        )
    }

    private fun buildJsonConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCommandModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(commandSchema, ThinkingLevel.LOW),
            systemInstruction = commandSystemInstruction
        )
    }

    private val fallbackCommandModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(commandSchema, ThinkingLevel.MINIMAL),
            systemInstruction = commandSystemInstruction
        )
    }

    private val primaryMessageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(messageSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackMessageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(messageSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryYouTubeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(youtubeSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackYouTubeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(youtubeSchema, ThinkingLevel.MINIMAL)
        )
    }

    private fun createEngineeringModel(
        modelName: String,
        level: ThinkingLevel,
        domain: String
    ): GenerativeModel {
        val sys = content {
            text(
                "You are CorePilot Engineer, an expert coding and systems engineering assistant " +
                    "focused on $domain. Provide accurate, runnable, concise solutions. " +
                    "When writing code, always wrap code in fenced markdown blocks (e.g. ```kotlin). " +
                    "Keep Android 11 (API 30, Oppo A5 2020 Snapdragon 665) constraints in mind when relevant."
            )
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sys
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun routeCommand(prompt: String): CommandRouteResult {
        val jsonText = runWithFallback(primaryCommandModel, fallbackCommandModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty command response.")
        }
        val json = JSONObject(jsonText)
        return CommandRouteResult(
            action = CommandActionType.fromRaw(json.optString("action", "ENGINEERING_QUERY")),
            summary = json.optString("summary", "Command ready."),
            parameter = json.optString("parameter", ""),
            messageBody = json.optString("messageBody", "")
        )
    }

    suspend fun generateMessageDrafts(
        recipient: String,
        contextPrompt: String,
        incomingMessage: String,
        tone: String
    ): MessageDraftResult {
        val prompt = buildString {
            appendLine("Draft a message and 3 quick replies.")
            if (recipient.isNotBlank()) appendLine("Recipient: $recipient")
            appendLine("Requested tone: $tone")
            if (incomingMessage.isNotBlank()) {
                appendLine("Incoming message to reply to: \"$incomingMessage\"")
            }
            if (contextPrompt.isNotBlank()) {
                appendLine("User intent / instructions: $contextPrompt")
            }
        }
        val jsonText = runWithFallback(primaryMessageModel, fallbackMessageModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty message draft.")
        }
        val json = JSONObject(jsonText)
        val repliesArray = json.optJSONArray("quickReplies")
        val replies = buildList {
            if (repliesArray != null) {
                for (i in 0 until repliesArray.length()) {
                    val item = repliesArray.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        return MessageDraftResult(
            primaryDraft = json.optString("primaryDraft", ""),
            quickReplies = replies,
            subjectHint = json.optString("subjectHint", "Message Draft")
        )
    }

    suspend fun architectYouTubeSearch(topic: String): YouTubePlanResult {
        val prompt = "Create an optimized YouTube discovery plan for: $topic"
        val jsonText = runWithFallback(primaryYouTubeModel, fallbackYouTubeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty YouTube plan.")
        }
        val json = JSONObject(jsonText)
        val suggestionsJson = json.optJSONArray("suggestions")
        val suggestions = buildList {
            if (suggestionsJson != null) {
                for (i in 0 until suggestionsJson.length()) {
                    val obj = suggestionsJson.optJSONObject(i) ?: continue
                    val q = obj.optString("searchQuery")
                    if (q.isNotBlank()) {
                        add(
                            YouTubeQuerySuggestion(
                                title = obj.optString("title", q),
                                searchQuery = q,
                                categoryTag = obj.optString("categoryTag", "Video")
                            )
                        )
                    }
                }
            }
        }
        val conceptsJson = json.optJSONArray("keyConcepts")
        val concepts = buildList {
            if (conceptsJson != null) {
                for (i in 0 until conceptsJson.length()) {
                    val item = conceptsJson.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        return YouTubePlanResult(
            studySummary = json.optString("studySummary", ""),
            suggestions = suggestions,
            keyConcepts = concepts
        )
    }

    fun streamEngineeringChat(
        history: List<Content>,
        domain: String,
        userPrompt: String
    ): Flow<String> = flow {
        val primary by lazy { createEngineeringModel(PRIMARY_MODEL, ThinkingLevel.LOW, domain) }
        val fallback by lazy { createEngineeringModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, domain) }

        var emittedAny = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
                if (!emittedAny) {
                    throw IllegalStateException("Primary stream produced no text.")
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAny) throw e
            Log.w(TAG, "Primary engineering stream timed out; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny || !isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary engineering stream hit transient failure; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }
    }
}
