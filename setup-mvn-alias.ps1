# Setup script to enable 'mvn' command in PowerShell
# This adds a function to your PowerShell profile

$profilePath = $PROFILE.CurrentUserAllHosts
$profileDir = Split-Path -Parent $profilePath

# Create profile directory if it doesn't exist
if (-not (Test-Path $profileDir)) {
    New-Item -ItemType Directory -Path $profileDir -Force | Out-Null
}

# Get the project directory (where this script is located)
$projectDir = $PSScriptRoot

# Function to add to profile
$functionCode = @"
function mvn {
    `$projectDir = '$projectDir'
    if (Test-Path "`$projectDir\mvnw.cmd") {
        & "`$projectDir\mvnw.cmd" `$args
    } else {
        Write-Error "Maven wrapper not found in `$projectDir"
    }
}
"@

# Check if function already exists
$profileContent = ""
if (Test-Path $profilePath) {
    $profileContent = Get-Content $profilePath -Raw
}

if ($profileContent -notmatch "function mvn") {
    # Add function to profile
    Add-Content -Path $profilePath -Value "`n# Maven wrapper function for Splunk AI Agent`n$functionCode"
    Write-Host "✓ Added 'mvn' function to your PowerShell profile" -ForegroundColor Green
    Write-Host "✓ Please restart PowerShell or run: . `$PROFILE" -ForegroundColor Yellow
} else {
    Write-Host "✓ 'mvn' function already exists in your PowerShell profile" -ForegroundColor Green
}

Write-Host "`nAfter restarting PowerShell, you can use: mvn clean install" -ForegroundColor Cyan

