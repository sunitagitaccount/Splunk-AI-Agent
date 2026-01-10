# PowerShell script to test incident creation
# This injects 15 error logs with the same signature to cross the threshold

Write-Host "Testing Incident Creation" -ForegroundColor Cyan
Write-Host "=========================" -ForegroundColor Cyan
Write-Host ""

# Check if service is running
Write-Host "1. Checking if service is running..." -ForegroundColor Yellow
try {
    $status = Invoke-RestMethod -Uri "http://localhost:8080/agent/status" -Method GET
    Write-Host "   Service status: $($status.running)" -ForegroundColor Green
} catch {
    Write-Host "   ERROR: Service is not running! Please start the application first." -ForegroundColor Red
    exit 1
}

# Start the agent
Write-Host "2. Starting the agent..." -ForegroundColor Yellow
try {
    Invoke-RestMethod -Uri "http://localhost:8080/agent/start" -Method POST | Out-Null
    Write-Host "   Agent started" -ForegroundColor Green
} catch {
    Write-Host "   Warning: Could not start agent (may already be running)" -ForegroundColor Yellow
}

# Inject 15 error logs with same signature
Write-Host "3. Injecting 15 error logs with same signature..." -ForegroundColor Yellow
$logPayload = @{
    level = "ERROR"
    service = "api"
    message = "java.lang.OutOfMemoryError: Java heap space"
    stack = @(
        "java.util.ArrayList.grow(ArrayList.java:267)",
        "java.util.ArrayList.add(ArrayList.java:459)",
        "com.example.service.DataProcessor.processBatch(DataProcessor.java:128)",
        "com.example.controller.ApiController.handleRequest(ApiController.java:45)"
    )
} | ConvertTo-Json

for ($i = 1; $i -le 15; $i++) {
    try {
        $result = Invoke-RestMethod -Uri "http://localhost:8080/logs/inject" `
            -Method POST `
            -ContentType "application/json" `
            -Body $logPayload
        Write-Host "   Injected log $i/15" -ForegroundColor Gray
        Start-Sleep -Milliseconds 300
    } catch {
        Write-Host "   ERROR injecting log $i : $_" -ForegroundColor Red
    }
}

Write-Host "   Done injecting logs" -ForegroundColor Green
Write-Host ""

# Wait for agent tick
Write-Host "4. Waiting 12 seconds for agent tick..." -ForegroundColor Yellow
Start-Sleep -Seconds 12

# Check incidents
Write-Host "5. Checking incidents..." -ForegroundColor Yellow
try {
    $incidents = Invoke-RestMethod -Uri "http://localhost:8080/incidents" -Method GET
    if ($incidents.Count -gt 0) {
        Write-Host "   SUCCESS! Found $($incidents.Count) incident(s)" -ForegroundColor Green
        Write-Host ""
        Write-Host "Incident Details:" -ForegroundColor Cyan
        $incidents | ConvertTo-Json -Depth 10
    } else {
        Write-Host "   No incidents found. Check application logs for details." -ForegroundColor Yellow
        Write-Host "   Possible issues:" -ForegroundColor Yellow
        Write-Host "   - Threshold not crossed (need 12+ logs, check logs)" -ForegroundColor Yellow
        Write-Host "   - Ollama not responding" -ForegroundColor Yellow
        Write-Host "   - Agent not running" -ForegroundColor Yellow
    }
} catch {
    Write-Host "   ERROR checking incidents: $_" -ForegroundColor Red
}

Write-Host ""
Write-Host "Test completed!" -ForegroundColor Cyan

