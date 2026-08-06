package com.example.chatagent.mcp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "mcp.weather")
public record McpWeatherProperties(
        String baseUrl,
        String endpoint,
        Duration connectTimeout,
        Duration requestTimeout
) {
    public McpWeatherProperties {
        baseUrl = baseUrl == null ? "http://localhost:8081" : baseUrl;
        endpoint = endpoint == null ? "/mcp" : endpoint;
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(10) : connectTimeout;
        requestTimeout = requestTimeout == null ? Duration.ofSeconds(30) : requestTimeout;
    }
}
