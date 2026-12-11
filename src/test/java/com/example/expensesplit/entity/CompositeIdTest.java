package com.example.expensesplit.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CompositeIdTest {

    @Test
    void groupMemberIdsCompareBothParts() {
        UUID groupId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        GroupMemberId first = new GroupMemberId(groupId, userId);
        GroupMemberId equal = new GroupMemberId(groupId, userId);
        GroupMemberId differentMember = new GroupMemberId(groupId, UUID.randomUUID());

        assertEquals(first, equal);
        assertEquals(first.hashCode(), equal.hashCode());
        assertNotEquals(first, differentMember);
    }

    @Test
    void expenseShareIdsCompareBothParts() {
        UUID expenseId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ExpenseShareId first = new ExpenseShareId(expenseId, userId);
        ExpenseShareId equal = new ExpenseShareId(expenseId, userId);
        ExpenseShareId differentExpense = new ExpenseShareId(UUID.randomUUID(), userId);

        assertEquals(first, equal);
        assertEquals(first.hashCode(), equal.hashCode());
        assertNotEquals(first, differentExpense);
    }
}
