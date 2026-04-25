package com.aiagent.llm

import com.aiagent.config.LlmProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.springframework.stereotype.Component

private val log = KotlinLogging.logger {}

@Component
class LlmClient(
    private val httpClient: HttpClient,
    private val llmProperties: LlmProperties,
) {

    /**
     * Отправляет список сообщений в LLM и возвращает текст ответа.
     */
    suspend fun chat(messages: List<LlmMessage>): String {
        val request = LlmRequest(
            model = llmProperties.model,
            messages = messages,
            temperature = llmProperties.temperature,
            maxTokens = llmProperties.maxTokens,
        )

        log.debug { "Sending ${messages.size} messages to LLM at ${llmProperties.baseUrl}" }

        val response: LlmResponse = try {
            httpClient.post {
                url("${llmProperties.baseUrl}/v1/chat/completions")
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
        } catch (e: Exception) {
            log.error(e) { "Failed to call LLM at ${llmProperties.baseUrl}" }
            throw IllegalStateException("LLM service unavailable: ${e.message}", e)
        }

        val content = response.firstChoiceContent
        log.debug {
            val finish = response.choices.firstOrNull()?.finishReason ?: "none"
            "LLM response: ${content.length} chars, finish_reason=$finish"
        }
        return content
    }
}
