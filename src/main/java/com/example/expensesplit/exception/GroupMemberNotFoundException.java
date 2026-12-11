package com.example.expensesplit.exception;

public class GroupMemberNotFoundException extends RuntimeException {

    public GroupMemberNotFoundException() {
        super("Active group member not found.");
    }
}
