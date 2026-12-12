package com.example.expensesplit.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SettlementResponse(
        UUID id,
        UUID groupId,
        UUID payingUserId,
        String payingDisplayName,
        UUID receivingUserId,
        String receivingDisplayName,
        UUID recordedByUserId,
        BigDecimal amount,
        String currencyCode,
        Instant settledAt,
        Instant createdAt,
        boolean reversed
) {
}
