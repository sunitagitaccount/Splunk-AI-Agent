package com.example.agent.tools;

import com.example.agent.model.LogRecord;
import com.example.agent.store.ClusterStore;
import com.example.agent.store.InMemoryLogStore;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class LogTools {
    private final InMemoryLogStore logStore;
    private final ClusterStore clusterStore;

    @Tool("Search logs with filters. Query format: 'level=ERROR service=api text=timeout lookback=5' (all optional)")
    public String searchLogs(String query) {
        Map<String, String> params = parseQuery(query);
        String level = params.getOrDefault("level", null);
        String service = params.getOrDefault("service", null);
        String text = params.getOrDefault("text", null);
        int lookback = Integer.parseInt(params.getOrDefault("lookback", "2"));

        List<LogRecord> results = logStore.search(level, service, text, lookback);
        
        if (results.isEmpty()) {
            return "No logs found matching criteria.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Found ").append(results.size()).append(" logs:\n");
        results.stream().limit(10).forEach(log -> {
            sb.append(String.format("[%s] %s/%s: %s\n", 
                log.getTimestamp(), log.getLevel(), log.getService(), log.getMessage()));
        });
        if (results.size() > 10) {
            sb.append("... and ").append(results.size() - 10).append(" more");
        }
        return sb.toString();
    }

    @Tool("Get error statistics. Spec format: 'minutes=2 groupBy=signature' or 'minutes=2 groupBy=service'")
    public String errorStats(String spec) {
        Map<String, String> params = parseQuery(spec);
        int minutes = Integer.parseInt(params.getOrDefault("minutes", "2"));
        String groupBy = params.getOrDefault("groupBy", "signature");

        Instant now = Instant.now();
        Map<String, Integer> counts = clusterStore.getAllCounts(now);

        if (counts.isEmpty()) {
            return "stats: no errors found";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("stats: ");
        
        if ("service".equals(groupBy)) {
            Map<String, Integer> serviceCounts = new HashMap<>();
            counts.forEach((sig, count) -> {
                String service = clusterStore.getService(sig);
                serviceCounts.merge(service, count, Integer::sum);
            });
            serviceCounts.forEach((svc, cnt) -> 
                sb.append(svc).append("=").append(cnt).append("; "));
        } else {
            counts.forEach((sig, cnt) -> 
                sb.append(sig.substring(0, Math.min(8, sig.length()))).append("=").append(cnt).append("; "));
        }

        return sb.toString();
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.trim().isEmpty()) {
            return params;
        }
        String[] parts = query.split("\\s+");
        for (String part : parts) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                String key = part.substring(0, eq).trim();
                String value = part.substring(eq + 1).trim();
                params.put(key.toLowerCase(), value);
            }
        }
        return params;
    }
}

