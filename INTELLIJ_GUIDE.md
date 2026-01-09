# IntelliJ IDEA Setup and Run Guide

This guide will help you set up and run the Splunk AI Agent project in IntelliJ IDEA.

## Prerequisites

1. **IntelliJ IDEA** (Community or Ultimate edition)
   - Download from: https://www.jetbrains.com/idea/download/
   - Version 2022.1 or later recommended

2. **Java 17+** (should be bundled with IntelliJ or install separately)
   - IntelliJ usually includes a bundled JDK, or you can configure an external one

3. **Ollama** (for LLM functionality)
   - Download from: https://ollama.ai
   - Pull the model: `ollama pull llama3.1`

## Step 1: Open the Project in IntelliJ

### Option A: Open Existing Project
1. Launch IntelliJ IDEA
2. Click **File** → **Open** (or **Open or Import**)
3. Navigate to the project directory: `C:\Users\Sunita kumari\Documents\Splunk AI Agent`
4. Select the folder and click **OK**
5. IntelliJ will detect it as a Maven project

### Option B: Import as Maven Project
1. Launch IntelliJ IDEA
2. Click **File** → **New** → **Project from Existing Sources**
3. Select the project directory
4. Choose **Import project from external model** → **Maven**
5. Click **Next** → **Next** → **Finish**

## Step 2: Configure Project SDK (Java)

1. Right-click on the project root in the Project Explorer
2. Select **Open Module Settings** (or press `F4`)
3. Go to **Project Settings** → **Project**
4. Set **Project SDK** to **Java 17** (or higher)
   - If not available, click **New** → **Download JDK** → Select version 17
5. Set **Project language level** to **17 - Sealed classes, always-strict floating-point semantics**
6. Click **Apply** → **OK**

## Step 3: Enable Annotation Processing (for Lombok)

1. Go to **File** → **Settings** (or **IntelliJ IDEA** → **Preferences** on Mac)
2. Navigate to **Build, Execution, Deployment** → **Compiler** → **Annotation Processors**
3. Check **Enable annotation processing**
4. Click **Apply** → **OK**

## Step 4: Install Lombok Plugin (if needed)

1. Go to **File** → **Settings** → **Plugins**
2. Search for **Lombok**
3. Install the **Lombok** plugin
4. Restart IntelliJ if prompted

## Step 5: Maven Configuration

1. IntelliJ should automatically detect the `pom.xml` file
2. Wait for Maven to download dependencies (you'll see progress in the bottom right)
3. If dependencies aren't downloading:
   - Right-click on `pom.xml` → **Maven** → **Reload Project**
   - Or open the Maven tool window: **View** → **Tool Windows** → **Maven**

## Step 6: Configure Run Configuration

### Create Spring Boot Run Configuration

1. Click **Run** → **Edit Configurations...**
2. Click the **+** button → **Spring Boot**
3. Configure:
   - **Name**: `Splunk AI Agent`
   - **Main class**: `com.example.agent.AgentApplication`
   - **Module**: `splunk-ai-agent`
   - **Working directory**: `$PROJECT_DIR$`
   - **Use classpath of module**: `splunk-ai-agent`
4. Click **Apply** → **OK**

### Alternative: Run from Main Class

1. Open `src/main/java/com/example/agent/AgentApplication.java`
2. Right-click on the class → **Run 'AgentApplication'**
3. IntelliJ will create a run configuration automatically

## Step 7: Configure Application Properties (Optional)

The default configuration is in `src/main/resources/application.yml`. You can:

1. Edit `application.yml` directly in IntelliJ
2. Or create environment variables:
   - `OLLAMA_HOST` (default: `http://localhost:11434`)
   - `OLLAMA_MODEL` (default: `llama3.1`)

## Step 8: Run the Application

### Method 1: Using Run Configuration
1. Select the run configuration from the dropdown (top right)
2. Click the **Run** button (green play icon) or press `Shift + F10`

### Method 2: Run from Main Class
1. Open `AgentApplication.java`
2. Click the green arrow next to the `main` method
3. Select **Run 'AgentApplication'**

### Method 3: Run from Maven
1. Open the **Maven** tool window (View → Tool Windows → Maven)
2. Expand **splunk-ai-agent** → **Plugins** → **spring-boot**
3. Double-click **spring-boot:run**

## Step 9: Verify Application is Running

1. Check the **Run** tool window at the bottom
2. Look for: `Started AgentApplication in X.XXX seconds`
3. The service should be available at `http://localhost:8080`

## Step 10: Test the Application

### Using IntelliJ's HTTP Client (Built-in)

Create a file `test-requests.http` in the project root:

```http
### Get Agent Status
GET http://localhost:8080/agent/status

### Start Agent
POST http://localhost:8080/agent/start

### Inject Log
POST http://localhost:8080/logs/inject
Content-Type: application/json

{
  "level": "ERROR",
  "service": "api",
  "message": "Database connection failed",
  "stack": [
    "com.example.Db.connect(Db.java:42)",
    "com.example.Service.init(Service.java:10)",
    "com.example.App.main(App.java:5)"
  ]
}

### Get Incidents
GET http://localhost:8080/incidents
```

Click the green arrow next to each request to execute it.

### Using Browser or External Tool
- Open browser: `http://localhost:8080/agent/status`
- Use Postman (import `postman/splunk-ai-agent.postman.json`)
- Use curl commands from README.md

## Troubleshooting

### Issue: "Cannot resolve symbol" errors
**Solution:**
1. Right-click project → **Maven** → **Reload Project**
2. **File** → **Invalidate Caches** → **Invalidate and Restart**

### Issue: Lombok annotations not working
**Solution:**
1. Install Lombok plugin (Step 4)
2. Enable annotation processing (Step 3)
3. Restart IntelliJ

### Issue: Port 8080 already in use
**Solution:**
1. Stop other applications using port 8080
2. Or change port in `application.yml`:
   ```yaml
   server:
     port: 8081
   ```

### Issue: Ollama connection errors
**Solution:**
1. Ensure Ollama is running: `ollama list`
2. Verify model is available: `ollama pull llama3.1`
3. Check `OLLAMA_HOST` in `application.yml`

### Issue: Maven dependencies not downloading
**Solution:**
1. Check internet connection
2. **File** → **Settings** → **Build, Execution, Deployment** → **Build Tools** → **Maven**
3. Verify Maven settings
4. Try: **Maven** tool window → **Reload All Maven Projects**

## Debugging

### Set Breakpoints
1. Click in the left margin next to a line of code
2. Run in **Debug** mode (bug icon or `Shift + F9`)
3. Execution will pause at breakpoints

### View Logs
- Check the **Run** tool window for application logs
- Logs are also visible in the console output

## Useful IntelliJ Shortcuts

- `Ctrl + F9` - Build project
- `Shift + F10` - Run
- `Shift + F9` - Debug
- `Ctrl + Shift + F10` - Run context configuration
- `Alt + Enter` - Quick fix/suggestions
- `Ctrl + B` - Go to declaration
- `Ctrl + Click` - Navigate to source

## Project Structure in IntelliJ

```
splunk-ai-agent/
├── src/
│   ├── main/
│   │   ├── java/com/example/agent/
│   │   │   ├── AgentApplication.java  ← Main class to run
│   │   │   ├── agent/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── model/
│   │   │   ├── scheduler/
│   │   │   ├── store/
│   │   │   ├── tools/
│   │   │   └── util/
│   │   └── resources/
│   │       └── application.yml  ← Configuration file
│   └── test/
└── pom.xml  ← Maven configuration
```

## Next Steps

1. **Run the application** using one of the methods above
2. **Test the API** using the HTTP client or Postman
3. **Inject logs** to trigger incident creation
4. **View incidents** to see LLM-generated summaries

## Additional Resources

- IntelliJ IDEA Documentation: https://www.jetbrains.com/help/idea/
- Spring Boot in IntelliJ: https://www.jetbrains.com/help/idea/spring-boot.html
- Maven in IntelliJ: https://www.jetbrains.com/help/idea/maven-support.html

Happy coding! 🚀


