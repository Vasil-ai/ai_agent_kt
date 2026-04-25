package com.aiagent.service

import com.aiagent.model.AgentSession
import com.aiagent.model.ConversationMessage
import com.aiagent.model.MessageRole
import com.aiagent.repository.AgentSessionRepository
import com.aiagent.repository.ConversationMessageRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val log = KotlinLogging.logger {}

/**
 * Сервис управления долгосрочной памятью агента.
 * Хранит сессии и всю историю сообщений в БД.
 */
@Service
class MemoryService(
    private val sessionRepository: AgentSessionRepository,
    private val messageRepository: ConversationMessageRepository,
) {

    @Transactional
    fun createSession(userId: String?, title: String? = null): AgentSession {
        val session = AgentSession(
            userId = userId,
            title = title ?: "New conversation",
        )
        return sessionRepository.save(session).also {
            log.info { "Created session ${it.id} for user $userId" }
        }
    }

    @Transactional(readOnly = true)
    fun getSession(sessionId: String): AgentSession? =
        sessionRepository.findByIdOrNull(sessionId)

    @Transactional(readOnly = true)
    fun getUserSessions(userId: String?): List<AgentSession> = when {
        userId.isNullOrBlank() -> sessionRepository.findAllOrderByUpdatedAtDesc()
        else -> sessionRepository.findByUserIdOrderByUpdatedAtDesc(userId)
    }

    @Transactional
    fun saveMessage(sessionId: String, role: MessageRole, content: String): ConversationMessage {
        val session = sessionRepository.findByIdOrNull(sessionId)
            ?: throw IllegalStateException("Session not found: $sessionId")
        val message = ConversationMessage(
            session = session,
            role = role,
            content = content,
        )
        return messageRepository.save(message).also {
            log.debug { "Saved message [$role] for session $sessionId" }
        }
    }

    /**
     * Возвращает историю сессии в формате, подходящем для LLM (роль → контент).
     * Возвращает только USER и ASSISTANT сообщения.
     */
    @Transactional(readOnly = true)
    fun getSessionHistoryForLlm(sessionId: String): List<Pair<String, String>> =
        messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)
            .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
            .map { it.role.name.lowercase() to it.content }

    @Transactional(readOnly = true)
    fun getSessionMessages(sessionId: String): List<ConversationMessage> =
        messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)

    @Transactional
    fun updateSessionTitle(sessionId: String, title: String) {
        sessionRepository.findByIdOrNull(sessionId)?.also { it.title = title }
    }

    @Transactional
    fun deleteSession(sessionId: String) {
        sessionRepository.deleteById(sessionId)
        log.info { "Deleted session $sessionId" }
    }

    fun countMessages(sessionId: String): Long = messageRepository.countBySessionId(sessionId)
}
