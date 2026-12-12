package com.example.expensesplit.service;

import com.example.expensesplit.dto.request.ExpenseSplitRequest;
import com.example.expensesplit.enums.SplitMethod;
import com.example.expensesplit.exception.InvalidExpenseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpenseSplitCalculatorTest {

    private ExpenseSplitCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ExpenseSplitCalculator(new CurrencyAmountService());
    }

    @Test
    void equalSplitDistributesRemainderByParticipantId() {
        UUID firstId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID secondId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID thirdId = UUID.fromString("00000000-0000-0000-0000-000000000003");

        List<ExpenseSplitCalculator.CalculatedShare> shares = calculator.calculate(
                new BigDecimal("10.00"),
                "USD",
                SplitMethod.EQUAL,
                List.of(
                        new ExpenseSplitRequest(thirdId, null, null),
                        new ExpenseSplitRequest(firstId, null, null),
                        new ExpenseSplitRequest(secondId, null, null)
                )
        );

        assertEquals(new BigDecimal("3.34"), amountFor(shares, firstId));
        assertEquals(new BigDecimal("3.33"), amountFor(shares, secondId));
        assertEquals(new BigDecimal("3.33"), amountFor(shares, thirdId));
        assertEquals(new BigDecimal("10.00"), total(shares));
    }

    @Test
    void percentageSplitUsesLargestRemainderThenParticipantId() {
        UUID firstId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID secondId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID thirdId = UUID.fromString("00000000-0000-0000-0000-000000000003");

        List<ExpenseSplitCalculator.CalculatedShare> shares = calculator.calculate(
                new BigDecimal("0.01"),
                "USD",
                SplitMethod.PERCENTAGE,
                List.of(
                        new ExpenseSplitRequest(thirdId, null, new BigDecimal("33.3333")),
                        new ExpenseSplitRequest(secondId, null, new BigDecimal("33.3333")),
                        new ExpenseSplitRequest(firstId, null, new BigDecimal("33.3334"))
                )
        );

        assertEquals(new BigDecimal("0.01"), amountFor(shares, firstId));
        assertEquals(new BigDecimal("0.00"), amountFor(shares, secondId));
        assertEquals(new BigDecimal("0.00"), amountFor(shares, thirdId));
        assertEquals(new BigDecimal("0.01"), total(shares));
    }

    @Test
    void exactSplitRequiresExactCurrencyScaleAndTotal() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        assertThrows(InvalidExpenseException.class, () -> calculator.calculate(
                new BigDecimal("1.00"),
                "USD",
                SplitMethod.EXACT,
                List.of(
                        new ExpenseSplitRequest(firstId, new BigDecimal("0.50"), null),
                        new ExpenseSplitRequest(secondId, new BigDecimal("0.499"), null)
                )
        ));
        assertThrows(InvalidExpenseException.class, () -> calculator.calculate(
                new BigDecimal("1.00"),
                "USD",
                SplitMethod.EXACT,
                List.of(
                        new ExpenseSplitRequest(firstId, new BigDecimal("0.40"), null),
                        new ExpenseSplitRequest(secondId, new BigDecimal("0.40"), null)
                )
        ));
    }

    @Test
    void rejectsDuplicateParticipantsAndInvalidPercentageTotal() {
        UUID userId = UUID.randomUUID();

        assertThrows(InvalidExpenseException.class, () -> calculator.calculate(
                new BigDecimal("10.00"),
                "USD",
                SplitMethod.EQUAL,
                List.of(
                        new ExpenseSplitRequest(userId, null, null),
                        new ExpenseSplitRequest(userId, null, null)
                )
        ));
        assertThrows(InvalidExpenseException.class, () -> calculator.calculate(
                new BigDecimal("10.00"),
                "USD",
                SplitMethod.PERCENTAGE,
                List.of(new ExpenseSplitRequest(userId, null, new BigDecimal("99.00")))
        ));
    }

    private static BigDecimal amountFor(List<ExpenseSplitCalculator.CalculatedShare> shares, UUID userId) {
        return shares.stream()
                .filter(share -> share.userId().equals(userId))
                .findFirst()
                .orElseThrow()
                .amount();
    }

    private static BigDecimal total(List<ExpenseSplitCalculator.CalculatedShare> shares) {
        return shares.stream()
                .map(ExpenseSplitCalculator.CalculatedShare::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
