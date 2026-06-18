package com.fikratdev.ratelimiter.dto;

public record RateLimitResponse(
        String clientId,
        boolean allowed,
        long remaining,
        long resetAfterSeconds
) {}
