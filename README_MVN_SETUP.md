# How to Use `mvn` Command

Since Maven (`mvn`) is not installed globally, I've created wrapper scripts so you can use `mvn` commands.

## Option 1: Use PowerShell Function (Recommended)

Run this once to set up the `mvn` command:

```powershell
.\setup-mvn-alias.ps1
```

Then **restart PowerShell** or run:
```powershell
. $PROFILE
```

After that, you can use:
```powershell
mvn clean install
mvn spring-boot:run
mvn test
```

## Option 2: Use Direct Wrapper Commands

If you prefer not to modify your PowerShell profile, use:

```powershell
.\mvnw.cmd clean install
.\mvn.ps1 clean install
.\mvn.bat clean install
```

## Option 3: Add Current Directory to PATH (Temporary)

For the current PowerShell session only:

```powershell
$env:Path += ";$PWD"
mvn clean install
```

## Files Created

- `mvnw.cmd` - Maven wrapper (original)
- `mvn.cmd` - Batch wrapper
- `mvn.bat` - Batch wrapper  
- `mvn.ps1` - PowerShell script wrapper
- `setup-mvn-alias.ps1` - Setup script to add PowerShell function

## Recommended Approach

**Use Option 1** - it's the cleanest and allows you to use `mvn` from anywhere in your project directory.

