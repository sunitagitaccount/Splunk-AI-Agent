# Splunk AI Agent

A standalone Spring Boot service that implements an agentic AI using LangChain4j (Ollama provider) to triage logs similar to Splunk. The agent monitors logs, clusters errors by signature, detects spikes, and uses an LLM to produce incident summaries with root cause analysis and remediation steps.

## Features

- **Agentic AI**: LangChain4j-based SRE agent with ReAct-style behavior
- **Log Monitoring**: Scheduled monitoring of recent logs (in-memory store)
- **Error Clustering**: Groups errors by signature (message + top 3 stack frames)
- **Spike Detection**: Detects error spikes over a rolling window
- **LLM Summarization**: Uses Ollama (llama3.1) to generate incident summaries, root cause analysis, confidence scores, and remediation steps
- **REST API**: Minimal HTTP endpoints for status, log injection, and incident listing

## Tech Stack

- Java 17
- Spring Boot 3.3 (WebFlux)
- LangChain4j (core + Ollama provider)
- Lombok
- In-memory log store & incident store

## Prerequisites

1. **Java 17+** installed
2. **Maven 3.6+** installed (or use Maven wrapper `mvnw.cmd`)
3. **Ollama** running with `llama3.1` model

> **💡 Using IntelliJ IDEA?** See [INTELLIJ_GUIDE.md](INTELLIJ_GUIDE.md) for detailed setup and run instructions.

### Setting up Ollama

1. Install Ollama from https://ollama.ai
2. Pull the llama3.1 model:
   ```bash
   ollama pull llama3.1
   ```
3. Verify Ollama is running:
   ```bash
   curl http://localhost:11434/api/tags
   ```

## Configuration

Edit `src/main/resources/application.yml` or set environment variables:

```yaml
agent:
  enabled: true
  poll-interval: 10s
  lookback-minutes: 2
  window-minutes: 5
  error-spike-threshold: 12
  min-alert-interval-minutes: 5

llm:
  provider: ollama
  ollama:
    host: http://localhost:11434
    model: llama3.1
```

Environment variables:
- `OLLAMA_HOST` (default: `http://localhost:11434`)
- `OLLAMA_MODEL` (default: `llama3.1`)

## Building and Running

### Build

```bash
mvn clean package
```

### Run

```bash
mvn spring-boot:run
```

Or with JAR:

```bash
java -jar target/splunk-ai-agent-1.0.0.jar
```

The service will start on `http://localhost:8080` (default Spring Boot port).

## API Endpoints

### Agent Management

#### Get Agent Status
```bash
curl http://localhost:8080/agent/status
```

Response:
```json
{
  "running": true
}
```

#### Start Agent
```bash
curl -X POST http://localhost:8080/agent/start
```

#### Stop Agent
```bash
curl -X POST http://localhost:8080/agent/stop
```

### Log Injection

#### Inject a Log
```bash
curl -X POST http://localhost:8080/logs/inject \
  -H "Content-Type: application/json" \
  -d '{
    "level": "ERROR",
    "service": "api",
    "message": "java.lang.OutOfMemoryError: Java heap space",
    "stack": [
      "java.util.ArrayList.grow(ArrayList.java:267)",
      "java.util.ArrayList.add(ArrayList.java:459)",
      "com.example.service.DataProcessor.processBatch(DataProcessor.java:128)",
      "com.example.controller.ApiController.handleRequest(ApiController.java:45)"
    ]
  }'
```

### Incidents

#### Get All Incidents
```bash
curl http://localhost:8080/incidents
```

Response:
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "service": "api",
    "signature": "a1b2c3d4...",
    "countInWindow": 15,
    "createdAt": "2024-01-15T10:30:00Z",
    "summary": "Multiple database connection failures detected",
    "rootCause": "Database connection pool exhausted",
    "confidence": 0.85,
    "remediation": "1. Increase connection pool size\n2. Check database health\n3. Review connection timeout settings",
    "citations": []
  }
]
```

## Testing

### Unit Tests

```bash
mvn test
```

### Manual Testing Flow

1. **Start the service**:
   ```bash
   mvn spring-boot:run
   ```

2. **Start the agent**:
   ```bash
   curl -X POST http://localhost:8080/agent/start
   ```

3. **Inject error logs** (repeat multiple times with same signature to cross threshold):
   ```bash
   for i in {1..15}; do
     curl -X POST http://localhost:8080/logs/inject \
       -H "Content-Type: application/json" \
       -d '{
         "level": "ERROR",
         "service": "api",
         "message": "Database connection timeout",
         "stack": [
           "com.example.Db.connect(Db.java:42)",
           "com.example.Service.init(Service.java:10)",
           "com.example.App.main(App.java:5)"
         ]
       }'
     sleep 1
   done
   ```

4. **Wait for agent tick** (default: 10 seconds) and check incidents:
   ```bash
   curl http://localhost:8080/incidents
   ```

5. **Check agent status**:
   ```bash
   curl http://localhost:8080/agent/status
   ```

## How It Works

1. **Log Ingestion**: Logs are injected via `/logs/inject` and stored in-memory
2. **Clustering**: Logs are clustered by signature (SHA-256 of message + top 3 stack frames)
3. **Spike Detection**: The agent runs on a schedule (default: every 10s) and checks for error spikes
4. **LLM Analysis**: When threshold is crossed, the agent uses LangChain4j to:
   - Call `errorStats` tool to get error counts
   - Analyze the errors using the LLM
   - Generate incident JSON with summary, root cause, confidence, and remediation
   - Call `createIncident` tool to persist the incident
5. **Incident Storage**: Incidents are stored in-memory and can be retrieved via `/incidents`

## Agent Tools

The SRE agent has access to three tools:

1. **searchLogs(query)**: Search logs with filters (level, service, text, lookback)
2. **errorStats(spec)**: Get error statistics grouped by signature or service
3. **createIncident(payloadJson)**: Create an incident from JSON payload

## Project Structure

```
splunk-ai-agent/
├── pom.xml
├── README.md
├── src/
│   ├── main/
│   │   ├── java/com/example/agent/
│   │   │   ├── AgentApplication.java
│   │   │   ├── agent/
│   │   │   │   └── SreAgent.java
│   │   │   ├── config/
│   │   │   │   ├── AgentConfig.java
│   │   │   │   └── AgentProperties.java
│   │   │   ├── controller/
│   │   │   │   ├── AgentController.java
│   │   │   │   ├── LogController.java
│   │   │   │   └── IncidentController.java
│   │   │   ├── model/
│   │   │   │   ├── LogRecord.java
│   │   │   │   └── Incident.java
│   │   │   ├── scheduler/
│   │   │   │   └── AgentScheduler.java
│   │   │   ├── store/
│   │   │   │   ├── ClusterStore.java
│   │   │   │   ├── InMemoryLogStore.java
│   │   │   │   └── IncidentStore.java
│   │   │   ├── tools/
│   │   │   │   ├── IncidentTools.java
│   │   │   │   └── LogTools.java
│   │   │   └── util/
│   │   │       ├── RollingWindowCounter.java
│   │   │       └── SignatureUtil.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/com/example/agent/
│           ├── scheduler/
│           │   └── AgentSchedulerTest.java
│           ├── tools/
│           │   └── LogToolsTest.java
│           └── util/
│               ├── RollingWindowCounterTest.java
│               └── SignatureUtilTest.java
├── postman/
│   └── splunk-ai-agent.postman.json
└── runbooks/ (optional, for future RAG)
```

## Troubleshooting

### Ollama Connection Issues

If you see connection errors:
1. Verify Ollama is running: `curl http://localhost:11434/api/tags`
2. Check the model is available: `ollama list`
3. Verify `OLLAMA_HOST` environment variable matches your Ollama instance

### Agent Not Creating Incidents

1. Check agent is running: `curl http://localhost:8080/agent/status`
2. Verify threshold is crossed: Inject enough logs with the same signature
3. Check logs for agent execution: Look for "Agent result:" in application logs
4. Verify Ollama is responding correctly

### High Memory Usage

The in-memory stores grow indefinitely. For production, consider:
- Implementing log rotation/retention
- Using persistent storage (database)
- Adding cleanup mechanisms

## Future Enhancements

- Pluggable log adapters (Loki, Splunk, etc.)
- Persistent storage (database)
- RAG integration with runbooks
- Web UI for visualization
- Alerting integrations (Slack, PagerDuty, etc.)
- Metrics and observability

## License

This project is provided as-is for demonstration purposes.

