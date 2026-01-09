package com.example.agent.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class LogRecord {
    private Instant timestamp;
    private String level;
    private String service;
    private String traceId;
    private String message;
    private List<String> stack;
}

