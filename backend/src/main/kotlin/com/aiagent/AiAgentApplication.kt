package com.aiagent

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableAsync

@SpringBootApplication
@EnableAsync
class AiAgentApplication

fun main(args: Array<String>) {
    runApplication<AiAgentApplication>(*args)
}
