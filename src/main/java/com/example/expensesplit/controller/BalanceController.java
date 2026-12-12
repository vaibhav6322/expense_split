package com.example.expensesplit.controller;

import com.example.expensesplit.dto.response.GroupBalancesResponse;
import com.example.expensesplit.dto.response.SettlementSuggestionResponse;
import com.example.expensesplit.security.CurrentUserId;
import com.example.expensesplit.service.BalanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/groups/{groupId}")
public class BalanceController {

    private final BalanceService balanceService;

    public BalanceController(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    @GetMapping("/balances")
    public GroupBalancesResponse getBalances(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId
    ) {
        return balanceService.getBalances(userId, groupId);
    }

    @GetMapping("/settlement-suggestions")
    public List<SettlementSuggestionResponse> suggestSettlements(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId
    ) {
        return balanceService.suggestSettlements(userId, groupId);
    }
}
