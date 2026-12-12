package com.example.expensesplit.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record SettlementSuggestionResponse(
        UUID payingUserId,
        String payingDisplayName,
        UUID receivingUserId,
        String receivingDisplayName,
        BigDecimal amount
) {
}
