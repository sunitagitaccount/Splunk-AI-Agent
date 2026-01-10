package com.example.agent.store;

import com.example.agent.model.LogRecord;
import com.example.agent.util.SignatureUtil;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Component
public class InMemoryLogStore {
    private final List<LogRecord> logs = new CopyOnWriteArrayList<>();

    public void add(LogRecord record) {
        logs.add(record);
    }

    public List<LogRecord> search(String level, String service, String text, int lookbackMinutes) {
        Instant cutoff = Instant.now().minusSeconds(lookbackMinutes * 60L);
        
        return logs.stream()
            .filter(log -> log.getTimestamp().isAfter(cutoff))
            .filter(log -> level == null || level.isEmpty() || level.equalsIgnoreCase(log.getLevel()))
            .filter(log -> service == null || service.isEmpty() || service.equals(log.getService()))
            .filter(log -> text == null || text.isEmpty() || 
                (log.getMessage() != null && log.getMessage().contains(text)) ||
                (log.getStack() != null && log.getStack().stream().anyMatch(s -> s.contains(text))))
            .collect(Collectors.toList());
    }

    public LogRecord findBySignature(String signature, int lookbackMinutes) {
        Instant cutoff = Instant.now().minusSeconds(lookbackMinutes * 60L);
        return logs.stream()
            .filter(log -> log.getTimestamp().isAfter(cutoff))
            .filter(log -> signature.equals(SignatureUtil.computeSignature(log)))
            .findFirst()
            .orElse(null);
    }

    public List<LogRecord> getAll() {
        return new ArrayList<>(logs);
    }

    public void clear() {
        logs.clear();
    }
}

