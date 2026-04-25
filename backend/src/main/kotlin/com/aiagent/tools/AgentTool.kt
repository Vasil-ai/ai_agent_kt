package com.aiagent.tools

/**
 * Интерфейс для всех инструментов агента.
 * Каждый инструмент регистрируется как Spring-бин и автоматически
 * подхватывается ToolRegistry.
 */
interface AgentTool {
    val name: String
    val description: String
    val parametersDescription: String

    /**
     * Выполняет инструмент с переданными параметрами.
     *
     * @param params карта параметров (имя → значение)
     * @return строковый результат выполнения
     */
    suspend fun execute(params: Map<String, String>): String
}
