package com.example.expensesplit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateGroupRequest(
        @NotBlank
        @Size(max = 100)
        String name,
        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "must be a three-letter uppercase currency code")
        String currencyCode
) {
}
