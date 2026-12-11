package com.example.expensesplit.dto.response;

import java.time.Instant;
import java.util.UUID;

public record GroupResponse(
        UUID id,
        String name,
        String currencyCode,
        UUID createdByUserId,
        Instant createdAt
) {
}
