package com.example.expensesplit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "expense_shares")
public class ExpenseShare {

    @EmbeddedId
    private ExpenseShareId id;

    @MapsId("expenseId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id", nullable = false, updatable = false)
    private Expense expense;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private UserAccount user;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "share_amount", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal shareAmount;

    @Column(name = "percentage_value", precision = 7, scale = 4, updatable = false)
    private BigDecimal percentageValue;

    protected ExpenseShare() {
    }

    public ExpenseShare(Expense expense, UserAccount user, BigDecimal shareAmount, BigDecimal percentageValue) {
        this.expense = Objects.requireNonNull(expense, "expense");
        this.user = Objects.requireNonNull(user, "user");
        this.id = new ExpenseShareId(expense.getId(), user.getId());
        this.groupId = expense.getGroup().getId();
        this.shareAmount = Objects.requireNonNull(shareAmount, "shareAmount");
        this.percentageValue = percentageValue;
    }

    public ExpenseShareId getId() {
        return id;
    }

    public Expense getExpense() {
        return expense;
    }

    public UserAccount getUser() {
        return user;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public BigDecimal getShareAmount() {
        return shareAmount;
    }

    public BigDecimal getPercentageValue() {
        return percentageValue;
    }
}
