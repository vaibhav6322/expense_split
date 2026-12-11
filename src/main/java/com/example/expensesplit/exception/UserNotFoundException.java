package com.example.expensesplit.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException() {
        super("Registered user not found.");
    }
}
