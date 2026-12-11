package com.example.expensesplit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "expense_reversals")
public class ExpenseReversal {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id", nullable = false, updatable = false)
    private Expense expense;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reversed_by_user_id", nullable = false, updatable = false)
    private UserAccount reversedBy;

    @Column(nullable = false, length = 500, updatable = false)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ExpenseReversal() {
    }

    public ExpenseReversal(UUID id, Expense expense, UserAccount reversedBy, String reason) {
        this.id = Objects.requireNonNull(id, "id");
        this.expense = Objects.requireNonNull(expense, "expense");
        this.groupId = expense.getGroup().getId();
        this.reversedBy = Objects.requireNonNull(reversedBy, "reversedBy");
        this.reason = Objects.requireNonNull(reason, "reason");
    }

    @PrePersist
    private void setCreatedAtIfMissing() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Expense getExpense() {
        return expense;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UserAccount getReversedBy() {
        return reversedBy;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
