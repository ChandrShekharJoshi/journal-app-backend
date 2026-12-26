package com.MoonCrest.journalApp.service;

import com.MoonCrest.journalApp.Entity.RefreshToken;
import com.MoonCrest.journalApp.exception.InvalidRefreshTokenException;
import com.MoonCrest.journalApp.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final MongoTemplate mongoTemplate;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration refreshTokenLifetime;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            MongoTemplate mongoTemplate,
            @Value("${jwt.refresh-expiration-ms:1209600000}")
            long refreshExpirationMs) {

        this.refreshTokenRepository = refreshTokenRepository;
        this.mongoTemplate = mongoTemplate;
        if (refreshExpirationMs <= 0) {
            throw new IllegalStateException(
                    "jwt.refresh-expiration-ms must be greater than zero"
            );
        }
        this.refreshTokenLifetime =
                Duration.ofMillis(refreshExpirationMs);
    }

    public RefreshToken create(String userName) {
        String rawToken = generateRawToken();
        String tokenHash = hash(rawToken);
        Instant expiresAt = Instant.now().plus(refreshTokenLifetime);

        RefreshToken refreshToken =
                new RefreshToken(tokenHash, userName, expiresAt);

        refreshTokenRepository.save(refreshToken);
        refreshToken.setRawToken(rawToken);
        return refreshToken;
    }

    public RefreshToken rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }

        Instant now = Instant.now();
        Query activeTokenQuery = Query.query(
                Criteria.where("tokenHash").is(hash(rawToken))
                        .and("expiresAt").gt(now)
                        .and("revokedAt").is(null)
        );
        Update revoke = new Update().set("revokedAt", now);
        RefreshToken existing = mongoTemplate.findAndModify(
                activeTokenQuery,
                revoke,
                FindAndModifyOptions.options().returnNew(false),
                RefreshToken.class
        );

        if (existing == null) {
            throw new InvalidRefreshTokenException();
        }

        return create(existing.getUserName());
    }

    public void revoke(String rawToken) {
        refreshTokenRepository
                .findByTokenHash(hash(rawToken))
                .ifPresent(refreshToken -> {
                    if (refreshToken.getRevokedAt() == null) {
                        refreshToken.setRevokedAt(Instant.now());
                        refreshTokenRepository.save(refreshToken);
                    }
                });
    }

    public void revokeAllForUser(String userName) {
        Instant now = Instant.now();
        refreshTokenRepository.findByUserName(userName)
                .forEach(refreshToken -> {
                    if (refreshToken.getRevokedAt() == null) {
                        refreshToken.setRevokedAt(now);
                        refreshTokenRepository.save(refreshToken);
                    }
                });
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");
            byte[] hashed =
                    digest.digest(
                            rawToken.getBytes(StandardCharsets.UTF_8)
                    );
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hashed);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Unable to hash refresh token",
                    exception
            );
        }
    }

    public String rawToken(RefreshToken refreshToken) {
        return refreshToken.getRawToken();
    }
}
