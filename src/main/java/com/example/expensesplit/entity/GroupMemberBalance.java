package com.example.expensesplit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;

@Entity
@Immutable
@Table(name = "group_member_balances")
public class GroupMemberBalance {

    @EmbeddedId
    private GroupMemberId id;

    @Column(name = "net_balance", nullable = false, insertable = false, updatable = false)
    private BigDecimal netBalance;

    protected GroupMemberBalance() {
    }

    public GroupMemberId getId() {
        return id;
    }

    public BigDecimal getNetBalance() {
        return netBalance;
    }
}
