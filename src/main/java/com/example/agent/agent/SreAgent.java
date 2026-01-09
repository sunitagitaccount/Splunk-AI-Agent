package com.example.agent.agent;

import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SreAgent {
    private final ChatLanguageModel chatLanguageModel;

    public String execute(String instruction) {
        try {
            return chatLanguageModel.generate(instruction);
        } catch (Exception e) {
            throw new RuntimeException("Error calling LLM: " + e.getMessage(), e);
        }
    }
}

