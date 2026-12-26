package com.MoonCrest.journalApp;

import com.MoonCrest.journalApp.service.JwtService;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTests {

    private static final String VALID_SECRET =
            Base64.getUrlEncoder().withoutPadding().encodeToString(
                    "0123456789abcdef0123456789abcdef"
                            .getBytes(StandardCharsets.UTF_8)
            );

    @Test
    void generatesAndParsesTokenWithValidSecret() {
        JwtService jwtService = new JwtService(VALID_SECRET, 900_000);
        UserDetails user = User.withUsername("jwt-test-user")
                .password("unused")
                .roles("USER")
                .build();

        String token = jwtService.generateToken(user);

        assertEquals("jwt-test-user", jwtService.extractUsername(token));
        assertEquals(900, jwtService.getExpirationSeconds());
    }

    @Test
    void rejectsMissingMalformedOrWeakSecrets() {
        assertThrows(
                IllegalStateException.class,
                () -> new JwtService("", 900_000)
        );
        assertThrows(
                IllegalStateException.class,
                () -> new JwtService("not-base64", 900_000)
        );
        assertThrows(
                IllegalStateException.class,
                () -> new JwtService("c2hvcnQ=", 900_000)
        );
    }

    @Test
    void rejectsNonPositiveTokenLifetime() {
        assertThrows(
                IllegalStateException.class,
                () -> new JwtService(VALID_SECRET, 0)
        );
    }
}
