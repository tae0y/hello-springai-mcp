# hello-springai-mcp

Spring AI와 MCP(Model Context Protocol)를 사용하는 멀티모듈 예제 프로젝트입니다.

## 구조

```
hello-springai-mcp/
├── mcp-server/   # stdio MCP 서버 (DateTimeTools 제공)
└── mcp-client/   # 웹 애플리케이션 + MCP 클라이언트
```

### mcp-server

- `spring-ai-starter-mcp-server` 기반 stdio MCP 서버
- LLM이 호출할 수 있는 Tool 제공
  - `getCurrentDateTime` : 현재 날짜/시간 반환
  - `setAlarm` : 알람 시간 설정 (ISO-8601)
- 로그는 stdout 대신 `ch12-mcp-server-stdio-datetime.log` 파일에 기록

### mcp-client

- `spring-ai-starter-mcp-client` 기반 Spring Boot 웹 앱
- 시작 시 mcp-server jar를 subprocess로 자동 실행하여 stdio로 통신
- OpenAI GPT-4o-mini 모델 사용
- Thymeleaf + Bootstrap 기반 채팅 UI 제공

## 사전 요건

- Java 21
- Gradle (또는 `./gradlew` Wrapper 사용)
- `OPENAI_API_KEY` 환경변수 설정

## 실행 방법

1. `OPENAI_API_KEY` 환경변수를 설정합니다.

    ```bash
    export OPENAI_API_KEY=sk-...
    ```

1. mcp-server를 빌드합니다.

    ```bash
    ./gradlew :mcp-server:bootJar
    ```

   빌드 결과물은 `mcp-server/build/libs/mcp-server-0.0.1-SNAPSHOT.jar`에 생성됩니다.

1. mcp-client를 실행합니다.

    ```bash
    ./gradlew :mcp-client:bootRun
    ```

   mcp-client 시작 시 [mcp-servers.json](mcp-client/src/main/resources/mcp-servers.json) 설정에 따라 mcp-server가 자동으로 subprocess로 실행됩니다.

1. 브라우저에서 `http://localhost:8080`에 접속합니다.
   `/chat` 페이지에서 자연어로 질문하면 LLM이 필요에 따라 MCP tool을 호출합니다.

   - "지금 몇 시야?"
   - "내일 오전 9시에 알람 설정해줘"

## MCP 서버 경로 설정

[mcp-client/src/main/resources/mcp-servers.json](mcp-client/src/main/resources/mcp-servers.json)에서 jar 경로를 환경에 맞게 수정합니다.

```json
{
  "mcpServers": {
    "ch12-mcp-server-stdio-datetime": {
      "command": "java",
      "args": [
        "-jar",
        "../mcp-server/build/libs/mcp-server-0.0.1-SNAPSHOT.jar"
      ]
    }
  }
}
```

> **참고:** jar 경로는 mcp-client 실행 위치 기준 상대경로입니다. IDE나 배포 환경에 따라 절대경로로 변경이 필요할 수 있습니다.

## 기술 스택

| 항목 | 버전 |
|------|------|
| Java | 21 |
| Spring Boot | 3.5.14-SNAPSHOT |
| Spring AI | 1.1.3 |
| OpenAI 모델 | gpt-4o-mini |
