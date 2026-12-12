package com.example.expensesplit.dto.response;

import java.util.List;
import java.util.UUID;

public record GroupBalancesResponse(
        UUID groupId,
        String currencyCode,
        List<MemberBalanceResponse> members
) {
}
