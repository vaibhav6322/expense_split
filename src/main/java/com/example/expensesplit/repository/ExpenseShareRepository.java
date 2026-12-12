package com.example.expensesplit.repository;

import com.example.expensesplit.entity.ExpenseShare;
import com.example.expensesplit.entity.ExpenseShareId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExpenseShareRepository extends JpaRepository<ExpenseShare, ExpenseShareId> {

    @EntityGraph(attributePaths = "user")
    List<ExpenseShare> findAllByExpense_IdOrderById_UserIdAsc(UUID expenseId);
}
