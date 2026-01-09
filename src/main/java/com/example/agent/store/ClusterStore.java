package com.example.agent.store;

import com.example.agent.model.LogRecord;
import com.example.agent.util.RollingWindowCounter;
import com.example.agent.util.SignatureUtil;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClusterStore {
    private final Map<String, RollingWindowCounter> signatureCounters = new ConcurrentHashMap<>();
    private final Map<String, String> signatureToService = new ConcurrentHashMap<>();
    private final long windowSeconds;

    public ClusterStore(long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public void addLog(LogRecord record) {
        String signature = SignatureUtil.computeSignature(record);
        String service = record.getService() != null ? record.getService() : "unknown";
        
        signatureToService.putIfAbsent(signature, service);
        
        signatureCounters.computeIfAbsent(signature, 
            k -> new RollingWindowCounter(windowSeconds))
            .add(record.getTimestamp());
    }

    public int getCount(String signature, Instant now) {
        RollingWindowCounter counter = signatureCounters.get(signature);
        return counter != null ? counter.count(now) : 0;
    }

    public String getService(String signature) {
        return signatureToService.getOrDefault(signature, "unknown");
    }

    public Map<String, Integer> getAllCounts(Instant now) {
        Map<String, Integer> result = new ConcurrentHashMap<>();
        signatureCounters.forEach((sig, counter) -> {
            int count = counter.count(now);
            if (count > 0) {
                result.put(sig, count);
            }
        });
        return result;
    }

    public void clear() {
        signatureCounters.clear();
        signatureToService.clear();
    }
}

