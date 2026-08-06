package com.example.chatagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "agent")
public record AgentProperties(
        String baseUrl,
        String modelName,
        String embeddingModelName,
        Double temperature,
        Duration timeout,
        Integer memoryMaxMessages,
        Boolean ragEnabled,
        String documentsLocation,
        Integer maxSegmentSize,
        Integer maxOverlapSize,
        Integer embeddingBatchSize,
        Integer retrievalMaxResults,
        Double retrievalMinScore
) {
    public AgentProperties {
        baseUrl = baseUrl == null ? "http://localhost:11434" : baseUrl;
        modelName = modelName == null ? "qwen3:8b" : modelName;
        embeddingModelName = embeddingModelName == null ? "qwen3-embedding:0.6b" : embeddingModelName;
        temperature = temperature == null ? 0.7 : temperature;
        timeout = timeout == null ? Duration.ofSeconds(60) : timeout;
        memoryMaxMessages = memoryMaxMessages == null ? 20 : memoryMaxMessages;
        ragEnabled = ragEnabled == null || ragEnabled;
        documentsLocation = documentsLocation == null ? "classpath*:docs/**/*.*" : documentsLocation;
        maxSegmentSize = maxSegmentSize == null ? 200 : maxSegmentSize;
        maxOverlapSize = maxOverlapSize == null ? 100 : maxOverlapSize;
        embeddingBatchSize = embeddingBatchSize == null ? 8 : embeddingBatchSize;
        retrievalMaxResults = retrievalMaxResults == null ? 10 : retrievalMaxResults;
        retrievalMinScore = retrievalMinScore == null ? 0.3 : retrievalMinScore;

        if (maxSegmentSize <= 0) {
            throw new IllegalArgumentException("agent.max-segment-size 必须大于 0");
        }
        if (maxOverlapSize < 0 || maxOverlapSize >= maxSegmentSize) {
            throw new IllegalArgumentException("agent.max-overlap-size 必须大于等于 0 且小于 max-segment-size");
        }
        if (embeddingBatchSize <= 0) {
            throw new IllegalArgumentException("agent.embedding-batch-size 必须大于 0");
        }
    }
}
