package com.example.expensesplit.dto.response;

import java.time.Instant;
import java.util.UUID;

public record GroupMemberResponse(
        UUID userId,
        String email,
        String displayName,
        Instant joinedAt,
        boolean active
) {
}
