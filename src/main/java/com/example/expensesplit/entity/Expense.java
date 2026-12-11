package com.example.expensesplit.entity;

import com.example.expensesplit.enums.SplitMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "expenses",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_expenses_id_group",
                columnNames = {"id", "group_id"}
        )
)
public class Expense {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, updatable = false)
    private ExpenseGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payer_user_id", nullable = false, updatable = false)
    private UserAccount payer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false, updatable = false)
    private UserAccount createdBy;

    @Column(nullable = false, length = 500, updatable = false)
    private String description;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "split_method", nullable = false, length = 20, updatable = false)
    private SplitMethod splitMethod;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Expense() {
    }

    public Expense(
            UUID id,
            ExpenseGroup group,
            UserAccount payer,
            UserAccount createdBy,
            String description,
            BigDecimal totalAmount,
            SplitMethod splitMethod,
            Instant occurredAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.group = Objects.requireNonNull(group, "group");
        this.payer = Objects.requireNonNull(payer, "payer");
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy");
        this.description = Objects.requireNonNull(description, "description");
        this.totalAmount = Objects.requireNonNull(totalAmount, "totalAmount");
        this.splitMethod = Objects.requireNonNull(splitMethod, "splitMethod");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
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

    public ExpenseGroup getGroup() {
        return group;
    }

    public UserAccount getPayer() {
        return payer;
    }

    public UserAccount getCreatedBy() {
        return createdBy;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public SplitMethod getSplitMethod() {
        return splitMethod;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
