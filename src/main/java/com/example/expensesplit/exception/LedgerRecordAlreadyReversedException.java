package com.example.expensesplit.exception;

public class LedgerRecordAlreadyReversedException extends RuntimeException {

    public LedgerRecordAlreadyReversedException(String recordType) {
        super(recordType + " has already been reversed.");
    }
}
