package com.example.expensesplit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
        name = "settlements",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_settlements_id_group",
                columnNames = {"id", "group_id"}
        )
)
public class Settlement {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, updatable = false)
    private ExpenseGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paying_user_id", nullable = false, updatable = false)
    private UserAccount payingUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiving_user_id", nullable = false, updatable = false)
    private UserAccount receivingUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by_user_id", nullable = false, updatable = false)
    private UserAccount recordedBy;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal amount;

    @Column(name = "settled_at", nullable = false, updatable = false)
    private Instant settledAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Settlement() {
    }

    public Settlement(
            UUID id,
            ExpenseGroup group,
            UserAccount payingUser,
            UserAccount receivingUser,
            UserAccount recordedBy,
            BigDecimal amount,
            Instant settledAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.group = Objects.requireNonNull(group, "group");
        this.payingUser = Objects.requireNonNull(payingUser, "payingUser");
        this.receivingUser = Objects.requireNonNull(receivingUser, "receivingUser");
        this.recordedBy = Objects.requireNonNull(recordedBy, "recordedBy");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.settledAt = Objects.requireNonNull(settledAt, "settledAt");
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

    public UserAccount getPayingUser() {
        return payingUser;
    }

    public UserAccount getReceivingUser() {
        return receivingUser;
    }

    public UserAccount getRecordedBy() {
        return recordedBy;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getSettledAt() {
        return settledAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
