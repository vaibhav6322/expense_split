package com.example.expensesplit.exception;

public class PasswordTooLongException extends RuntimeException {

    public PasswordTooLongException() {
        super("Password must not exceed 72 UTF-8 bytes.");
    }
}
