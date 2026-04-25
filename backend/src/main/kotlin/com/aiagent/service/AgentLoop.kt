package com.aiagent.service

import com.aiagent.config.LlmProperties
import com.aiagent.llm.LlmClient
import com.aiagent.llm.LlmMessage
import com.aiagent.tools.ToolRegistry
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Component
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val log = KotlinLogging.logger {}

/**
 * Sealed interface, описывающий результат разбора ответа LLM.
 * Один из трёх вариантов: финальный ответ / вызов инструмента / непонятное.
 */
sealed interface ParsedLlmResponse {
    data class FinalAnswer(val text: String) : ParsedLlmResponse
    data class ToolInvocation(val toolName: String, val paramsJson: String) : ParsedLlmResponse
    data class Unrecognized(val raw: String) : ParsedLlmResponse
}

/**
 * Реализация паттерна ReAct (Reason + Act).
 *
 * Цикл:
 *  1. Собираем контекст (системный промпт + история + новый вопрос)
 *  2. Спрашиваем LLM — она либо вызывает инструмент, либо даёт финальный ответ
 *  3. Если вызван инструмент — выполняем его, добавляем результат в контекст и повторяем
 *  4. Если финальный ответ — возвращаем его пользователю
 */
@Component
class AgentLoop(
    private val llmClient: LlmClient,
    private val toolRegistry: ToolRegistry,
    private val llmProperties: LlmProperties,
) {

    private companion object {
        // Поддерживаем разные форматы которые может выдать небольшая модель
        val TOOL_NAME_REGEX =
            Regex("""(?:TOOL_CALL:|TOOL:|=== TOOL[_: ]+)\s*:?\s*(\w+)""", RegexOption.IGNORE_CASE)
        val PARAMS_REGEX =
            Regex("""PARAMS:\s*(\{[\s\S]*?\})""", RegexOption.IGNORE_CASE)
        val FINAL_ANSWER_REGEX =
            Regex(
                """(?:===\s*FINAL_ANSWER\s*===\s*\n|FINAL_ANSWER:\s*)(.+)""",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
            )
        val PARAM_PAIR_REGEX = Regex("""\"(\w+)\"\s*:\s*\"([^\"]*)\"""")
        val DATETIME_HINT_REGEX = Regex(
            """\b(today|date|time|day|week|month|year|now|current)\b""",
            RegexOption.IGNORE_CASE,
        )
        val SYSTEM_PROMPT_DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy HH:mm:ss")
    }

    /**
     * Запускает агентный цикл.
     *
     * @param userMessage текущее сообщение пользователя
     * @param sessionHistory история сообщений текущей сессии (роль → контент)
     * @return финальный ответ агента
     */
    suspend fun run(userMessage: String, sessionHistory: List<Pair<String, String>>): String {
        val messages = buildInitialMessages(userMessage, sessionHistory).toMutableList()

        repeat(llmProperties.maxIterations) { iteration ->
            log.info { "AgentLoop iteration ${iteration + 1}/${llmProperties.maxIterations}" }

            val llmResponse = llmClient.chat(messages)
            log.debug { "LLM raw response:\n$llmResponse" }

            messages += LlmMessage(role = "assistant", content = llmResponse)

            when (val parsed = parseResponse(llmResponse)) {
                is ParsedLlmResponse.FinalAnswer -> {
                    log.info { "Agent finished in ${iteration + 1} iteration(s)" }
                    return parsed.text
                }

                is ParsedLlmResponse.ToolInvocation -> {
                    log.info { "Detected tool call: ${parsed.toolName} with params: ${parsed.paramsJson}" }
                    val result = executeTool(parsed.toolName, parsed.paramsJson)
                    log.info { "Tool '${parsed.toolName}' result: $result" }

                    messages += LlmMessage(
                        role = "user",
                        content = "TOOL_RESULT for ${parsed.toolName}:\n$result\n\n" +
                            "Now provide your FINAL_ANSWER based on this result.",
                    )
                }

                is ParsedLlmResponse.Unrecognized -> {
                    log.warn { "LLM response doesn't match any known format, treating as final answer" }
                    return parsed.raw.trim()
                }
            }
        }

        return "I was unable to complete the task within the allowed number of steps. " +
            "Please try rephrasing your request."
    }

    private fun parseResponse(response: String): ParsedLlmResponse {
        FINAL_ANSWER_REGEX.find(response)?.let {
            return ParsedLlmResponse.FinalAnswer(it.groupValues[1].trim())
        }

        TOOL_NAME_REGEX.find(response)?.let { match ->
            val toolName = match.groupValues[1].trim().lowercase()
            val paramsJson = PARAMS_REGEX.find(response)?.groupValues?.get(1)?.trim() ?: "{}"
            return ParsedLlmResponse.ToolInvocation(toolName, paramsJson)
        }

        return ParsedLlmResponse.Unrecognized(response)
    }

    private suspend fun buildInitialMessages(
        userMessage: String,
        sessionHistory: List<Pair<String, String>>,
    ): List<LlmMessage> = buildList {
        add(LlmMessage(role = "system", content = buildSystemPrompt()))
        sessionHistory.forEach { (role, content) ->
            add(LlmMessage(role = role, content = content))
        }
        val preloaded = preloadToolContextIfNeeded(userMessage)
        val finalUserContent = when {
            preloaded.isBlank() -> userMessage
            else -> "$userMessage\n\n[Context from tools: $preloaded]"
        }
        add(LlmMessage(role = "user", content = finalUserContent))
    }

    /**
     * Для вопросов о дате/времени автоматически инжектируем реальный результат
     * datetime-инструмента, не полагаясь на то что модель сама его вызовет.
     */
    private suspend fun preloadToolContextIfNeeded(message: String): String {
        if (!DATETIME_HINT_REGEX.containsMatchIn(message)) return ""
        val tool = toolRegistry.getTool("datetime") ?: return ""
        return tool.execute(mapOf("timezone" to "Europe/Moscow"))
            .also { log.debug { "Pre-loaded datetime context: $it" } }
    }

    private fun buildSystemPrompt(): String {
        val currentDateTime = LocalDateTime.now().format(SYSTEM_PROMPT_DATE_FORMAT)

        return """
            You are a helpful AI assistant. You have access to tools to help answer questions accurately.
            
            CURRENT DATE AND TIME: $currentDateTime
            
            ALWAYS respond using EXACTLY one of these two formats:
            
            === FORMAT 1: Use a tool ===
            TOOL: tool_name
            PARAMS: {"param": "value"}
            
            === FORMAT 2: Give final answer ===
            FINAL_ANSWER: your answer here
            
            === RULES ===
            - For ANY math/arithmetic → ALWAYS use calculator tool (do not calculate in your head)
            - For internet/current events → use web_search tool
            - For general knowledge → use FINAL_ANSWER directly
            - After getting TOOL_RESULT → respond with FINAL_ANSWER
            
            === EXAMPLES ===
            User: What is 15 * 7?
            TOOL: calculator
            PARAMS: {"expression": "15 * 7"}
            
            [TOOL_RESULT: 105]
            FINAL_ANSWER: 15 × 7 = 105
            
            User: What is the capital of France?
            FINAL_ANSWER: The capital of France is Paris.
            
            ${toolRegistry.buildToolsDescription()}
        """.trimIndent()
    }

    private suspend fun executeTool(toolName: String, paramsJson: String): String {
        val tool = toolRegistry.getTool(toolName)
            ?: return "Error: Tool '$toolName' not found. Available tools: " +
                toolRegistry.allTools.keys.joinToString(", ")

        val params = parseParams(paramsJson)
        return runCatching { tool.execute(params) }
            .getOrElse { e ->
                log.error(e) { "Tool '$toolName' execution failed" }
                "Error executing tool '$toolName': ${e.message}"
            }
    }

    private fun parseParams(paramsJson: String): Map<String, String> =
        PARAM_PAIR_REGEX.findAll(paramsJson)
            .associate { it.groupValues[1] to it.groupValues[2] }
}
