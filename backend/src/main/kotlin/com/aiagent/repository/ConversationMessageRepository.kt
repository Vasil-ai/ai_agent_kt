package com.aiagent.repository

import com.aiagent.model.ConversationMessage
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ConversationMessageRepository : JpaRepository<ConversationMessage, Long> {

    fun findBySessionIdOrderByCreatedAtAsc(sessionId: String): List<ConversationMessage>

    fun countBySessionId(sessionId: String): Long
}
