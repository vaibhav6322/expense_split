package com.example.expensesplit.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RecordSettlementRequest(
        @NotNull
        UUID payingUserId,
        @NotNull
        UUID receivingUserId,
        @NotNull
        @Positive
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount,
        Instant settledAt
) {
}
