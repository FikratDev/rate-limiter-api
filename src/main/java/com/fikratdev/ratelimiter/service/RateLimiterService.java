package com.fikratdev.ratelimiter.service;

import com.fikratdev.ratelimiter.dto.RateLimitResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redis;

    @Value("${rate-limiter.capacity:10}")
    private long capacity;

    @Value("${rate-limiter.window-seconds:60}")
    private long windowSeconds;

    private static final String KEY_PREFIX = "rl:";

    public RateLimitResponse consume(String clientId) {
        return process(clientId, true);
    }

    public RateLimitResponse check(String clientId) {
        return process(clientId, false);
    }

    private RateLimitResponse process(String clientId, boolean consume) {
        String key = KEY_PREFIX + clientId;
        Long current = redis.opsForValue().increment(key, consume ? 1 : 0);

        if (current == null) current = 0L;

        if (current == 1) {
            redis.expire(key, Duration.ofSeconds(windowSeconds));
        }

        Long ttl = redis.getExpire(key);
        long resetAfter = ttl != null && ttl > 0 ? ttl : windowSeconds;
        long remaining = Math.max(0, capacity - current);
        boolean allowed = current <= capacity;

        return new RateLimitResponse(clientId, allowed, remaining, resetAfter);
    }

    public void reset(String clientId) {
        redis.delete(KEY_PREFIX + clientId);
    }
}
