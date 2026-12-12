package com.example.expensesplit.repository;

import com.example.expensesplit.entity.Expense;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    @EntityGraph(attributePaths = {"group", "payer", "createdBy"})
    List<Expense> findAllByGroup_IdOrderByOccurredAtDesc(UUID groupId);

    @EntityGraph(attributePaths = {"group", "payer", "createdBy"})
    Optional<Expense> findByIdAndGroup_Id(UUID id, UUID groupId);
}
