package com.nightcode.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("nightcode")
public record NightCodeProperties(
        String apiKey,
        String model,
        int maxTokens
) {
}
