package com.example.expensesplit.exception;

public class GroupNotFoundException extends RuntimeException {

    public GroupNotFoundException() {
        super("Group not found.");
    }
}
