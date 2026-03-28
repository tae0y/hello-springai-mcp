# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Multi-module Spring Boot project demonstrating Spring AI + MCP (Model Context Protocol). The `mcp-server` exposes tools over stdio; the `mcp-client` is a web app that launches the server as a subprocess and calls OpenAI GPT-4o-mini.

## Build & Run Commands

```bash
# Build mcp-server jar (required before running client)
./gradlew :mcp-server:bootJar

# Run mcp-client (auto-launches mcp-server subprocess via stdio)
OPENAI_API_KEY=sk-... ./gradlew :mcp-client:bootRun

# Run tests for a specific module
./gradlew :mcp-server:test
./gradlew :mcp-client:test

# Run a single test class
./gradlew :mcp-server:test --tests "net.tae0y.hellospringaimcp.app.HellospringaimcpApplicationTests"

# Build all modules
./gradlew build
```

Access the chat UI at `http://localhost:8080/chat` after starting the client.

## Environment

- `OPENAI_API_KEY` must be set — used by `mcp-client` via `${OPENAI_API_KEY}` in [mcp-client/src/main/resources/application.properties](mcp-client/src/main/resources/application.properties).
- A `.env.sample` is provided; copy to `.env` as needed.

## Architecture

### Communication Flow

```
Browser → mcp-client (port 8080) → ChatClient (OpenAI gpt-4o-mini)
                                         ↓ tool call via stdio
                                    mcp-server subprocess
```

1. `mcp-client` starts and reads [mcp-client/src/main/resources/mcp-servers.json](mcp-client/src/main/resources/mcp-servers.json) to spawn `mcp-server` as a subprocess.
2. Spring AI auto-registers MCP tools from the server as `ToolCallbackProvider` beans in the client.
3. `AiService` constructs a `ChatClient` with those tool callbacks; on each chat call, the LLM decides whether to invoke tools.

### mcp-server

- Runs as a **non-web** Spring Boot app (`spring.main.web-application-type=none`) over stdio.
- Tools are registered via `MethodToolCallbackProvider` in [HellospringaimcpApplication](mcp-server/src/main/java/net/tae0y/hellospringaimcp/app/HellospringaimcpApplication.java).
- All tools live in [DateTimeTools](mcp-server/src/main/java/net/tae0y/hellospringaimcp/tool/DateTimeTools.java) annotated with `@Tool`.
- Logs go to `ch12-mcp-server-stdio-datetime.log` (not stdout, to avoid corrupting the stdio MCP protocol).

### mcp-client

- `AiController` (`POST /ai/chat`) → `AiService.chat()` → `ChatClient`.
- `HomeController` serves the Thymeleaf UI at `/` and `/chat`.
- The jar path in `mcp-servers.json` is relative to the working directory when the client runs — `../mcp-server/build/libs/mcp-server-0.0.1-SNAPSHOT.jar`. This may need to be an absolute path in IDE/deployment environments.

## Adding New MCP Tools

1. Add a `@Tool`-annotated method to `DateTimeTools` (or a new `@Component` class).
2. Register the new component in `HellospringaimcpApplication.dateTimeToolsProvider()` if it's a separate class.
3. Rebuild the server jar with `:mcp-server:bootJar` before restarting the client.

## Key Dependencies

- Spring Boot `3.5.14-SNAPSHOT` (snapshot repo: `https://repo.spring.io/snapshot`)
- Spring AI `1.1.3` (BOM managed)
- `spring-ai-starter-mcp-server` / `spring-ai-starter-mcp-client`
- Java 21 toolchain, Lombok
