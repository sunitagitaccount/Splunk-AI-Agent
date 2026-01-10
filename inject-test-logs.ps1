# Script to inject 15 error logs with the same signature
# This will trigger incident creation (threshold is 12)

$uri = "http://localhost:8080/logs/inject"
$payload = @{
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

Write-Host "Injecting 15 error logs to cross threshold (12)..." -ForegroundColor Cyan
Write-Host ""

for ($i = 1; $i -le 15; $i++) {
    try {
        $response = Invoke-RestMethod -Uri $uri -Method POST -ContentType "application/json" -Body $payload
        Write-Host "[$i/15] Log injected successfully" -ForegroundColor Green
        Start-Sleep -Milliseconds 200
    } catch {
        Write-Host "[$i/15] ERROR: $_" -ForegroundColor Red
    }
}

Write-Host ""
Write-Host "Done! Wait 10-15 seconds for the agent to process, then check:" -ForegroundColor Yellow
Write-Host "  curl http://localhost:8080/incidents" -ForegroundColor Cyan
Write-Host ""
Write-Host "Or use: GET http://localhost:8080/incidents in Postman" -ForegroundColor Cyan

