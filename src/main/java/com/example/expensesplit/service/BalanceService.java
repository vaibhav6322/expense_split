package com.example.expensesplit.service;

import com.example.expensesplit.dto.response.GroupBalancesResponse;
import com.example.expensesplit.dto.response.MemberBalanceResponse;
import com.example.expensesplit.dto.response.SettlementSuggestionResponse;
import com.example.expensesplit.entity.ExpenseGroup;
import com.example.expensesplit.entity.GroupMember;
import com.example.expensesplit.entity.GroupMemberBalance;
import com.example.expensesplit.entity.GroupMemberId;
import com.example.expensesplit.exception.GroupNotFoundException;
import com.example.expensesplit.repository.ExpenseGroupRepository;
import com.example.expensesplit.repository.GroupMemberBalanceRepository;
import com.example.expensesplit.repository.GroupMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BalanceService {

    private final ExpenseGroupRepository expenseGroupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupMemberBalanceRepository groupMemberBalanceRepository;
    private final CurrencyAmountService currencyAmountService;

    public BalanceService(
            ExpenseGroupRepository expenseGroupRepository,
            GroupMemberRepository groupMemberRepository,
            GroupMemberBalanceRepository groupMemberBalanceRepository,
            CurrencyAmountService currencyAmountService
    ) {
        this.expenseGroupRepository = expenseGroupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.groupMemberBalanceRepository = groupMemberBalanceRepository;
        this.currencyAmountService = currencyAmountService;
    }

    @Transactional(readOnly = true)
    public GroupBalancesResponse getBalances(UUID actorId, UUID groupId) {
        ExpenseGroup group = requireActiveGroupMember(actorId, groupId);
        Map<UUID, GroupMember> members = allMembers(groupId);
        List<MemberBalanceResponse> balances = groupMemberBalanceRepository.findAllById_GroupId(groupId).stream()
                .map(balance -> toMemberBalance(balance, members, group.getCurrencyCode()))
                .sorted(Comparator.comparing(MemberBalanceResponse::displayName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(MemberBalanceResponse::userId))
                .toList();
        return new GroupBalancesResponse(groupId, group.getCurrencyCode(), balances);
    }

    @Transactional(readOnly = true)
    public List<SettlementSuggestionResponse> suggestSettlements(UUID actorId, UUID groupId) {
        ExpenseGroup group = requireActiveGroupMember(actorId, groupId);
        Map<UUID, GroupMember> members = allMembers(groupId);
        int fractionDigits = currencyAmountService.fractionDigits(group.getCurrencyCode());
        Comparator<Position> largestFirst = Comparator
                .comparing((Position position) -> position.amount().abs())
                .reversed()
                .thenComparing(Position::userId);
        PriorityQueue<Position> debtors = new PriorityQueue<>(largestFirst);
        PriorityQueue<Position> creditors = new PriorityQueue<>(largestFirst);

        for (GroupMemberBalance balance : groupMemberBalanceRepository.findAllById_GroupId(groupId)) {
            UUID userId = balance.getId().getUserId();
            GroupMember member = members.get(userId);
            if (member == null) {
                throw new IllegalStateException("Balance view contains a member without a membership record.");
            }
            BigDecimal net = currencyAmountService.requireCurrencyAmount(
                    balance.getNetBalance(),
                    group.getCurrencyCode(),
                    "netBalance"
            );
            if (net.signum() < 0) {
                debtors.add(new Position(userId, member.getUser().getDisplayName(), net.negate()));
            } else if (net.signum() > 0) {
                creditors.add(new Position(userId, member.getUser().getDisplayName(), net));
            }
        }

        List<SettlementSuggestionResponse> suggestions = new ArrayList<>();
        BigDecimal minorUnit = BigDecimal.ONE.movePointLeft(fractionDigits);
        while (!debtors.isEmpty() && !creditors.isEmpty()) {
            Position debtor = debtors.remove();
            Position creditor = creditors.remove();
            BigDecimal amount = debtor.amount().min(creditor.amount())
                    .setScale(fractionDigits);
            if (amount.signum() > 0) {
                suggestions.add(new SettlementSuggestionResponse(
                        debtor.userId(),
                        debtor.displayName(),
                        creditor.userId(),
                        creditor.displayName(),
                        amount
                ));
            }
            BigDecimal remainingDebt = debtor.amount().subtract(amount);
            BigDecimal remainingCredit = creditor.amount().subtract(amount);
            if (remainingDebt.compareTo(minorUnit) >= 0) {
                debtors.add(new Position(debtor.userId(), debtor.displayName(), remainingDebt));
            }
            if (remainingCredit.compareTo(minorUnit) >= 0) {
                creditors.add(new Position(creditor.userId(), creditor.displayName(), remainingCredit));
            }
        }
        return List.copyOf(suggestions);
    }

    private ExpenseGroup requireActiveGroupMember(UUID actorId, UUID groupId) {
        GroupMember membership = groupMemberRepository.findById(new GroupMemberId(groupId, actorId))
                .orElseThrow(GroupNotFoundException::new);
        if (!membership.isActive()) {
            throw new GroupNotFoundException();
        }
        return expenseGroupRepository.findById(groupId)
                .orElseThrow(GroupNotFoundException::new);
    }

    private Map<UUID, GroupMember> allMembers(UUID groupId) {
        return groupMemberRepository.findAllById_GroupIdOrderByJoinedAtAsc(groupId).stream()
                .collect(Collectors.toMap(member -> member.getUser().getId(), Function.identity()));
    }

    private MemberBalanceResponse toMemberBalance(
            GroupMemberBalance balance,
            Map<UUID, GroupMember> members,
            String currencyCode
    ) {
        UUID userId = balance.getId().getUserId();
        GroupMember member = members.get(userId);
        if (member == null) {
            throw new IllegalStateException("Balance view contains a member without a membership record.");
        }
        BigDecimal normalizedBalance = currencyAmountService.requireCurrencyAmount(
                balance.getNetBalance(),
                currencyCode,
                "netBalance"
        );
        return new MemberBalanceResponse(userId, member.getUser().getDisplayName(), normalizedBalance);
    }

    private record Position(UUID userId, String displayName, BigDecimal amount) {
    }
}
