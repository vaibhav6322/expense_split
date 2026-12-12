package com.example.expensesplit.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "group_members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupMember {

    @EmbeddedId
    private GroupMemberId id;

    @MapsId("groupId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, updatable = false)
    private ExpenseGroup group;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private UserAccount user;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    public GroupMember(ExpenseGroup group, UserAccount user) {
        this.group = Objects.requireNonNull(group, "group");
        this.user = Objects.requireNonNull(user, "user");
        this.id = new GroupMemberId(group.getId(), user.getId());
    }

    @PrePersist
    private void setJoinedAtIfMissing() {
        if (joinedAt == null) {
            joinedAt = Instant.now();
        }
    }

    public void leave(Instant leftAt) {
        this.leftAt = Objects.requireNonNull(leftAt, "leftAt");
    }

    public void reactivate() {
        this.leftAt = null;
    }

    public boolean isActive() {
        return leftAt == null;
    }

}
