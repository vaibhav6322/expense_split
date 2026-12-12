package com.example.expensesplit.repository;

import com.example.expensesplit.entity.ExpenseGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseGroupRepository extends JpaRepository<ExpenseGroup, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select expenseGroup from ExpenseGroup expenseGroup where expenseGroup.id = :id")
    Optional<ExpenseGroup> findByIdForUpdate(@Param("id") UUID id);
}
