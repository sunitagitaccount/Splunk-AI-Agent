package com.example.agent.util;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

public class RollingWindowCounter {
    private final Deque<Instant> timestamps = new ArrayDeque<>();
    private final long windowSeconds;

    public RollingWindowCounter(long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public void add(Instant timestamp) {
        purgeOld(timestamp);
        timestamps.add(timestamp);
    }

    public int count(Instant now) {
        purgeOld(now);
        return timestamps.size();
    }

    private void purgeOld(Instant now) {
        long cutoff = now.minusSeconds(windowSeconds).getEpochSecond();
        Iterator<Instant> it = timestamps.iterator();
        while (it.hasNext()) {
            if (it.next().getEpochSecond() < cutoff) {
                it.remove();
            } else {
                break;
            }
        }
    }

    public void clear() {
        timestamps.clear();
    }
}

