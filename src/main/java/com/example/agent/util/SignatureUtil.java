package com.example.agent.util;

import com.example.agent.model.LogRecord;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.stream.Collectors;

public class SignatureUtil {
    private static final MessageDigest SHA256;

    static {
        try {
            SHA256 = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public static String computeSignature(LogRecord record) {
        String message = record.getMessage() != null ? record.getMessage() : "";
        String top3Stack = record.getStack() != null
                ? record.getStack().stream()
                    .limit(3)
                    .collect(Collectors.joining("\n"))
                : "";
        
        String combined = message + "\n" + top3Stack;
        
        synchronized (SHA256) {
            SHA256.reset();
            byte[] hash = SHA256.digest(combined.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}

