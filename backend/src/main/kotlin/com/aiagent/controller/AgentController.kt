package com.aiagent.controller

import com.aiagent.dto.ChatRequest
import com.aiagent.dto.ChatResponse
import com.aiagent.dto.MessageResponse
import com.aiagent.dto.SessionResponse
import com.aiagent.service.AgentService
import com.aiagent.service.MemoryService
import com.aiagent.tools.ToolRegistry
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/agent")
@Tag(name = "AI Agent", description = "AI Agent with long-term memory")
class AgentController(
    private val agentService: AgentService,
    private val memoryService: MemoryService,
    private val toolRegistry: ToolRegistry,
) {

    // ──────────────── SESSIONS ────────────────

    @Operation(summary = "Create new session")
    @PostMapping("/sessions")
    fun createSession(
        @RequestParam(required = false) userId: String?,
    ): ResponseEntity<SessionResponse> {
        val session = agentService.createSession(userId)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(SessionResponse.from(session, messageCount = 0))
    }

    @Operation(summary = "List all sessions (optionally filtered by userId)")
    @GetMapping("/sessions")
    fun listSessions(
        @Parameter(description = "Filter by user ID")
        @RequestParam(required = false) userId: String?,
    ): ResponseEntity<List<SessionResponse>> {
        val sessions = memoryService.getUserSessions(userId)
            .map { SessionResponse.from(it, memoryService.countMessages(it.id)) }
        return ResponseEntity.ok(sessions)
    }

    @Operation(summary = "Get session by ID")
    @GetMapping("/sessions/{sessionId}")
    fun getSession(@PathVariable sessionId: String): ResponseEntity<SessionResponse> {
        val session = memoryService.getSession(sessionId) ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(SessionResponse.from(session, memoryService.countMessages(sessionId)))
    }

    @Operation(summary = "Delete session and all its messages")
    @DeleteMapping("/sessions/{sessionId}")
    fun deleteSession(@PathVariable sessionId: String): ResponseEntity<Void> {
        if (memoryService.getSession(sessionId) == null) return ResponseEntity.notFound().build()
        memoryService.deleteSession(sessionId)
        return ResponseEntity.noContent().build()
    }

    // ──────────────── CHAT ────────────────

    @Operation(summary = "Send message to agent in existing session")
    @PostMapping("/sessions/{sessionId}/chat")
    fun chat(
        @PathVariable sessionId: String,
        @Valid @RequestBody request: ChatRequest,
    ): ResponseEntity<ChatResponse> {
        if (memoryService.getSession(sessionId) == null) return ResponseEntity.notFound().build()
        val response = agentService.chat(sessionId, request.message)
        return ResponseEntity.ok(
            ChatResponse(sessionId = sessionId, message = response, timestamp = LocalDateTime.now()),
        )
    }

    @Operation(summary = "Start new session and send first message")
    @PostMapping("/chat")
    fun startChat(@Valid @RequestBody request: ChatRequest): ResponseEntity<ChatResponse> {
        val session = agentService.createSession(request.userId)
        val response = agentService.chat(session.id, request.message)
        return ResponseEntity.ok(
            ChatResponse(sessionId = session.id, message = response, timestamp = LocalDateTime.now()),
        )
    }

    // ──────────────── HISTORY ────────────────

    @Operation(summary = "Get all messages in a session")
    @GetMapping("/sessions/{sessionId}/messages")
    fun getMessages(@PathVariable sessionId: String): ResponseEntity<List<MessageResponse>> {
        if (memoryService.getSession(sessionId) == null) return ResponseEntity.notFound().build()
        val messages = memoryService.getSessionMessages(sessionId).map(MessageResponse::from)
        return ResponseEntity.ok(messages)
    }

    // ──────────────── INFO ────────────────

    @Operation(summary = "List available tools")
    @GetMapping("/tools")
    fun getTools(): ResponseEntity<Map<String, String>> = ResponseEntity.ok(toolRegistry.descriptions)
}
