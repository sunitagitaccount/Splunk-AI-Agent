package com.example.agent.util;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class RollingWindowCounterTest {

    @Test
    void purgeLogicCorrect() {
        RollingWindowCounter counter = new RollingWindowCounter(60); // 60 second window

        Instant now = Instant.now();
        Instant old1 = now.minusSeconds(70);
        Instant old2 = now.minusSeconds(65);
        Instant recent1 = now.minusSeconds(30);
        Instant recent2 = now.minusSeconds(10);

        counter.add(old1);
        counter.add(old2);
        counter.add(recent1);
        counter.add(recent2);

        int count = counter.count(now);
        assertEquals(2, count); // Only recent1 and recent2 should remain
    }

    @Test
    void countIncreasesWithAdd() {
        RollingWindowCounter counter = new RollingWindowCounter(60);
        Instant now = Instant.now();

        counter.add(now.minusSeconds(10));
        counter.add(now.minusSeconds(5));
        counter.add(now);

        assertEquals(3, counter.count(now));
    }

    @Test
    void clearRemovesAll() {
        RollingWindowCounter counter = new RollingWindowCounter(60);
        Instant now = Instant.now();

        counter.add(now);
        counter.add(now);
        counter.clear();

        assertEquals(0, counter.count(now));
    }
}

