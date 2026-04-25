package com.aiagent

import com.aiagent.tools.CalculatorTool
import com.aiagent.tools.DateTimeTool
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
@TestPropertySource(properties = ["llm.base-url=http://localhost:9999"])
class AiAgentApplicationTests {

    @Autowired
    lateinit var calculatorTool: CalculatorTool

    @Autowired
    lateinit var dateTimeTool: DateTimeTool

    @Test
    fun contextLoads() {
    }

    @Test
    fun `calculator basic arithmetic`() = runTest {
        val result = calculatorTool.execute(mapOf("expression" to "2847 * 193"))
        assertEquals("549471", result)
    }

    @Test
    fun `calculator division`() = runTest {
        val result = calculatorTool.execute(mapOf("expression" to "100 / 4"))
        assertEquals("25", result)
    }

    @Test
    fun `calculator missing parameter returns error`() = runTest {
        val result = calculatorTool.execute(emptyMap())
        assertTrue(result.startsWith("Error:"))
    }

    @Test
    fun `datetime returns current date`() = runTest {
        val result = dateTimeTool.execute(mapOf("timezone" to "UTC"))
        assertTrue(result.contains("UTC"))
        assertTrue(result.contains("Current date/time"))
    }
}
