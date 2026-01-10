# Troubleshooting: Incidents Not Being Created

## Common Issues and Solutions

### Issue 1: Not Enough Logs to Cross Threshold

**Problem**: The default threshold is **12 errors**. You need to inject at least 12 error logs with the **same signature** (same message + same stack trace).

**Solution**: Inject 12+ logs with identical message and stack:

```bash
# Use this exact same payload 12+ times
POST http://localhost:8080/logs/inject
Content-Type: application/json

{
  "level": "ERROR",
  "service": "api",
  "message": "java.lang.OutOfMemoryError: Java heap space",
  "stack": [
    "java.util.ArrayList.grow(ArrayList.java:267)",
    "java.util.ArrayList.add(ArrayList.java:459)",
    "com.example.service.DataProcessor.processBatch(DataProcessor.java:128)",
    "com.example.controller.ApiController.handleRequest(ApiController.java:45)"
  ]
}
```

**Important**: The message AND stack must be **exactly the same** for all logs to have the same signature.

### Issue 2: Agent Not Running

**Check**: 
```bash
GET http://localhost:8080/agent/status
```

**Start if needed**:
```bash
POST http://localhost:8080/agent/start
```

### Issue 3: Ollama Not Running

**Verify Ollama**:
```bash
curl http://localhost:11434/api/tags
```

**Check if model is available**:
```bash
ollama list
```

**Pull model if missing**:
```bash
ollama pull llama3.1
```

### Issue 4: Logs Expiring Too Fast

The rolling window is 5 minutes. Logs older than 5 minutes are purged. Make sure you inject all logs within a short time window.

## Step-by-Step Testing Guide

### Step 1: Start Services

1. **Start Ollama** (if not running):
   ```bash
   ollama serve
   ```

2. **Start the application**:
   ```bash
   mvn spring-boot:run
   # Or in IntelliJ: Run AgentApplication
   ```

3. **Verify services are up**:
   ```bash
   curl http://localhost:8080/agent/status
   curl http://localhost:11434/api/tags
   ```

### Step 2: Start the Agent

```bash
POST http://localhost:8080/agent/start
```

### Step 3: Inject Error Logs

**Inject the SAME error log 15 times** (to be safe, more than threshold of 12):

```bash
# Run this command 15 times (or use a loop)
for i in {1..15}; do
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
  echo "Injected log $i"
  sleep 0.5
done
```

**PowerShell version**:
```powershell
for ($i=1; $i -le 15; $i++) {
    Invoke-RestMethod -Uri "http://localhost:8080/logs/inject" `
        -Method POST `
        -ContentType "application/json" `
        -Body '{"level":"ERROR","service":"api","message":"java.lang.OutOfMemoryError: Java heap space","stack":["java.util.ArrayList.grow(ArrayList.java:267)","java.util.ArrayList.add(ArrayList.java:459)","com.example.service.DataProcessor.processBatch(DataProcessor.java:128)","com.example.controller.ApiController.handleRequest(ApiController.java:45)"]}'
    Write-Host "Injected log $i"
    Start-Sleep -Milliseconds 500
}
```

### Step 4: Wait for Agent Tick

The agent runs every **10 seconds**. Wait up to 10 seconds after injecting logs.

### Step 5: Check Incidents

```bash
GET http://localhost:8080/incidents
```

## Enhanced Logging

I've added enhanced logging. Check the application console for:

- `Agent tick started` - Confirms agent is running
- `Found X signatures with errors` - Shows how many error types detected
- `Checking signature ... count: X, threshold: 12` - Shows each signature being checked
- `Threshold exceeded!` - Confirms threshold was crossed
- `Calling LLM to generate incident summary...` - Shows LLM is being called
- `LLM response received` - Shows LLM response
- `Created incident: ...` - Confirms incident was created
- `No incidents created - no signatures exceeded threshold` - Shows why no incidents (with current max count)

## Quick Test: Lower Threshold Temporarily

To test faster, you can temporarily lower the threshold in `application.yml`:

```yaml
agent:
  error-spike-threshold: 3  # Lower from 12 to 3 for testing
```

Then restart the application and inject 5 logs instead of 15.

## Expected Flow

1. Inject 12+ error logs with same signature
2. Wait for next agent tick (up to 10 seconds)
3. Agent detects threshold exceeded
4. Agent calls Ollama LLM
5. Agent parses LLM response
6. Agent creates incident
7. GET /incidents returns the incident

## Debug Checklist

- [ ] Ollama is running (`curl http://localhost:11434/api/tags`)
- [ ] Application is running (`curl http://localhost:8080/agent/status`)
- [ ] Agent is started (`POST /agent/start`)
- [ ] Injected 12+ logs with **identical** message and stack
- [ ] Waited 10+ seconds for agent tick
- [ ] Checked application logs for "Agent tick started" messages
- [ ] Checked `/incidents` endpoint

