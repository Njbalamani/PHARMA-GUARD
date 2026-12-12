package com.pharmaguard.api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limiter. Uses Redis when available and transparently falls
 * back to an in-process window when Redis is unreachable, so a cache outage
 * cannot take down authentication.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;
    private final Map<String, Window> localWindows = new ConcurrentHashMap<>();

    public boolean allow(String key, int limit, int windowSeconds) {
        long bucket = Instant.now().getEpochSecond() / windowSeconds;
        String redisKey = "pharmaguard:ratelimit:" + key + ":" + bucket;
        try {
            Long count = redisTemplate.opsForValue().increment(redisKey);
            if (count != null && count == 1L) {
                redisTemplate.expire(redisKey, java.time.Duration.ofSeconds(windowSeconds + 5L));
            }
            if (count != null) {
                return count <= limit;
            }
        } catch (Exception ex) {
            log.debug("Redis rate limiter unavailable, using local fallback: {}", ex.getMessage());
        }
        Window window = localWindows.compute(key, (k, existing) -> {
            if (existing == null || existing.bucket != bucket) {
                return new Window(bucket, 1);
            }
            existing.count++;
            return existing;
        });
        if (localWindows.size() > 5000) {
            localWindows.entrySet().removeIf(entry -> entry.getValue().bucket < bucket - 2);
        }
        return window.count <= limit;
    }

    private static final class Window {
        private final long bucket;
        private int count;

        private Window(long bucket, int count) {
            this.bucket = bucket;
            this.count = count;
        }
    }
}
