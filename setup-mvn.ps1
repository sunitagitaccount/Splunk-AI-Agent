# Setup script to enable 'mvn' command in PowerShell
# This will add a function to your PowerShell profile

$projectDir = $PSScriptRoot
$profilePath = $PROFILE.CurrentUserAllHosts

# Create profile directory if it doesn't exist
$profileDir = Split-Path -Parent $profilePath
if (-not (Test-Path $profileDir)) {
    New-Item -ItemType Directory -Path $profileDir -Force | Out-Null
    Write-Host "Created PowerShell profile directory: $profileDir" -ForegroundColor Green
}

# Function definition
$mvnFunction = @"

# Maven wrapper function for Splunk AI Agent project
function mvn {
    `$projectPath = '$projectDir'
    if (Test-Path "`$projectPath\mvnw.cmd") {
        & "`$projectPath\mvnw.cmd" `$args
    } else {
        Write-Error "Maven wrapper (mvnw.cmd) not found in `$projectPath"
    }
}

"@

# Check if function already exists in profile
$existingContent = ""
if (Test-Path $profilePath) {
    $existingContent = Get-Content $profilePath -Raw
}

# Remove old function if it exists
if ($existingContent -match "function mvn\s*\{" -or $existingContent -match "# Maven wrapper function") {
    Write-Host "Removing existing mvn function from profile..." -ForegroundColor Yellow
    $lines = Get-Content $profilePath
    $newLines = @()
    $skipNext = 0
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -match "function mvn\s*\{" -or $lines[$i] -match "# Maven wrapper function") {
            $skipNext = 1
            continue
        }
        if ($skipNext -gt 0) {
            if ($lines[$i] -match "^\s*\}\s*$" -and $skipNext -eq 1) {
                $skipNext = 0
                continue
            }
            if ($lines[$i] -match "^\s*$" -and $skipNext -eq 1) {
                continue
            }
            if ($skipNext -eq 1) {
                continue
            }
        }
        $newLines += $lines[$i]
    }
    $newLines | Set-Content $profilePath
}

# Add the function to profile
Add-Content -Path $profilePath -Value "`n$mvnFunction"

Write-Host ""
Write-Host "Successfully added 'mvn' function to your PowerShell profile!" -ForegroundColor Green
Write-Host "Profile location: $profilePath" -ForegroundColor Cyan
Write-Host ""
Write-Host "IMPORTANT: Please restart PowerShell or run:" -ForegroundColor Yellow
Write-Host "  . `$PROFILE" -ForegroundColor White
Write-Host ""
Write-Host "After that, you can use: mvn clean install" -ForegroundColor Cyan
