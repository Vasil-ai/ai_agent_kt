package com.aiagent.service

import com.aiagent.model.AgentSession
import com.aiagent.model.MessageRole
import com.aiagent.util.ellipsize
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Service

private val log = KotlinLogging.logger {}

/**
 * Главный сервис агента — координирует LLM, инструменты и память.
 */
@Service
class AgentService(
    private val agentLoop: AgentLoop,
    private val memoryService: MemoryService,
) {

    fun createSession(userId: String?): AgentSession =
        memoryService.createSession(userId)

    /**
     * Обрабатывает сообщение пользователя в рамках существующей сессии.
     */
    fun chat(sessionId: String, userMessage: String): String {
        memoryService.getSession(sessionId)
            ?: throw IllegalStateException("Session not found: $sessionId")

        log.info { "Processing message in session $sessionId: '${userMessage.ellipsize(50)}'" }

        memoryService.saveMessage(sessionId, MessageRole.USER, userMessage)

        // История без последнего (только что добавленного) сообщения пользователя
        val previousHistory = memoryService.getSessionHistoryForLlm(sessionId).dropLast(1)

        val agentResponse = runBlocking { agentLoop.run(userMessage, previousHistory) }

        memoryService.saveMessage(sessionId, MessageRole.ASSISTANT, agentResponse)

        updateSessionTitleIfNeeded(sessionId, userMessage)

        log.info { "Agent response for session $sessionId: ${agentResponse.length} chars" }
        return agentResponse
    }

    private fun updateSessionTitleIfNeeded(sessionId: String, userMessage: String) {
        val session = memoryService.getSession(sessionId) ?: return
        if (session.title == "New conversation") {
            memoryService.updateSessionTitle(sessionId, userMessage.ellipsize(60))
        }
    }
}
