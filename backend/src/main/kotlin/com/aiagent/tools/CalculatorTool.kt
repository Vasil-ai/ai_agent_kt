package com.aiagent.tools

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Component
import javax.script.ScriptEngineManager
import kotlin.math.floor

private val log = KotlinLogging.logger {}

@Component
class CalculatorTool : AgentTool {
    override val name = "calculator"
    override val description = "Evaluates mathematical expressions. Use for any arithmetic calculations."
    override val parametersDescription =
        "expression: string — a mathematical expression to evaluate (e.g., '2847 * 193', '(15 + 3) / 2')"

    private val scriptEngine by lazy {
        ScriptEngineManager().getEngineByName("JavaScript")
    }

    override suspend fun execute(params: Map<String, String>): String {
        val expression = params["expression"]?.takeIf { it.isNotBlank() }
            ?: return "Error: 'expression' parameter is required"

        log.debug { "Calculating: $expression" }

        return runCatching {
            scriptEngine?.eval(expression)?.toString() ?: fallbackCalculate(expression)
        }.getOrElse { e ->
            log.warn { "Failed to evaluate expression '$expression': ${e.message}" }
            "Error: Cannot evaluate '$expression'. ${e.message}"
        }
    }

    /**
     * Простой fallback калькулятор для базовых операций
     * на случай если ScriptEngine недоступен.
     */
    private fun fallbackCalculate(expression: String): String {
        val expr = expression.trim()
        return runCatching {
            val result: Double = when {
                '+' in expr -> expr.split('+').sumOf { it.trim().toDouble() }
                '-' in expr -> {
                    val parts = expr.split('-')
                    parts.first().trim().toDouble() -
                        parts.drop(1).sumOf { it.trim().toDouble() }
                }
                '*' in expr -> expr.split('*').fold(1.0) { acc, s -> acc * s.trim().toDouble() }
                '/' in expr -> {
                    val parts = expr.split('/')
                    parts.drop(1).fold(parts.first().trim().toDouble()) { acc, s -> acc / s.trim().toDouble() }
                }
                else -> expr.toDouble()
            }
            formatResult(result)
        }.getOrElse { "Error: unsupported expression format" }
    }

    private fun formatResult(value: Double): String = when {
        value == floor(value) && !value.isInfinite() -> value.toLong().toString()
        else -> "%.6f".format(value).trimEnd('0').trimEnd('.')
    }
}
