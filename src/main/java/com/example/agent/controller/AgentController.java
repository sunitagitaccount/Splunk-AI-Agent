package com.example.agent.controller;

import com.example.agent.scheduler.AgentScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/agent")
@RequiredArgsConstructor
public class AgentController {
    private final AgentScheduler scheduler;

    @GetMapping("/status")
    public Mono<ResponseEntity<Map<String, Object>>> status() {
        return Mono.just(ResponseEntity.ok(Map.of("running", scheduler.isRunning())));
    }

    @PostMapping("/start")
    public Mono<ResponseEntity<Map<String, String>>> start() {
        scheduler.start();
        return Mono.just(ResponseEntity.ok(Map.of("status", "started")));
    }

    @PostMapping("/stop")
    public Mono<ResponseEntity<Map<String, String>>> stop() {
        scheduler.stop();
        return Mono.just(ResponseEntity.ok(Map.of("status", "stopped")));
    }
}

