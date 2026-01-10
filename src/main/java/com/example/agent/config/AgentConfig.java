package com.example.agent.config;

import com.example.agent.agent.SreAgent;
import com.example.agent.store.ClusterStore;
import com.example.agent.store.InMemoryLogStore;
import com.example.agent.store.IncidentStore;
import com.example.agent.tools.IncidentTools;
import com.example.agent.tools.LogTools;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
public class AgentConfig {
    @Value("${llm.ollama.host}")
    private String ollamaHost;

    @Value("${llm.ollama.model}")
    private String ollamaModel;

    @Value("${llm.ollama.timeout-seconds:300}")
    private int timeoutSeconds;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OllamaChatModel.builder()
            .baseUrl(ollamaHost)
            .modelName(ollamaModel)
            .temperature(0.3)
            .timeout(Duration.ofSeconds(timeoutSeconds))
            .build();
    }

    @Bean
    public ClusterStore clusterStore(AgentProperties properties) {
        return new ClusterStore(properties.getWindowMinutes() * 60L);
    }

    @Bean
    public LogTools logTools(InMemoryLogStore logStore, ClusterStore clusterStore) {
        return new LogTools(logStore, clusterStore);
    }

    @Bean
    public IncidentTools incidentTools(IncidentStore incidentStore) {
        return new IncidentTools(incidentStore);
    }

    @Bean
    public SreAgent sreAgent(ChatLanguageModel chatLanguageModel) {
        return new SreAgent(chatLanguageModel);
    }
}

