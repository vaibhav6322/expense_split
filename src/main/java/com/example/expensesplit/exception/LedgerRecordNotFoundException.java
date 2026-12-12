package com.example.expensesplit.exception;

public class LedgerRecordNotFoundException extends RuntimeException {

    public LedgerRecordNotFoundException(String recordType) {
        super(recordType + " not found.");
    }
}
