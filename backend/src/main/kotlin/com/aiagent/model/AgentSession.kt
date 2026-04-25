package com.aiagent.model

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "agent_sessions")
class AgentSession(
    @Id
    @Column(length = 36)
    var id: String = UUID.randomUUID().toString(),

    @Column(length = 255)
    var title: String? = null,

    @Column(name = "user_id", length = 100)
    var userId: String? = null,

    @OneToMany(
        mappedBy = "session",
        cascade = [CascadeType.ALL],
        fetch = FetchType.LAZY,
        orphanRemoval = true,
    )
    @OrderBy("createdAt ASC")
    val messages: MutableList<ConversationMessage> = mutableListOf(),

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    var createdAt: LocalDateTime? = null,

    @UpdateTimestamp
    @Column(name = "updated_at")
    var updatedAt: LocalDateTime? = null,
)
