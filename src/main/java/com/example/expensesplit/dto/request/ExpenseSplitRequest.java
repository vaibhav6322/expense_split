package com.example.expensesplit.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record ExpenseSplitRequest(
        @NotNull
        UUID userId,
        @DecimalMin("0.0")
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount,
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        @Digits(integer = 3, fraction = 4)
        BigDecimal percentage
) {
}
