package com.example.agent.tools;

import com.example.agent.model.Incident;
import com.example.agent.store.IncidentStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class IncidentTools {
    private final IncidentStore incidentStore;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool("Create an incident from JSON payload. Payload should contain: service, signature, count, summary, root_cause, remediation, confidence")
    public String createIncident(String payloadJson) {
        try {
            JsonNode json = objectMapper.readTree(payloadJson);
            
            Incident incident = Incident.builder()
                .service(json.has("service") ? json.get("service").asText() : "unknown")
                .signature(json.has("signature") ? json.get("signature").asText() : "")
                .countInWindow(json.has("count") ? json.get("count").asInt() : 0)
                .createdAt(Instant.now())
                .summary(json.has("summary") ? json.get("summary").asText() : "")
                .rootCause(json.has("root_cause") ? json.get("root_cause").asText() : "")
                .confidence(json.has("confidence") ? json.get("confidence").asDouble() : 0.0)
                .remediation(json.has("remediation") ? json.get("remediation").asText() : "")
                .build();

            String incidentId = incidentStore.create(incident);
            return "incidentId=" + incidentId;
        } catch (Exception e) {
            return "Error creating incident: " + e.getMessage();
        }
    }
}

