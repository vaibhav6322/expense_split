package com.example.expensesplit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReverseRecordRequest(
        @NotBlank
        @Size(max = 500)
        String reason
) {
}
