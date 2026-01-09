package com.example.agent.scheduler;

import com.example.agent.agent.SreAgent;
import com.example.agent.config.AgentProperties;
import com.example.agent.store.ClusterStore;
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

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentScheduler {
    private final AgentProperties properties;
    private final SreAgent sreAgent;
    private final ClusterStore clusterStore;
    private final LogTools logTools;
    private final IncidentTools incidentTools;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile boolean running = false;

    @jakarta.annotation.PostConstruct
    public void init() {
        if (properties.isEnabled()) {
            running = true;
            log.info("Agent scheduler initialized and started (enabled=true)");
        } else {
            log.info("Agent scheduler initialized but not started (enabled=false)");
        }
    }

    @Scheduled(fixedDelayString = "#{@agentProperties.pollInterval.toMillis()}")
    public void tick() {
        if (!properties.isEnabled() || !running) {
            return;
        }

        try {
            int lookback = properties.getLookbackMinutes();
            int threshold = properties.getErrorSpikeThreshold();
            
            // Step 1: Get error statistics directly
            String statsResult = logTools.errorStats(String.format("minutes=%d groupBy=signature", lookback));
            log.debug("Error stats: {}", statsResult);
            
            // Step 2: Check if any signature exceeds threshold
            Instant now = Instant.now();
            Map<String, Integer> counts = clusterStore.getAllCounts(now);
            
            boolean incidentCreated = false;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                String signature = entry.getKey();
                int count = entry.getValue();
                
                if (count >= threshold) {
                    String service = clusterStore.getService(signature);
                    
                    // Step 3: Use LLM to generate incident summary (without tools)
                    String llmPrompt = String.format(
                        "Analyze this error incident:\n" +
                        "Service: %s\n" +
                        "Error Count: %d\n" +
                        "Signature: %s\n\n" +
                        "Generate a JSON response with these exact fields:\n" +
                        "{\n" +
                        "  \"summary\": \"brief incident summary (1-2 sentences)\",\n" +
                        "  \"root_cause\": \"probable root cause (1-2 sentences)\",\n" +
                        "  \"confidence\": 0.75,\n" +
                        "  \"remediation\": \"step-by-step remediation actions (numbered list)\"\n" +
                        "}\n" +
                        "Return ONLY valid JSON, no other text.",
                        service, count, signature.substring(0, Math.min(16, signature.length()))
                    );
                    
                    String llmResponse = sreAgent.execute(llmPrompt);
                    log.debug("LLM response: {}", llmResponse);
                    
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
                log.debug("No incidents created - no signatures exceeded threshold");
            }
        } catch (Exception e) {
            log.error("Error in agent tick", e);
        }
    }
    
    private String extractJson(String response) {
        // Try to find JSON object in the response
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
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

