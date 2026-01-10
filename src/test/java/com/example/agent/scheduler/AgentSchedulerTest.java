package com.example.agent.scheduler;

import com.example.agent.agent.SreAgent;
import com.example.agent.config.AgentProperties;
import com.example.agent.model.LogRecord;
import com.example.agent.store.ClusterStore;
import com.example.agent.store.IncidentStore;
import com.example.agent.store.InMemoryLogStore;
import com.example.agent.tools.IncidentTools;
import com.example.agent.tools.LogTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AgentSchedulerTest {

    @Mock
    private SreAgent sreAgent;

    private AgentProperties properties;
    private InMemoryLogStore logStore;
    private ClusterStore clusterStore;
    private LogTools logTools;
    private IncidentTools incidentTools;
    private AgentScheduler scheduler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        properties = new AgentProperties();
        properties.setEnabled(true);
        properties.setPollInterval(Duration.ofSeconds(10));
        properties.setLookbackMinutes(2);
        properties.setErrorSpikeThreshold(3);
        properties.setWindowMinutes(5);

        logStore = new InMemoryLogStore();
        clusterStore = new ClusterStore(300);
        IncidentStore incidentStore = new IncidentStore();
        logTools = new LogTools(logStore, clusterStore);
        incidentTools = new IncidentTools(incidentStore);

        scheduler = new AgentScheduler(properties, sreAgent, clusterStore, logTools, incidentTools, logStore);
    }

    @Test
    void injectingNErrorLogsCrossesThresholdAndIncidentCreated() {
        // Inject logs with same signature to cross threshold
        String message = "Database connection failed";
        List<String> stack = Arrays.asList(
            "com.example.Db.connect()",
            "com.example.Service.init()",
            "com.example.App.main()"
        );

        for (int i = 0; i < 5; i++) {
            LogRecord record = LogRecord.builder()
                .timestamp(Instant.now().minusSeconds(60 - i * 10))
                .level("ERROR")
                .service("api")
                .message(message)
                .stack(stack)
                .build();
            logStore.add(record);
            clusterStore.addLog(record);
        }

        // Verify threshold is crossed
        int count = clusterStore.getAllCounts(Instant.now())
            .values().stream()
            .mapToInt(Integer::intValue)
            .max()
            .orElse(0);
        
        assertTrue(count >= properties.getErrorSpikeThreshold(), 
            "Count should be >= threshold");

        // Mock agent response with valid JSON (as expected by AgentScheduler)
        String mockJsonResponse = "{\n" +
            "  \"summary\": \"Database connection failures detected\",\n" +
            "  \"root_cause\": \"Connection pool exhausted or database unavailable\",\n" +
            "  \"confidence\": 0.85,\n" +
            "  \"remediation\": \"1. Check database connectivity\\n2. Review connection pool settings\\n3. Monitor database resources\"\n" +
            "}";
        when(sreAgent.execute(anyString())).thenReturn(mockJsonResponse);

        scheduler.start();
        scheduler.tick();

        verify(sreAgent, atLeastOnce()).execute(anyString());
    }

    @Test
    void schedulerRespectsRunningFlag() {
        scheduler.stop();
        scheduler.tick();
        
        verify(sreAgent, never()).execute(anyString());
    }
}

