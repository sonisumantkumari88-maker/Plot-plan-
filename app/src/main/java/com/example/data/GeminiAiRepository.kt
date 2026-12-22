package com.example.data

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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PlotPlanAI"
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

data class GeneratedBlockDraft(
    val title: String,
    val startTime: String,
    val endTime: String,
    val category: String,
    val energyTag: String,
    val notes: String
)

class GeminiAiRepository {
    private val scheduleSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-line encouraging strategy note"),
            "blocks" to Schema.array(
                description = "Realistic ordered daily time blocks with clear start and end times",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short actionable block title"),
                        "startTime" to Schema.string(description = "24h HH:mm start time"),
                        "endTime" to Schema.string(description = "24h HH:mm end time"),
                        "category" to Schema.enumeration(
                            values = listOf("FIXED", "STUDY", "DEEP_WORK", "BREAK", "HABIT", "WORKOUT"),
                            description = "Block type"
                        ),
                        "energyTag" to Schema.enumeration(
                            values = listOf("LOW", "MEDIUM", "HIGH"),
                            description = "Energy requirement"
                        ),
                        "notes" to Schema.string(description = "Brief practical focus cue")
                    ),
                    optionalProperties = listOf("notes")
                )
            )
        )
    )

    private fun scheduleConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scheduleSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are PlotPlan AI — an empathetic, zero-guilt adaptive student productivity coach. " +
                "Your motto is 'Plot It. Not Procrastinate.' " +
                "Build realistic time blocks with clear start and end times around fixed commitments, " +
                "prevent burnout, adapt workload to daily energy levels (LOW/MEDIUM/HIGH), and keep answers crisp and practical."
        )
    }

    private val primaryScheduleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = scheduleConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackScheduleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = scheduleConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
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
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateDailyPlot(
        fixedHours: String,
        dailyGoals: String,
        energy: EnergyLevel,
        currentTimeHhMm: String
    ): Pair<String, List<GeneratedBlockDraft>> {
        val prompt = buildString {
            appendLine("Create a realistic, anti-burnout daily schedule starting around $currentTimeHhMm (or 07:00 if it's late night) until 22:00.")
            appendLine("Current student energy level: ${energy.label} (${energy.subtitle}).")
            appendLine("Fixed commitments: ${fixedHours.ifBlank { "None specified — include a balanced school/college block if needed" }}")
            appendLine("Daily goals & tasks: ${dailyGoals.ifBlank { "Study session, revision, workout/walk, and evening review" }}")
            appendLine("Include 6 to 9 clear blocks including short breaks. Respect fixed hours strictly and spot open free spaces.")
        }

        val jsonText = runWithFallback(primaryScheduleModel, fallbackScheduleModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        return parseScheduleJson(jsonText)
    }

    suspend fun rescheduleRemaining(
        currentTimeHhMm: String,
        delayMinutes: Int,
        energy: EnergyLevel,
        incompleteBlocks: List<ScheduleBlock>
    ): Pair<String, List<GeneratedBlockDraft>> {
        val tasksList = incompleteBlocks.joinToString("\n") {
            "- ${it.startTime}-${it.endTime}: ${it.title} (${it.category})"
        }
        val prompt = buildString {
            appendLine("The student is running about $delayMinutes minutes behind schedule. Current time: $currentTimeHhMm.")
            appendLine("Energy level right now: ${energy.label}.")
            appendLine("Reschedule these remaining incomplete tasks smartly starting from $currentTimeHhMm without guilt or cramming:")
            appendLine(tasksList)
            appendLine("Trim low-priority length if needed and add at least one short breathing break so the day stays doable.")
        }

        val jsonText = runWithFallback(primaryScheduleModel, fallbackScheduleModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        return parseScheduleJson(jsonText)
    }

    suspend fun streamChatReply(
        history: List<AiChatMessage>,
        userMessage: String,
        activeTier: PlanTier,
        contextSummary: String,
        onDelta: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history.takeLast(10).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val enrichedPrompt = buildString {
            appendLine("[Active Tier: ${activeTier.label} | Today Context: $contextSummary]")
            append(userMessage)
        }
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun parseScheduleJson(rawJson: String): Pair<String, List<GeneratedBlockDraft>> {
        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty schedule. Please try again.")
        }
        val obj = JSONObject(rawJson)
        val summary = obj.optString("summary", "Schedule plotted around your real day.")
        val arr = obj.getJSONArray("blocks")
        val blocks = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                add(
                    GeneratedBlockDraft(
                        title = item.optString("title", "Focus Block"),
                        startTime = item.optString("startTime", "09:00"),
                        endTime = item.optString("endTime", "10:00"),
                        category = item.optString("category", "STUDY"),
                        energyTag = item.optString("energyTag", "MEDIUM"),
                        notes = item.optString("notes", "")
                    )
                )
            }
        }
        return summary to blocks
    }
}
