package com.example.expensesplit.dto.request;

import com.example.expensesplit.enums.SplitMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateExpenseRequest(
        @NotNull
        UUID payerUserId,
        @NotBlank
        @Size(max = 500)
        String description,
        @NotNull
        @Positive
        @Digits(integer = 15, fraction = 4)
        BigDecimal totalAmount,
        @NotNull
        SplitMethod splitMethod,
        @NotNull
        @Size(min = 1)
        List<@Valid ExpenseSplitRequest> splits,
        Instant occurredAt
) {
}
