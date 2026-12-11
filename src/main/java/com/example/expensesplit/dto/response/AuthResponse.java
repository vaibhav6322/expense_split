package com.example.expensesplit.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AuthResponse(
        String tokenType,
        String accessToken,
        Instant expiresAt,
        UserSummary user
) {

    public record UserSummary(UUID id, String email, String displayName) {
    }
}
