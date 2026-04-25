package com.aiagent.tools

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import org.springframework.stereotype.Component
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val log = KotlinLogging.logger {}

@Component
class WebSearchTool(private val httpClient: HttpClient) : AgentTool {
    override val name = "web_search"
    override val description =
        "Searches the internet using DuckDuckGo. Use for finding current information, facts, definitions."
    override val parametersDescription = "query: string — the search query to look up"

    override suspend fun execute(params: Map<String, String>): String {
        val query = params["query"]?.takeIf { it.isNotBlank() }
            ?: return "Error: 'query' parameter is required"

        log.debug { "Web search: $query" }

        return runCatching {
            val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8)
            val response = httpClient
                .get("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
                .bodyAsText()
            parseResponse(response, query)
        }.getOrElse { e ->
            log.warn { "Web search failed for '$query': ${e.message}" }
            "Search failed: ${e.message}. Try rephrasing the query."
        }
    }

    private fun parseResponse(json: String, query: String): String {
        if (json.isBlank()) return "No results found for: $query"

        val parts = listOfNotNull(
            extractField(json, "Answer")?.let { "Answer: $it" },
            extractField(json, "Abstract")?.let { "Summary: $it" },
            extractField(json, "Definition")?.let { "Definition: $it" },
        )

        return when {
            parts.isEmpty() -> "No direct answer found for '$query'. Consider rephrasing."
            else -> parts.joinToString("\n")
        }
    }

    private fun extractField(json: String, fieldName: String): String? {
        val pattern = """"$fieldName"\s*:\s*"((?:[^"\\]|\\.)*)"""".toRegex()
        return pattern.find(json)?.groupValues?.get(1)
            ?.replace("\\n", " ")
            ?.replace("\\\"", "\"")
            ?.replace("\\\\", "\\")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }
}
