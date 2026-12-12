package com.example.expensesplit.exception;

public class InsufficientBalanceException extends RuntimeException {

    public InsufficientBalanceException() {
        super("Settlement amount exceeds the current debt between these members.");
    }
}
