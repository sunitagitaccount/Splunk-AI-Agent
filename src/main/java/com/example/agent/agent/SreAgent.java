package com.example.agent.agent;

import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SreAgent {
    private final ChatLanguageModel chatLanguageModel;
    private static final int MAX_RETRIES = 2;
    private static final long RETRY_DELAY_MS = 5000; // 5 seconds between retries

    public String execute(String instruction) {
        return executeWithRetry(instruction, 0);
    }
    
    private String executeWithRetry(String instruction, int attempt) {
        try {
            String response = chatLanguageModel.generate(instruction);
            return response;
        } catch (Exception e) {
            boolean isTimeout = e.getMessage() != null && 
                (e.getMessage().contains("timeout") || e.getMessage().contains("Timeout") || 
                 e.getCause() != null && (e.getCause().getMessage() != null && 
                 (e.getCause().getMessage().contains("timeout") || e.getCause().getMessage().contains("Timeout"))));
            
            // Retry on timeout if we haven't exceeded max retries
            if (isTimeout && attempt < MAX_RETRIES) {
                log.warn("LLM call timed out (attempt {}), retrying after {}ms...", attempt + 1, RETRY_DELAY_MS);
                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
                return executeWithRetry(instruction, attempt + 1);
            }
            
            throw new RuntimeException("Error calling LLM: " + e.getMessage(), e);
        }
    }
}

