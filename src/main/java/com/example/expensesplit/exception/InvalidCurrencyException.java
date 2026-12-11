package com.example.expensesplit.exception;

public class InvalidCurrencyException extends RuntimeException {

    public InvalidCurrencyException() {
        super("Currency code must identify a supported ISO 4217 currency.");
    }
}
