package com.example.agent.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class Incident {
    private String id;
    private String service;
    private String signature;
    private int countInWindow;
    private Instant createdAt;
    private String summary;
    private String rootCause;
    private double confidence;
    private String remediation;
    private List<String> citations;
}

