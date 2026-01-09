package com.example.agent.util;

import com.example.agent.model.LogRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SignatureUtilTest {

    @Test
    void sameMessageAndStackYieldsIdenticalSignature() {
        List<String> stack = Arrays.asList(
            "com.example.Service.method1(Service.java:10)",
            "com.example.Service.method2(Service.java:20)",
            "com.example.Service.method3(Service.java:30)"
        );

        LogRecord record1 = LogRecord.builder()
            .timestamp(Instant.now())
            .level("ERROR")
            .service("api")
            .message("Database connection failed")
            .stack(stack)
            .build();

        LogRecord record2 = LogRecord.builder()
            .timestamp(Instant.now())
            .level("ERROR")
            .service("api")
            .message("Database connection failed")
            .stack(stack)
            .build();

        String sig1 = SignatureUtil.computeSignature(record1);
        String sig2 = SignatureUtil.computeSignature(record2);

        assertEquals(sig1, sig2);
        assertNotNull(sig1);
        assertEquals(64, sig1.length()); // SHA-256 hex string length
    }

    @Test
    void differentMessagesYieldDifferentSignatures() {
        LogRecord record1 = LogRecord.builder()
            .message("Error A")
            .stack(Arrays.asList("Stack1"))
            .build();

        LogRecord record2 = LogRecord.builder()
            .message("Error B")
            .stack(Arrays.asList("Stack1"))
            .build();

        String sig1 = SignatureUtil.computeSignature(record1);
        String sig2 = SignatureUtil.computeSignature(record2);

        assertNotEquals(sig1, sig2);
    }

    @Test
    void onlyTop3StackFramesUsed() {
        List<String> stack1 = Arrays.asList("Frame1", "Frame2", "Frame3", "Frame4");
        List<String> stack2 = Arrays.asList("Frame1", "Frame2", "Frame3", "Frame5");

        LogRecord record1 = LogRecord.builder()
            .message("Error")
            .stack(stack1)
            .build();

        LogRecord record2 = LogRecord.builder()
            .message("Error")
            .stack(stack2)
            .build();

        String sig1 = SignatureUtil.computeSignature(record1);
        String sig2 = SignatureUtil.computeSignature(record2);

        assertEquals(sig1, sig2);
    }
}

