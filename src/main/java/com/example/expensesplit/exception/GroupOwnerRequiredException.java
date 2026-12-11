package com.example.expensesplit.exception;

public class GroupOwnerRequiredException extends RuntimeException {

    public GroupOwnerRequiredException() {
        super("Only the group creator can manage membership.");
    }
}
