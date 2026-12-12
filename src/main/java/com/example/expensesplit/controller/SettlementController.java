package com.example.expensesplit.controller;

import com.example.expensesplit.dto.request.RecordSettlementRequest;
import com.example.expensesplit.dto.request.ReverseRecordRequest;
import com.example.expensesplit.dto.response.SettlementResponse;
import com.example.expensesplit.security.CurrentUserId;
import com.example.expensesplit.service.SettlementService;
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
@RequestMapping("/api/v1/groups/{groupId}/settlements")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @PostMapping
    public ResponseEntity<SettlementResponse> recordSettlement(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId,
            @Valid @RequestBody RecordSettlementRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(settlementService.recordSettlement(userId, groupId, request));
    }

    @GetMapping
    public List<SettlementResponse> listSettlements(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId
    ) {
        return settlementService.listSettlements(userId, groupId);
    }

    @DeleteMapping("/{settlementId}")
    public SettlementResponse reverseSettlement(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId,
            @PathVariable UUID settlementId,
            @Valid @RequestBody ReverseRecordRequest request
    ) {
        return settlementService.reverseSettlement(userId, groupId, settlementId, request);
    }
}
