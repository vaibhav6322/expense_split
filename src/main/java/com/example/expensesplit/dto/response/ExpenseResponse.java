package com.example.expensesplit.dto.response;

import com.example.expensesplit.enums.SplitMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ExpenseResponse(
        UUID id,
        UUID groupId,
        UUID payerUserId,
        String payerDisplayName,
        UUID createdByUserId,
        String description,
        BigDecimal totalAmount,
        String currencyCode,
        SplitMethod splitMethod,
        Instant occurredAt,
        Instant createdAt,
        boolean reversed,
        List<ExpenseShareResponse> splits
) {
}
