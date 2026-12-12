package com.example.expensesplit.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record MemberBalanceResponse(
        UUID userId,
        String displayName,
        BigDecimal netBalance
) {
}
