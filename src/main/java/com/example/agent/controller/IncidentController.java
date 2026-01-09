package com.example.agent.controller;

import com.example.agent.model.Incident;
import com.example.agent.store.IncidentStore;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/incidents")
@RequiredArgsConstructor
public class IncidentController {
    private final IncidentStore incidentStore;

    @GetMapping
    public Mono<ResponseEntity<List<Incident>>> getAll() {
        return Mono.just(ResponseEntity.ok(incidentStore.getAll()));
    }
}

