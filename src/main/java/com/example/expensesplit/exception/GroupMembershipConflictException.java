package com.example.expensesplit.exception;

public class GroupMembershipConflictException extends RuntimeException {

    public GroupMembershipConflictException(String message) {
        super(message);
    }
}
