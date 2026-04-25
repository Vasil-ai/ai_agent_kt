package com.aiagent.llm

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LlmMessage(
    val role: String,
    val content: String,
)

@Serializable
data class LlmRequest(
    val model: String,
    val messages: List<LlmMessage>,
    val temperature: Double = 0.7,
    @SerialName("max_tokens")
    val maxTokens: Int = 2048,
    val stream: Boolean = false,
)

@Serializable
data class LlmChoice(
    val index: Int = 0,
    val message: LlmMessage,
    @SerialName("finish_reason")
    val finishReason: String? = null,
)

@Serializable
data class LlmUsage(
    @SerialName("prompt_tokens")
    val promptTokens: Int = 0,
    @SerialName("completion_tokens")
    val completionTokens: Int = 0,
    @SerialName("total_tokens")
    val totalTokens: Int = 0,
)

@Serializable
data class LlmResponse(
    val id: String? = null,
    val model: String? = null,
    val choices: List<LlmChoice> = emptyList(),
    val usage: LlmUsage? = null,
) {
    val firstChoiceContent: String
        get() = choices.firstOrNull()?.message?.content ?: ""
}
