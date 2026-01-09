package com.example.agent.store;

import com.example.agent.model.Incident;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class IncidentStore {
    private final List<Incident> incidents = new CopyOnWriteArrayList<>();

    public String create(Incident incident) {
        Incident withId = Incident.builder()
            .id(UUID.randomUUID().toString())
            .service(incident.getService())
            .signature(incident.getSignature())
            .countInWindow(incident.getCountInWindow())
            .createdAt(incident.getCreatedAt() != null ? incident.getCreatedAt() : java.time.Instant.now())
            .summary(incident.getSummary())
            .rootCause(incident.getRootCause())
            .confidence(incident.getConfidence())
            .remediation(incident.getRemediation())
            .citations(incident.getCitations())
            .build();
        
        incidents.add(withId);
        return withId.getId();
    }

    public List<Incident> getAll() {
        return new ArrayList<>(incidents);
    }

    public void clear() {
        incidents.clear();
    }
}

