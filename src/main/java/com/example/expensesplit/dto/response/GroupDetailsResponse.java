package com.example.expensesplit.dto.response;

import java.util.List;

public record GroupDetailsResponse(
        GroupResponse group,
        List<GroupMemberResponse> members
) {
}
