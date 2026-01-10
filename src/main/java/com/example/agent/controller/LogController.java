package com.example.agent.controller;

import com.example.agent.model.LogRecord;
import com.example.agent.store.ClusterStore;
import com.example.agent.store.InMemoryLogStore;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/logs")
@RequiredArgsConstructor
public class LogController {
    private final InMemoryLogStore logStore;
    private final ClusterStore clusterStore;

    @PostMapping("/inject")
    public Mono<ResponseEntity<Map<String, String>>> inject(@RequestBody LogInjectRequest request) {
        LogRecord record = LogRecord.builder()
            .timestamp(Instant.now())
            .level(request.getLevel() != null ? request.getLevel() : "INFO")
            .service(request.getService() != null ? request.getService() : "default")
            .message(request.getMessage())
            .stack(request.getStack())
            .build();

        logStore.add(record);
        clusterStore.addLog(record);
        
        // Log injection for debugging
        org.slf4j.LoggerFactory.getLogger(LogController.class).info(
            "Log injected - level: {}, service: {}, message: {}", 
            record.getLevel(), record.getService(), 
            record.getMessage() != null && record.getMessage().length() > 50 
                ? record.getMessage().substring(0, 50) + "..." 
                : record.getMessage());

        return Mono.just(ResponseEntity.ok(Map.of("status", "injected", "timestamp", record.getTimestamp().toString())));
    }

    @Data
    public static class LogInjectRequest {
        private String level;
        private String service;
        private String message;
        private List<String> stack;
    }
}

