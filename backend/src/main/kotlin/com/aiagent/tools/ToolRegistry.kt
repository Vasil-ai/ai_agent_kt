package com.aiagent.tools

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Component

private val log = KotlinLogging.logger {}

/**
 * Реестр всех доступных инструментов агента.
 * Spring автоматически инжектирует все бины, реализующие AgentTool.
 */
@Component
class ToolRegistry(toolList: List<AgentTool>) {

    val allTools: Map<String, AgentTool> = toolList.associateBy { it.name }

    init {
        log.info { "Registered ${allTools.size} agent tools: ${allTools.keys}" }
    }

    /** Карта `имя инструмента -> описание` (для публичного API). */
    val descriptions: Map<String, String>
        get() = allTools.mapValues { (_, tool) -> tool.description }

    fun getTool(name: String): AgentTool? = allTools[name]

    /**
     * Генерирует описание всех инструментов для системного промпта агента.
     */
    fun buildToolsDescription(): String = buildString {
        appendLine("Available tools:")
        appendLine()
        allTools.values.forEach { tool ->
            appendLine("Tool: ${tool.name}")
            appendLine("Description: ${tool.description}")
            appendLine("Parameters: ${tool.parametersDescription}")
            appendLine()
        }
    }
}
