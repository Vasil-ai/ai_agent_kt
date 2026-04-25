package com.aiagent.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "llm")
data class LlmProperties(
    val baseUrl: String = "http://localhost:8080",
    val model: String = "ministral-3b",
    val temperature: Double = 0.7,
    val maxTokens: Int = 2048,
    val maxIterations: Int = 10,
    val requestTimeoutMs: Long = 120_000,
)
