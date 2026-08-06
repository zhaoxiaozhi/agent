package com.example.chatagent.api;

public record ChatRequest(
        String sessionId,
        String message
) {
}
