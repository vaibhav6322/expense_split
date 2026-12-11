package com.example.expensesplit.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroupMemberTest {

    @Test
    void leavingAndReactivatingPreservesMembershipIdentity() {
        UserAccount user = new UserAccount(
                UUID.randomUUID(),
                "member@example.com",
                "encoded-password",
                "Member"
        );
        ExpenseGroup group = new ExpenseGroup(
                UUID.randomUUID(),
                "Trip",
                "USD",
                user
        );
        GroupMember membership = new GroupMember(group, user);
        GroupMemberId originalId = membership.getId();

        membership.leave(Instant.parse("2026-01-01T00:00:00Z"));
        assertFalse(membership.isActive());

        membership.reactivate();

        assertTrue(membership.isActive());
        assertEquals(originalId, membership.getId());
    }
}
