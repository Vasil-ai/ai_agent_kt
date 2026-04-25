package com.aiagent.repository

import com.aiagent.model.AgentSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface AgentSessionRepository : JpaRepository<AgentSession, String> {

    fun findByUserIdOrderByUpdatedAtDesc(userId: String): List<AgentSession>

    @Query("SELECT s FROM AgentSession s ORDER BY s.updatedAt DESC")
    fun findAllOrderByUpdatedAtDesc(): List<AgentSession>
}
