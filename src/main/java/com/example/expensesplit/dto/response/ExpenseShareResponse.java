package com.example.expensesplit.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ExpenseShareResponse(
        UUID userId,
        String displayName,
        BigDecimal amount,
        BigDecimal percentage
) {
}
