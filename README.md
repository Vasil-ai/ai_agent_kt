# AI Agent — Kotlin Edition

Локальный AI агент с долгосрочной памятью и инструментами, написанный на **Kotlin** с использованием Kotlin-first библиотек (Ktor, kotlinx.serialization, coroutines, kotlin-logging).

## Стек

### Backend (Kotlin)
- **Kotlin 2.0** + **Gradle Kotlin DSL**
- **Spring Boot 3.3** с плагинами `kotlin-spring`, `kotlin-jpa`
- **Ktor Client** + **kotlinx.serialization** — Kotlin-first HTTP клиент к llama.cpp
- **Kotlin Coroutines** — асинхронный AgentLoop
- **kotlin-logging** — идиоматичное логирование
- **Spring Data JPA** + Hibernate (с `kotlin-jpa` плагином для автогенерации no-arg конструкторов)
- **Flyway** — миграции БД
- **H2** (embedded) / PostgreSQL
- **Springdoc OpenAPI** — Swagger UI

### LLM Runtime
- **llama.cpp server** — локальный сервер с моделью Ministral-3-3B-Instruct (или любой другой GGUF)

### Frontend
- **React 18 + TypeScript** + Vite
- **TailwindCSS** + Zustand + Axios + react-markdown

## Структура проекта

```
ai_agent_kt/
├── backend/                            # Spring Boot + Kotlin
│   ├── src/main/kotlin/com/aiagent/
│   │   ├── AiAgentApplication.kt       # точка входа
│   │   ├── config/                     # CORS, Ktor, LlmProperties, ErrorHandler
│   │   ├── controller/                 # REST контроллер (9 эндпоинтов)
│   │   ├── dto/                        # Request/Response DTO
│   │   ├── llm/                        # Ktor LLM клиент + DTO с @Serializable
│   │   ├── model/                      # JPA entities (AgentSession, ConversationMessage)
│   │   ├── repository/                 # Spring Data JPA
│   │   ├── service/                    # AgentLoop (ReAct + coroutines), AgentService, MemoryService
│   │   └── tools/                      # AgentTool интерфейс + Calculator/DateTime/WebSearch
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/V1__create_tables.sql
│   ├── build.gradle.kts
│   └── settings.gradle.kts
├── frontend/                           # React UI
│   ├── src/
│   ├── package.json
│   └── vite.config.ts
├── .gitignore
└── README.md
```

## Установка и запуск

### Шаг 1. llama.cpp сервер

Скачать модель (например с HuggingFace) и запустить:

```bash
./llama-server \
  -m Ministral-3-3B-Instruct-2512-Q5_K_M.gguf \
  --port 8080 \
  -c 4096 \
  -ngl 35
```

### Шаг 2. Backend (Kotlin Spring Boot)

```bash
cd backend

# Linux/macOS
./gradlew bootRun

# Windows
gradlew.bat bootRun
```

Бэкенд запустится на `http://localhost:8081`.

> Если Gradle wrapper отсутствует — запустить однократно:
> ```bash
> gradle wrapper --gradle-version 8.10
> ```

### Шаг 3. Frontend (React)

```bash
cd frontend
npm install
npm run dev
```

UI будет доступен на `http://localhost:5173`.

## REST API

| Метод  | URL                                     | Описание                            |
|--------|-----------------------------------------|-------------------------------------|
| POST   | `/api/agent/chat`                       | Новая сессия + первый вопрос        |
| POST   | `/api/agent/sessions`                   | Создать сессию                      |
| GET    | `/api/agent/sessions`                   | Список сессий                       |
| GET    | `/api/agent/sessions/{id}`              | Получить сессию                     |
| DELETE | `/api/agent/sessions/{id}`              | Удалить сессию                      |
| POST   | `/api/agent/sessions/{id}/chat`         | Сообщение в сессию                  |
| GET    | `/api/agent/sessions/{id}/messages`     | История сообщений                   |
| GET    | `/api/agent/tools`                      | Доступные инструменты               |

### Пример запроса

```bash
curl -X POST http://localhost:8081/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "What is 2847 multiplied by 193?", "userId": "user1"}'
```

## Полезные ссылки

- Swagger UI: `http://localhost:8081/swagger-ui.html`
- H2 Console: `http://localhost:8081/h2-console`
  - JDBC URL: `jdbc:h2:file:./data/ai_agent_db`, user: `sa`
- Actuator: `http://localhost:8081/actuator/health`

## Инструменты агента

| Инструмент | Описание                          |
|------------|-----------------------------------|
| `calculator` | Точная математика                 |
| `datetime`   | Текущая дата и время              |
| `web_search` | Поиск через DuckDuckGo            |

## Архитектура (ReAct + Coroutines)

```
User message
     │
     ▼
AgentService
     │
     ▼
AgentLoop (suspend fun, ReAct)
  ┌──────────────────────────────┐
  │  1. Build prompt + history   │
  │  2. Call LLM                 │◄──── LlmClient (Ktor) → llama.cpp
  │  3. Parse response (sealed)  │
  │     ├─ ToolInvocation        │◄──── ToolRegistry
  │     │   └─ add TOOL_RESULT   │
  │     ├─ FinalAnswer → return  │
  │     └─ Unrecognized          │
  └──────────────────────────────┘
     │
     ▼
MemoryService → H2 DB (сессии + история)
```

## Git / коммит

Проект готов к `git init && git add . && git commit`. Все артефакты сборки (`build/`, `node_modules/`, `data/`, `*.gguf`) исключены через `.gitignore`.
