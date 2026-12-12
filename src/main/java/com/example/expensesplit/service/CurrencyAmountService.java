package com.example.expensesplit.service;

import com.example.expensesplit.exception.InvalidCurrencyException;
import com.example.expensesplit.exception.InvalidExpenseException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

@Component
public class CurrencyAmountService {

    private static final int DATABASE_SCALE = 4;
    private static final int DATABASE_PRECISION = 19;

    public int fractionDigits(String currencyCode) {
        try {
            int digits = Currency.getInstance(currencyCode).getDefaultFractionDigits();
            if (digits < 0 || digits > DATABASE_SCALE) {
                throw new InvalidCurrencyException();
            }
            return digits;
        } catch (IllegalArgumentException exception) {
            throw new InvalidCurrencyException();
        }
    }

    public BigDecimal requireCurrencyAmount(BigDecimal amount, String currencyCode, String fieldName) {
        if (amount == null) {
            throw new InvalidExpenseException(fieldName + " is required.");
        }
        int fractionDigits = fractionDigits(currencyCode);
        BigDecimal normalized;
        try {
            normalized = amount.setScale(fractionDigits, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new InvalidExpenseException(
                    fieldName + " must not have more than " + fractionDigits + " decimal places."
            );
        }
        if (normalized.precision() > DATABASE_PRECISION
                || normalized.scale() > DATABASE_SCALE) {
            throw new InvalidExpenseException(fieldName + " exceeds the supported database precision.");
        }
        return normalized;
    }

    public BigDecimal roundDown(BigDecimal amount, String currencyCode) {
        return amount.setScale(fractionDigits(currencyCode), RoundingMode.DOWN);
    }
}
