package com.aiagent.tools

import org.springframework.stereotype.Component
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Component
class DateTimeTool : AgentTool {
    override val name = "datetime"
    override val description =
        "Returns the current date and time. Use when you need to know today's date, current time, or day of week."
    override val parametersDescription =
        "timezone: string (optional) — timezone ID, e.g. 'Europe/Moscow', 'UTC'. Default: system timezone."

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    override suspend fun execute(params: Map<String, String>): String {
        val timezone = params["timezone"]?.takeIf { it.isNotBlank() } ?: ZoneId.systemDefault().id

        val zoneId = runCatching { ZoneId.of(timezone) }.getOrNull()
        return if (zoneId != null) {
            val now = LocalDateTime.now(zoneId)
            "Current date/time in $timezone: ${now.format(formatter)} (${now.dayOfWeek})"
        } else {
            val now = LocalDateTime.now()
            "Current date/time: ${now.format(formatter)} (${now.dayOfWeek})"
        }
    }
}
