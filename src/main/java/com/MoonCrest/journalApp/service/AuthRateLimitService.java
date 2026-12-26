package com.MoonCrest.journalApp.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class AuthRateLimitService {

    private static final DefaultRedisScript<Long> INCREMENT_WINDOW =
            new DefaultRedisScript<>("""
                    local count = redis.call('INCR', KEYS[1])
                    if count == 1 then
                        redis.call('PEXPIRE', KEYS[1], ARGV[1])
                    end
                    return count
                    """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final int maxAttempts;
    private final Duration window;

    public AuthRateLimitService(
            StringRedisTemplate redisTemplate,
            @Value("${security.rate-limit.auth.max-attempts:10}")
            int maxAttempts,
            @Value("${security.rate-limit.auth.window:1m}")
            Duration window) {
        if (maxAttempts < 1 || window.toMillis() < 1) {
            throw new IllegalStateException(
                    "Authentication rate-limit settings must be positive"
            );
        }

        this.redisTemplate = redisTemplate;
        this.maxAttempts = maxAttempts;
        this.window = window;
    }

    public boolean tryAcquire(String path, String remoteAddress) {
        String redisKey = "journalflow:auth-rate-limit:"
                + digest(path + ":" + remoteAddress);
        Long count = redisTemplate.execute(
                INCREMENT_WINDOW,
                List.of(redisKey),
                Long.toString(window.toMillis())
        );
        if (count == null) {
            throw new IllegalStateException(
                    "Redis did not return an authentication rate-limit count"
            );
        }
        return count <= maxAttempts;
    }

    public long retryAfterSeconds() {
        return Math.max(1, window.toSeconds());
    }

    private String digest(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    exception
            );
        }
    }
}
