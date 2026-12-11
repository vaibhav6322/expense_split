package com.example.expensesplit.config;

import com.example.expensesplit.dto.response.AuthResponse;
import com.example.expensesplit.entity.UserAccount;
import com.example.expensesplit.security.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtTokenServiceTest {

    @Test
    void issuesSignedTokenWithUserSubjectAndExpiry() {
        JwtConfiguration configuration = new JwtConfiguration();
        SecretKey key = configuration.jwtSecretKey(
                Base64.getEncoder().encodeToString(new byte[32])
        );
        JwtEncoder encoder = configuration.jwtEncoder(key);
        JwtDecoder decoder = configuration.jwtDecoder(key);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        JwtTokenService tokenService = new JwtTokenService(
                encoder,
                Clock.fixed(now, ZoneOffset.UTC),
                Duration.ofMinutes(15),
                "expense-split-test"
        );
        UserAccount user = new UserAccount(
                UUID.randomUUID(),
                "alice@example.com",
                "encoded-password",
                "Alice"
        );

        AuthResponse response = tokenService.issueFor(user);
        var decoded = decoder.decode(response.accessToken());

        assertEquals(user.getId().toString(), decoded.getSubject());
        assertEquals(user.getEmail(), decoded.getClaimAsString("email"));
        assertEquals(now.plus(Duration.ofMinutes(15)), decoded.getExpiresAt());
        assertEquals(now.plus(Duration.ofMinutes(15)), response.expiresAt());
    }
}
