# Fix IntelliJ Maven Settings Error

## Problem
```
[ERROR] The specified user settings file does not exist: C:\Users\Sunita kumari\.m2\settings.xml
```

## Solution Options

### Option 1: Create the settings.xml file (Recommended)

1. Create the `.m2` directory if it doesn't exist:
   ```powershell
   New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\.m2"
   ```

2. Create a minimal `settings.xml` file:
   ```powershell
   @"
   <?xml version="1.0" encoding="UTF-8"?>
   <settings xmlns="http://maven.apache.org/SETTINGS/1.2.0"
             xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
             xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.2.0 
             http://maven.apache.org/xsd/settings-1.2.0.xsd">
     <localRepository>C:\Users\Sunita kumari\.m2\repository</localRepository>
   </settings>
   "@ | Out-File -FilePath "$env:USERPROFILE\.m2\settings.xml" -Encoding UTF8
   ```

### Option 2: Configure IntelliJ to not use custom settings.xml

1. In IntelliJ IDEA:
   - Go to **File** → **Settings** (or **IntelliJ IDEA** → **Preferences** on Mac)
   - Navigate to **Build, Execution, Deployment** → **Build Tools** → **Maven**
   - Under **User settings file**, either:
     - **Clear the field** (leave it empty), OR
     - **Uncheck** "Override" if it's checked
   - Click **Apply** → **OK**

### Option 3: Use Maven Wrapper Instead

Since the project has a Maven wrapper (`mvnw.cmd`), you can configure IntelliJ to use it:

1. In IntelliJ:
   - **File** → **Settings** → **Build Tools** → **Maven**
   - Set **Maven home path** to use the wrapper
   - Or simply run the project using the wrapper directly

## Quick Fix Script

Run this PowerShell command to create the settings.xml file:

```powershell
$m2Dir = "$env:USERPROFILE\.m2"
if (-not (Test-Path $m2Dir)) {
    New-Item -ItemType Directory -Path $m2Dir
}

$settingsXml = @"
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.2.0 
          http://maven.apache.org/xsd/settings-1.2.0.xsd">
  <localRepository>$m2Dir\repository</localRepository>
</settings>
"@

$settingsXml | Out-File -FilePath "$m2Dir\settings.xml" -Encoding UTF8
Write-Host "Created settings.xml at $m2Dir\settings.xml"
```


