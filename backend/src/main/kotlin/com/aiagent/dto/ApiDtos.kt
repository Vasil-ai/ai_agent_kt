package com.aiagent.dto

import com.aiagent.model.AgentSession
import com.aiagent.model.ConversationMessage
import com.aiagent.model.MessageRole
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

data class ChatRequest(
    @field:NotBlank(message = "Message must not be blank")
    @field:Size(max = 10000, message = "Message too long")
    val message: String,
    val userId: String? = null,
)

data class ChatResponse(
    val sessionId: String,
    val message: String,
    val timestamp: LocalDateTime,
)

data class SessionResponse(
    val id: String,
    val title: String?,
    val userId: String?,
    val messageCount: Long,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
) {
    companion object {
        fun from(session: AgentSession, messageCount: Long) = SessionResponse(
            id = session.id,
            title = session.title,
            userId = session.userId,
            messageCount = messageCount,
            createdAt = session.createdAt,
            updatedAt = session.updatedAt,
        )
    }
}

data class MessageResponse(
    val id: Long?,
    val role: MessageRole,
    val content: String,
    val toolName: String?,
    val createdAt: LocalDateTime?,
) {
    companion object {
        fun from(m: ConversationMessage) = MessageResponse(
            id = m.id,
            role = m.role,
            content = m.content,
            toolName = m.toolName,
            createdAt = m.createdAt,
        )
    }
}
