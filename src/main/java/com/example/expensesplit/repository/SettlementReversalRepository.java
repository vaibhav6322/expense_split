package com.example.expensesplit.repository;

import com.example.expensesplit.entity.SettlementReversal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SettlementReversalRepository extends JpaRepository<SettlementReversal, UUID> {

    boolean existsBySettlement_Id(UUID settlementId);
}
