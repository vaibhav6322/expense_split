package com.example.expensesplit.service;

import com.example.expensesplit.dto.request.ExpenseSplitRequest;
import com.example.expensesplit.enums.SplitMethod;
import com.example.expensesplit.exception.InvalidExpenseException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ExpenseSplitCalculator {

    private final CurrencyAmountService currencyAmountService;

    public ExpenseSplitCalculator(CurrencyAmountService currencyAmountService) {
        this.currencyAmountService = currencyAmountService;
    }

    public List<CalculatedShare> calculate(
            BigDecimal totalAmount,
            String currencyCode,
            SplitMethod splitMethod,
            List<ExpenseSplitRequest> requestedSplits
    ) {
        if (splitMethod == null) {
            throw new InvalidExpenseException("splitMethod is required.");
        }
        if (requestedSplits == null || requestedSplits.isEmpty()) {
            throw new InvalidExpenseException("At least one split participant is required.");
        }
        BigDecimal total = currencyAmountService.requireCurrencyAmount(totalAmount, currencyCode, "totalAmount");
        if (total.signum() <= 0) {
            throw new InvalidExpenseException("totalAmount must be greater than zero.");
        }
        requireUniqueParticipants(requestedSplits);

        return switch (splitMethod) {
            case EQUAL -> equalShares(total, currencyCode, requestedSplits);
            case EXACT -> exactShares(total, currencyCode, requestedSplits);
            case PERCENTAGE -> percentageShares(total, currencyCode, requestedSplits);
        };
    }

    private List<CalculatedShare> equalShares(
            BigDecimal total,
            String currencyCode,
            List<ExpenseSplitRequest> requests
    ) {
        requireInputs(requests, SplitMethod.EQUAL, request -> request.amount() == null && request.percentage() == null);
        int fractionDigits = currencyAmountService.fractionDigits(currencyCode);
        BigInteger totalUnits = total.movePointRight(fractionDigits).toBigIntegerExact();
        BigInteger[] quotientAndRemainder = totalUnits.divideAndRemainder(BigInteger.valueOf(requests.size()));
        List<UUID> orderedIds = requests.stream()
                .map(ExpenseSplitRequest::userId)
                .sorted()
                .toList();
        Map<UUID, Integer> extraUnitIndex = indexById(orderedIds);

        return requests.stream()
                .map(request -> {
                    BigInteger units = quotientAndRemainder[0];
                    if (extraUnitIndex.get(request.userId()) < quotientAndRemainder[1].intValueExact()) {
                        units = units.add(BigInteger.ONE);
                    }
                    return new CalculatedShare(
                            request.userId(),
                            new BigDecimal(units, fractionDigits),
                            null
                    );
                })
                .toList();
    }

    private List<CalculatedShare> exactShares(
            BigDecimal total,
            String currencyCode,
            List<ExpenseSplitRequest> requests
    ) {
        requireInputs(requests, SplitMethod.EXACT, request -> request.amount() != null && request.percentage() == null);
        List<CalculatedShare> shares = requests.stream()
                .map(request -> new CalculatedShare(
                        request.userId(),
                        currencyAmountService.requireCurrencyAmount(
                                request.amount(),
                                currencyCode,
                                "split amount"
                        ),
                        null
                ))
                .toList();
        if (shares.stream().anyMatch(share -> share.amount().signum() < 0)) {
            throw new InvalidExpenseException("Split amounts cannot be negative.");
        }
        BigDecimal sum = shares.stream()
                .map(CalculatedShare::amount)
                .reduce(BigDecimal.ZERO.setScale(total.scale()), BigDecimal::add);
        if (sum.compareTo(total) != 0) {
            throw new InvalidExpenseException("Exact split amounts must add up to totalAmount.");
        }
        return shares;
    }

    private List<CalculatedShare> percentageShares(
            BigDecimal total,
            String currencyCode,
            List<ExpenseSplitRequest> requests
    ) {
        requireInputs(
                requests,
                SplitMethod.PERCENTAGE,
                request -> request.amount() == null && request.percentage() != null
        );
        for (ExpenseSplitRequest request : requests) {
            BigDecimal percentage = request.percentage();
            if (percentage.signum() < 0
                    || percentage.compareTo(new BigDecimal("100")) > 0
                    || percentage.stripTrailingZeros().scale() > 4
                    || percentage.precision() > 7) {
                throw new InvalidExpenseException("Each percentage must be between 0 and 100 with at most 4 decimals.");
            }
        }
        BigDecimal percentageTotal = requests.stream()
                .map(ExpenseSplitRequest::percentage)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (percentageTotal.compareTo(new BigDecimal("100")) != 0) {
            throw new InvalidExpenseException("Percentage split values must add up to 100.");
        }

        int fractionDigits = currencyAmountService.fractionDigits(currencyCode);
        List<PercentageShare> shares = requests.stream()
                .map(request -> {
                    BigDecimal raw = total.multiply(request.percentage()).movePointLeft(2);
                    BigDecimal rounded = raw.setScale(fractionDigits, RoundingMode.DOWN);
                    return new PercentageShare(request.userId(), request.percentage(), raw, rounded);
                })
                .collect(Collectors.toCollection(ArrayList::new));
        BigDecimal roundedTotal = shares.stream()
                .map(PercentageShare::amount)
                .reduce(BigDecimal.ZERO.setScale(fractionDigits), BigDecimal::add);
        int remainingUnits = total.subtract(roundedTotal)
                .movePointRight(fractionDigits)
                .intValueExact();

        List<PercentageShare> remainderOrder = shares.stream()
                .sorted(Comparator.comparing(PercentageShare::fractionalRemainder).reversed()
                        .thenComparing(PercentageShare::userId))
                .toList();
        Map<UUID, Integer> additionalUnitRecipients = indexById(
                remainderOrder.subList(0, Math.min(remainingUnits, remainderOrder.size())).stream()
                        .map(PercentageShare::userId)
                        .toList()
        );

        return shares.stream()
                .map(share -> new CalculatedShare(
                        share.userId(),
                        additionalUnitRecipients.containsKey(share.userId())
                                ? share.amount().add(BigDecimal.ONE.movePointLeft(fractionDigits))
                                : share.amount(),
                        share.percentage()
                ))
                .toList();
    }

    private static void requireUniqueParticipants(List<ExpenseSplitRequest> requests) {
        HashSet<UUID> participantIds = new HashSet<>();
        for (ExpenseSplitRequest request : requests) {
            if (request == null || request.userId() == null) {
                throw new InvalidExpenseException("Each split participant must have a userId.");
            }
            if (!participantIds.add(request.userId())) {
                throw new InvalidExpenseException("A user can appear only once in an expense split.");
            }
        }
    }

    private static void requireInputs(
            List<ExpenseSplitRequest> requests,
            SplitMethod method,
            Function<ExpenseSplitRequest, Boolean> valid
    ) {
        if (requests.stream().anyMatch(request -> !valid.apply(request))) {
            throw new InvalidExpenseException("Split inputs do not match the " + method + " split method.");
        }
    }

    private static Map<UUID, Integer> indexById(List<UUID> ids) {
        return java.util.stream.IntStream.range(0, ids.size())
                .boxed()
                .collect(Collectors.toMap(ids::get, Function.identity()));
    }

    public record CalculatedShare(UUID userId, BigDecimal amount, BigDecimal percentage) {
    }

    private record PercentageShare(UUID userId, BigDecimal percentage, BigDecimal raw, BigDecimal amount) {
        private BigDecimal fractionalRemainder() {
            return raw.subtract(amount);
        }
    }
}
