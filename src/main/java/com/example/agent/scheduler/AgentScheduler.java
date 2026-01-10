package com.example.agent.scheduler;

import com.example.agent.agent.SreAgent;
import com.example.agent.config.AgentProperties;
import com.example.agent.model.LogRecord;
import com.example.agent.store.ClusterStore;
import com.example.agent.store.InMemoryLogStore;
import com.example.agent.tools.IncidentTools;
import com.example.agent.tools.LogTools;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentScheduler {
    private final AgentProperties properties;
    private final SreAgent sreAgent;
    private final ClusterStore clusterStore;
    private final LogTools logTools;
    private final IncidentTools incidentTools;
    private final InMemoryLogStore logStore;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile boolean running = false;

    @jakarta.annotation.PostConstruct
    public void init() {
        if (properties.isEnabled()) {
            running = true;
            log.info("Agent scheduler initialized and started (enabled=true)");
            // Warm up LLM model asynchronously to avoid cold start timeouts
            warmUpLLM();
        } else {
            log.info("Agent scheduler initialized but not started (enabled=false)");
        }
    }
    
    private void warmUpLLM() {
        // Warm up the LLM model asynchronously to preload it and avoid first-call timeouts
        new Thread(() -> {
            try {
                log.info("Warming up LLM model (this may take 1-2 minutes on first run)...");
                long startTime = System.currentTimeMillis();
                // Simple warm-up prompt
                String warmUpPrompt = "Respond with only: OK";
                String response = sreAgent.execute(warmUpPrompt);
                long duration = System.currentTimeMillis() - startTime;
                log.info("LLM model warmed up successfully in {}ms. Response: {}", duration, 
                    response != null && response.length() > 50 ? response.substring(0, 50) + "..." : response);
            } catch (Exception e) {
                log.warn("LLM warm-up failed (this is non-critical, model will load on first use): {}", e.getMessage());
            }
        }, "llm-warmup").start();
    }

    @Scheduled(fixedDelayString = "#{@agentProperties.pollInterval.toMillis()}")
    public void tick() {
        if (!properties.isEnabled() || !running) {
            log.debug("Agent tick skipped - enabled: {}, running: {}", properties.isEnabled(), running);
            return;
        }

        try {
            int lookback = properties.getLookbackMinutes();
            int threshold = properties.getErrorSpikeThreshold();
            
            log.info("Agent tick started - lookback: {} min, threshold: {}", lookback, threshold);
            
            // Step 1: Get error statistics directly
            String statsResult = logTools.errorStats(String.format("minutes=%d groupBy=signature", lookback));
            log.info("Error stats: {}", statsResult);
            
            // Step 2: Check if any signature exceeds threshold
            Instant now = Instant.now();
            Map<String, Integer> counts = clusterStore.getAllCounts(now);
            
            log.info("Found {} signatures with errors. Total error count: {}", 
                counts.size(), counts.values().stream().mapToInt(Integer::intValue).sum());
            
            boolean incidentCreated = false;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                String signature = entry.getKey();
                int count = entry.getValue();
                
                log.info("Checking signature {} - count: {}, threshold: {}", 
                    signature.substring(0, Math.min(8, signature.length())), count, threshold);
                
                if (count >= threshold) {
                    log.info("Threshold exceeded! Signature: {}, count: {} >= threshold: {}", 
                        signature.substring(0, Math.min(8, signature.length())), count, threshold);
                    String service = clusterStore.getService(signature);
                    
                    // Fetch actual error details
                    LogRecord sampleLog = logStore.findBySignature(signature, lookback);
                    String errorMessage = sampleLog != null && sampleLog.getMessage() != null 
                        ? sampleLog.getMessage() : "Unknown error";
                    String stackTrace = sampleLog != null && sampleLog.getStack() != null
                        ? sampleLog.getStack().stream().collect(Collectors.joining("\n"))
                        : "No stack trace available";
                    
                    // Step 3: Use LLM to generate incident summary (without tools)
                    String llmPrompt = String.format(
                        "You are an SRE engineer analyzing an error incident. Analyze the following error:\n\n" +
                        "Service: %s\n" +
                        "Error Count: %d occurrences\n" +
                        "Error Message: %s\n" +
                        "Stack Trace:\n%s\n\n" +
                        "Based on the error message and stack trace above, provide a detailed analysis.\n\n" +
                        "You MUST return a valid JSON object with ALL of the following fields (no markdown, no code blocks, just pure JSON):\n" +
                        "{\n" +
                        "  \"summary\": \"A brief 1-2 sentence summary of what happened based on the error message and stack trace\",\n" +
                        "  \"root_cause\": \"The specific root cause of this error based on the error message '%s' and stack trace. Be specific about what is causing the problem.\",\n" +
                        "  \"confidence\": 0.85,\n" +
                        "  \"remediation\": \"A numbered list of specific remediation steps to fix this error. Each step should be actionable.\"\n" +
                        "}\n\n" +
                        "IMPORTANT: Return ONLY the JSON object, no markdown code blocks, no explanations, no other text. The JSON must be valid and complete with all 4 fields.",
                        service, count, errorMessage, stackTrace, errorMessage
                    );
                    
                    log.info("Calling LLM to generate incident summary...");
                    long llmStartTime = System.currentTimeMillis();
                    String llmResponse = sreAgent.execute(llmPrompt);
                    long llmDuration = System.currentTimeMillis() - llmStartTime;
                    
                    // Log full response
                    if (llmResponse != null) {
                        log.info("LLM response received (length: {}, duration: {}ms)", 
                            llmResponse.length(), llmDuration);
                        log.info("Full LLM response: {}", llmResponse);
                    } else {
                        log.warn("LLM response is null (duration: {}ms)", llmDuration);
                    }
                    
                    // Step 4: Parse LLM response and create incident
                    try {
                        // Extract JSON from response (in case LLM adds extra text)
                        String jsonStr = extractJson(llmResponse);
                        Map<String, Object> incidentData = objectMapper.readValue(jsonStr, Map.class);
                        
                        Map<String, Object> payload = new HashMap<>();
                        payload.put("service", service);
                        payload.put("signature", signature);
                        payload.put("count", count);
                        payload.put("summary", incidentData.getOrDefault("summary", "Error spike detected"));
                        payload.put("root_cause", incidentData.getOrDefault("root_cause", "Unknown"));
                        payload.put("confidence", incidentData.getOrDefault("confidence", 0.5));
                        payload.put("remediation", incidentData.getOrDefault("remediation", "Investigate logs"));
                        
                        String payloadJson = objectMapper.writeValueAsString(payload);
                        String incidentId = incidentTools.createIncident(payloadJson);
                        log.info("Created incident: {} for signature {} (count: {})", incidentId, signature.substring(0, 8), count);
                        incidentCreated = true;
                    } catch (Exception e) {
                        log.warn("Failed to parse LLM response or create incident: {}", e.getMessage());
                        // Fallback: create incident with basic info
                        Map<String, Object> payload = new HashMap<>();
                        payload.put("service", service);
                        payload.put("signature", signature);
                        payload.put("count", count);
                        payload.put("summary", "Error spike detected: " + count + " errors");
                        payload.put("root_cause", "Analysis pending");
                        payload.put("confidence", 0.5);
                        payload.put("remediation", "1. Review logs\n2. Check service health\n3. Investigate root cause");
                        String payloadJson = objectMapper.writeValueAsString(payload);
                        incidentTools.createIncident(payloadJson);
                        incidentCreated = true;
                    }
                }
            }
            
            if (!incidentCreated) {
                log.info("No incidents created - no signatures exceeded threshold ({}). Current max count: {}", 
                    threshold, counts.isEmpty() ? 0 : counts.values().stream().mapToInt(Integer::intValue).max().orElse(0));
            } else {
                log.info("Incident creation cycle completed");
            }
        } catch (Exception e) {
            log.error("Error in agent tick", e);
        }
    }
    
    private String extractJson(String response) {
        if (response == null || response.trim().isEmpty()) {
            return "{}";
        }
        
        // Remove markdown code blocks if present
        String cleaned = response.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        cleaned = cleaned.trim();
        
        // Try to find JSON object in the response
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return cleaned.substring(start, end + 1);
        }
        return cleaned;
    }

    public void start() {
        running = true;
        log.info("Agent scheduler started");
    }

    public void stop() {
        running = false;
        log.info("Agent scheduler stopped");
    }

    public boolean isRunning() {
        return running;
    }
}

