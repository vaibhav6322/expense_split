package com.example.expensesplit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ExpenseShareId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "expense_id", nullable = false)
    private UUID expenseId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    protected ExpenseShareId() {
    }

    public ExpenseShareId(UUID expenseId, UUID userId) {
        this.expenseId = Objects.requireNonNull(expenseId, "expenseId");
        this.userId = Objects.requireNonNull(userId, "userId");
    }

    public UUID getExpenseId() {
        return expenseId;
    }

    public UUID getUserId() {
        return userId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ExpenseShareId that)) {
            return false;
        }
        return Objects.equals(expenseId, that.expenseId)
                && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(expenseId, userId);
    }
}
