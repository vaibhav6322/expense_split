package com.example.expensesplit.controller;

import com.example.expensesplit.dto.request.CreateExpenseRequest;
import com.example.expensesplit.dto.request.ReverseRecordRequest;
import com.example.expensesplit.dto.response.ExpenseResponse;
import com.example.expensesplit.security.CurrentUserId;
import com.example.expensesplit.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/groups/{groupId}/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    public ResponseEntity<ExpenseResponse> createExpense(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId,
            @Valid @RequestBody CreateExpenseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(expenseService.createExpense(userId, groupId, request));
    }

    @GetMapping
    public List<ExpenseResponse> listExpenses(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId
    ) {
        return expenseService.listExpenses(userId, groupId);
    }

    @DeleteMapping("/{expenseId}")
    public ExpenseResponse reverseExpense(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId,
            @PathVariable UUID expenseId,
            @Valid @RequestBody ReverseRecordRequest request
    ) {
        return expenseService.reverseExpense(userId, groupId, expenseId, request);
    }
}
