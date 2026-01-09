# Setup Instructions

## Prerequisites

To run this project, you need:

1. **Java 17 or higher**
2. **Apache Maven 3.6+**
3. **Ollama** with llama3.1 model

## Installation Steps

### 1. Install Java 17+

**Option A: Download from Oracle/OpenJDK**
- Download Java 17 from: https://adoptium.net/ or https://www.oracle.com/java/technologies/downloads/
- Install and add to PATH

**Option B: Using Chocolatey (Windows)**
```powershell
choco install openjdk17
```

**Verify installation:**
```powershell
java -version
```

### 2. Install Apache Maven

**Option A: Download from Apache**
- Download from: https://maven.apache.org/download.cgi
- Extract to a folder (e.g., `C:\Program Files\Apache\maven`)
- Add `bin` folder to PATH

**Option B: Using Chocolatey (Windows)**
```powershell
choco install maven
```

**Verify installation:**
```powershell
mvn -version
```

### 3. Install Ollama

1. Download from: https://ollama.ai
2. Install and start Ollama service
3. Pull the llama3.1 model:
```bash
ollama pull llama3.1
```

**Verify Ollama is running:**
```bash
curl http://localhost:11434/api/tags
```

## Running the Project

Once prerequisites are installed:

### Build the project:
```powershell
mvn clean package
```

### Run the application:
```powershell
mvn spring-boot:run
```

Or run the JAR directly:
```powershell
java -jar target/splunk-ai-agent-1.0.0.jar
```

The service will start on `http://localhost:8080`

## Quick Test

After starting the service:

1. **Check agent status:**
```powershell
curl http://localhost:8080/agent/status
```

2. **Start the agent:**
```powershell
curl -X POST http://localhost:8080/agent/start
```

3. **Inject a test log:**
```powershell
curl -X POST http://localhost:8080/logs/inject -H "Content-Type: application/json" -d '{\"level\":\"ERROR\",\"service\":\"api\",\"message\":\"Test error\",\"stack\":[\"com.example.Test.main()\"]}'
```

4. **Check incidents:**
```powershell
curl http://localhost:8080/incidents
```

## Troubleshooting

### Java not found
- Ensure Java is installed and added to PATH
- Restart terminal/IDE after installation

### Maven not found
- Ensure Maven is installed and added to PATH
- Verify `MAVEN_HOME` environment variable is set

### Ollama connection errors
- Ensure Ollama service is running
- Check `OLLAMA_HOST` in `application.yml` matches your Ollama instance
- Verify llama3.1 model is available: `ollama list`

