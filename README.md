# hello-springai-mcp

Spring AI와 MCP(Model Context Protocol)를 사용하는 멀티모듈 예제 프로젝트입니다.

## Architecture

```
hello-springai-mcp/
├── mcp-server/   # MCP 서버: stdio 기반 DateTimeTools
└── mcp-client/   # MCP 클라이언트
```

## Prerequisite

- Java 21
- Gradle (또는 `./gradlew` Wrapper 사용)
- `OPENAI_API_KEY` 환경변수 설정

## Getting Started

1. `OPENAI_API_KEY` 환경변수를 설정합니다.

    ```bash
    export OPENAI_API_KEY=sk-...
    ```

1. mcp-server를 빌드합니다.

    ```bash
    ./gradlew :mcp-server:bootJar
    ```

1. mcp-client를 빌드, 실행합니다.

    ```bash
    ./gradlew :mcp-client:bootRun
    ```

   mcp-client 시작 시 [mcp-servers.json](mcp-client/src/main/resources/mcp-servers.json) 설정에 따라 mcp-server Jar를 자동으로 subprocess로 실행합니다.

1. 브라우저에서 `http://localhost:8080`에 접속합니다.
   `/chat` 페이지에서 자연어로 질문하면 LLM이 필요에 따라 MCP tool을 호출합니다.

   > "지금 몇 시야?"
