package com.aiagent.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import java.time.LocalDateTime

enum class MessageRole {
    SYSTEM, USER, ASSISTANT, TOOL_CALL, TOOL_RESULT
}

@Entity
@Table(name = "conversation_messages")
class ConversationMessage(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    var session: AgentSession? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var role: MessageRole = MessageRole.USER,

    @Column(nullable = false, columnDefinition = "TEXT")
    var content: String = "",

    @Column(name = "tool_name", length = 100)
    var toolName: String? = null,

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    var createdAt: LocalDateTime? = null,
)
