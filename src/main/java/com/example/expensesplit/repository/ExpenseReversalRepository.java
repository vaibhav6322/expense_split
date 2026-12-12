package com.example.expensesplit.repository;

import com.example.expensesplit.entity.ExpenseReversal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ExpenseReversalRepository extends JpaRepository<ExpenseReversal, UUID> {

    boolean existsByExpense_Id(UUID expenseId);
}
