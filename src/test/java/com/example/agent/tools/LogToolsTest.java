package com.example.agent.tools;

import com.example.agent.model.LogRecord;
import com.example.agent.store.ClusterStore;
import com.example.agent.store.InMemoryLogStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogToolsTest {

    private InMemoryLogStore logStore;
    private ClusterStore clusterStore;
    private LogTools logTools;

    @BeforeEach
    void setUp() {
        logStore = new InMemoryLogStore();
        clusterStore = new ClusterStore(300); // 5 minutes
        logTools = new LogTools(logStore, clusterStore);

        // Seed with test data
        logStore.add(LogRecord.builder()
            .timestamp(Instant.now().minusSeconds(30))
            .level("ERROR")
            .service("api")
            .message("Database timeout")
            .stack(Arrays.asList("com.example.Db.connect()"))
            .build());

        logStore.add(LogRecord.builder()
            .timestamp(Instant.now().minusSeconds(20))
            .level("INFO")
            .service("api")
            .message("Request processed")
            .build());

        logStore.add(LogRecord.builder()
            .timestamp(Instant.now().minusSeconds(10))
            .level("ERROR")
            .service("worker")
            .message("Queue full")
            .build());
    }

    @Test
    void filtersByLevel() {
        String result = logTools.searchLogs("level=ERROR lookback=5");
        assertTrue(result.contains("ERROR"));
        assertTrue(result.contains("Database timeout") || result.contains("Queue full"));
    }

    @Test
    void filtersByService() {
        String result = logTools.searchLogs("service=api lookback=5");
        assertTrue(result.contains("api"));
        assertTrue(result.contains("Database timeout") || result.contains("Request processed"));
    }

    @Test
    void filtersByText() {
        String result = logTools.searchLogs("text=timeout lookback=5");
        assertTrue(result.contains("timeout"));
    }

    @Test
    void returnsNoLogsWhenNoMatch() {
        String result = logTools.searchLogs("level=WARN lookback=5");
        assertTrue(result.contains("No logs found") || result.contains("Found 0"));
    }
}

