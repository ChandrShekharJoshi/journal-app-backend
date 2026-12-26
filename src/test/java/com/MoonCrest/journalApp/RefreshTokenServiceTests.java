package com.MoonCrest.journalApp;

import com.MoonCrest.journalApp.Entity.RefreshToken;
import com.MoonCrest.journalApp.exception.InvalidRefreshTokenException;
import com.MoonCrest.journalApp.repository.RefreshTokenRepository;
import com.MoonCrest.journalApp.service.RefreshTokenService;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RefreshTokenServiceTests extends AbstractIntegrationTest {

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Test
    void rotateCreatesReplacementAndRejectsPreviousToken() {
        RefreshToken initial = refreshTokenService.create("rotation_user");
        String oldRawToken = refreshTokenService.rawToken(initial);

        RefreshToken replacement = refreshTokenService.rotate(oldRawToken);
        String newRawToken = refreshTokenService.rawToken(replacement);

        assertNotNull(newRawToken);
        assertNotEquals(oldRawToken, newRawToken);
        assertNotEquals(newRawToken, replacement.getTokenHash());
        assertNull(
                refreshTokenRepository
                        .findByTokenHash(replacement.getTokenHash())
                        .orElseThrow()
                        .getRawToken()
        );
        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotate(oldRawToken)
        );
    }

    @Test
    void concurrentRotationCanOnlySucceedOnce() throws Exception {
        RefreshToken initial = refreshTokenService.create("concurrent_user");
        String rawToken = refreshTokenService.rawToken(initial);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean> first = executor.submit(
                    () -> tryRotate(rawToken, ready, start)
            );
            Future<Boolean> second = executor.submit(
                    () -> tryRotate(rawToken, ready, start)
            );

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            assertNotEquals(
                    first.get(10, TimeUnit.SECONDS),
                    second.get(10, TimeUnit.SECONDS)
            );
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private boolean tryRotate(
            String rawToken,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            return false;
        }
        try {
            refreshTokenService.rotate(rawToken);
            return true;
        } catch (InvalidRefreshTokenException exception) {
            return false;
        }
    }

    @Test
    void revokeRejectsRefreshToken() {
        RefreshToken token = refreshTokenService.create("logout_user");
        String rawToken = refreshTokenService.rawToken(token);

        refreshTokenService.revoke(rawToken);

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotate(rawToken)
        );
    }

    @Test
    void rotateRejectsExpiredToken() {
        RefreshToken token = refreshTokenService.create("expired_user");
        String rawToken = refreshTokenService.rawToken(token);
        token.setExpiresAt(Instant.now().minusSeconds(1));
        refreshTokenRepository.save(token);

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotate(rawToken)
        );
    }

    @Test
    void rotateRejectsUnknownToken() {
        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotate("unknown-refresh-token")
        );
    }
}
