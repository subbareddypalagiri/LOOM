package com.chevi.app.brain

import com.chevi.app.data.CheviSettings
import com.chevi.app.data.LlmProvider
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

sealed interface LlmStreamEvent {
    data class TextDelta(val text: String) : LlmStreamEvent
    data class ToolUse(val id: String, val name: String, val input: JSONObject) : LlmStreamEvent
    data class AssistantTurnComplete(val contentBlocks: JSONArray) : LlmStreamEvent
    data class Error(val kind: ErrorKind, val message: String) : LlmStreamEvent
}

enum class ErrorKind {
    NO_INTERNET,
    AUTH_OR_CONFIG,
    QUOTA_EXCEEDED,
    SERVER_ERROR,
    CANCELLED,
}

data class LlmRequestContext(
    val clientId: String,
    val dailyVoiceSeconds: Long,
    val dailyRequests: Int,
)

/**
 * Provider-agnostic streaming LLM interface so Claude, Gemini, or a backend proxy
 * can be swapped cleanly without touching service or UI code.
 */
interface LlmClient {
    fun streamTurn(
        messages: JSONArray,
        systemPrompt: String,
        tools: JSONArray,
        settings: CheviSettings,
        requestContext: LlmRequestContext,
    ): Flow<LlmStreamEvent>
}

class RoutingLlmClient(
    private val geminiClient: LlmClient = GeminiLlmClient(),
    private val groqClient: LlmClient = OpenAiCompatibleClient(),
    private val anthropicClient: LlmClient = AnthropicLlmClient(),
) : LlmClient {
    override fun streamTurn(
        messages: JSONArray,
        systemPrompt: String,
        tools: JSONArray,
        settings: CheviSettings,
        requestContext: LlmRequestContext,
    ): Flow<LlmStreamEvent> = when (settings.provider) {
        LlmProvider.GEMINI_DIRECT -> geminiClient.streamTurn(messages, systemPrompt, tools, settings, requestContext)
        LlmProvider.GROQ_DIRECT -> groqClient.streamTurn(messages, systemPrompt, tools, settings, requestContext)
        LlmProvider.PROXY, LlmProvider.ANTHROPIC_DIRECT ->
            anthropicClient.streamTurn(messages, systemPrompt, tools, settings, requestContext)
    }
}
