package com.example.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Data
@Component
@ConfigurationProperties(prefix = "agent")
public class AgentProperties {
    private boolean enabled = true;
    private Duration pollInterval = Duration.ofSeconds(10);
    private int lookbackMinutes = 2;
    private int windowMinutes = 5;
    private int errorSpikeThreshold = 12;
    private int minAlertIntervalMinutes = 5;
}

