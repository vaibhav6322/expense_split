package com.example.expensesplit.service;

import com.example.expensesplit.dto.request.CreateExpenseRequest;
import com.example.expensesplit.dto.request.ExpenseSplitRequest;
import com.example.expensesplit.dto.request.ReverseRecordRequest;
import com.example.expensesplit.dto.response.ExpenseResponse;
import com.example.expensesplit.dto.response.ExpenseShareResponse;
import com.example.expensesplit.entity.Expense;
import com.example.expensesplit.entity.ExpenseGroup;
import com.example.expensesplit.entity.ExpenseReversal;
import com.example.expensesplit.entity.ExpenseShare;
import com.example.expensesplit.entity.GroupMember;
import com.example.expensesplit.entity.GroupMemberId;
import com.example.expensesplit.entity.UserAccount;
import com.example.expensesplit.exception.GroupNotFoundException;
import com.example.expensesplit.exception.InvalidExpenseException;
import com.example.expensesplit.exception.LedgerRecordAlreadyReversedException;
import com.example.expensesplit.exception.LedgerRecordNotFoundException;
import com.example.expensesplit.repository.ExpenseGroupRepository;
import com.example.expensesplit.repository.ExpenseRepository;
import com.example.expensesplit.repository.ExpenseReversalRepository;
import com.example.expensesplit.repository.ExpenseShareRepository;
import com.example.expensesplit.repository.GroupMemberRepository;
import com.example.expensesplit.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseGroupRepository expenseGroupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserAccountRepository userAccountRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseShareRepository expenseShareRepository;
    private final ExpenseReversalRepository expenseReversalRepository;
    private final ExpenseSplitCalculator expenseSplitCalculator;
    private final CurrencyAmountService currencyAmountService;

    public ExpenseService(
            ExpenseGroupRepository expenseGroupRepository,
            GroupMemberRepository groupMemberRepository,
            UserAccountRepository userAccountRepository,
            ExpenseRepository expenseRepository,
            ExpenseShareRepository expenseShareRepository,
            ExpenseReversalRepository expenseReversalRepository,
            ExpenseSplitCalculator expenseSplitCalculator,
            CurrencyAmountService currencyAmountService
    ) {
        this.expenseGroupRepository = expenseGroupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.userAccountRepository = userAccountRepository;
        this.expenseRepository = expenseRepository;
        this.expenseShareRepository = expenseShareRepository;
        this.expenseReversalRepository = expenseReversalRepository;
        this.expenseSplitCalculator = expenseSplitCalculator;
        this.currencyAmountService = currencyAmountService;
    }

    @Transactional
    public ExpenseResponse createExpense(UUID actorId, UUID groupId, CreateExpenseRequest request) {
        ExpenseGroup group = lockGroup(groupId);
        requireActiveGroupMember(actorId, groupId);
        Map<UUID, GroupMember> activeMembers = activeMembers(groupId);
        GroupMember payerMembership = requireActiveMember(activeMembers, request.payerUserId());
        List<ExpenseSplitCalculator.CalculatedShare> calculatedShares = expenseSplitCalculator.calculate(
                request.totalAmount(),
                group.getCurrencyCode(),
                request.splitMethod(),
                request.splits()
        );

        for (ExpenseSplitCalculator.CalculatedShare share : calculatedShares) {
            requireActiveMember(activeMembers, share.userId());
        }

        UserAccount creator = userAccountRepository.findById(actorId)
                .orElseThrow(GroupNotFoundException::new);
        Instant occurredAt = request.occurredAt() == null ? Instant.now() : request.occurredAt();
        Expense expense = expenseRepository.save(new Expense(
                UUID.randomUUID(),
                group,
                payerMembership.getUser(),
                creator,
                request.description().trim(),
                currencyAmountService.requireCurrencyAmount(
                        request.totalAmount(),
                        group.getCurrencyCode(),
                        "totalAmount"
                ),
                request.splitMethod(),
                occurredAt
        ));

        List<ExpenseShare> shares = calculatedShares.stream()
                .map(share -> new ExpenseShare(
                        expense,
                        activeMembers.get(share.userId()).getUser(),
                        share.amount(),
                        share.percentage()
                ))
                .toList();
        expenseShareRepository.saveAll(shares);
        expenseRepository.flush();
        expenseShareRepository.flush();
        return toResponse(expense, shares, false);
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listExpenses(UUID actorId, UUID groupId) {
        requireActiveGroupMember(actorId, groupId);
        return expenseRepository.findAllByGroup_IdOrderByOccurredAtDesc(groupId).stream()
                .map(expense -> toResponse(
                        expense,
                        expenseShareRepository.findAllByExpense_IdOrderById_UserIdAsc(expense.getId()),
                        expenseReversalRepository.existsByExpense_Id(expense.getId())
                ))
                .toList();
    }

    @Transactional
    public ExpenseResponse reverseExpense(
            UUID actorId,
            UUID groupId,
            UUID expenseId,
            ReverseRecordRequest request
    ) {
        ExpenseGroup group = lockGroup(groupId);
        requireActiveGroupMember(actorId, groupId);
        Map<UUID, GroupMember> activeMembers = activeMembers(groupId);
        Expense expense = expenseRepository.findByIdAndGroup_Id(expenseId, groupId)
                .orElseThrow(() -> new LedgerRecordNotFoundException("Expense"));
        if (expenseReversalRepository.existsByExpense_Id(expenseId)) {
            throw new LedgerRecordAlreadyReversedException("Expense");
        }
        UserAccount actor = activeMembers.get(actorId).getUser();
        expenseReversalRepository.save(new ExpenseReversal(
                UUID.randomUUID(),
                expense,
                actor,
                request.reason().trim()
        ));
        expenseReversalRepository.flush();
        return toResponse(
                expense,
                expenseShareRepository.findAllByExpense_IdOrderById_UserIdAsc(expenseId),
                true
        );
    }

    private ExpenseGroup lockGroup(UUID groupId) {
        return expenseGroupRepository.findByIdForUpdate(groupId)
                .orElseThrow(GroupNotFoundException::new);
    }

    private void requireActiveGroupMember(UUID userId, UUID groupId) {
        GroupMember member = groupMemberRepository.findById(new GroupMemberId(groupId, userId))
                .orElseThrow(GroupNotFoundException::new);
        if (!member.isActive()) {
            throw new GroupNotFoundException();
        }
    }

    private Map<UUID, GroupMember> activeMembers(UUID groupId) {
        return groupMemberRepository.findAllById_GroupIdAndLeftAtIsNullOrderByJoinedAtAsc(groupId).stream()
                .collect(Collectors.toMap(member -> member.getUser().getId(), Function.identity()));
    }

    private static GroupMember requireActiveMember(Map<UUID, GroupMember> activeMembers, UUID userId) {
        GroupMember member = activeMembers.get(userId);
        if (member == null) {
            throw new InvalidExpenseException("Payer and split participants must be active group members.");
        }
        return member;
    }

    private ExpenseResponse toResponse(Expense expense, List<ExpenseShare> shares, boolean reversed) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getGroup().getId(),
                expense.getPayer().getId(),
                expense.getPayer().getDisplayName(),
                expense.getCreatedBy().getId(),
                expense.getDescription(),
                currencyAmountService.requireCurrencyAmount(
                        expense.getTotalAmount(),
                        expense.getGroup().getCurrencyCode(),
                        "totalAmount"
                ),
                expense.getGroup().getCurrencyCode(),
                expense.getSplitMethod(),
                expense.getOccurredAt(),
                expense.getCreatedAt(),
                reversed,
                shares.stream()
                        .map(share -> new ExpenseShareResponse(
                                share.getUser().getId(),
                                share.getUser().getDisplayName(),
                                currencyAmountService.requireCurrencyAmount(
                                        share.getShareAmount(),
                                        expense.getGroup().getCurrencyCode(),
                                        "shareAmount"
                                ),
                                share.getPercentageValue()
                        ))
                        .toList()
        );
    }
}
