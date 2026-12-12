package com.example.expensesplit.service;

import com.example.expensesplit.dto.request.RecordSettlementRequest;
import com.example.expensesplit.dto.request.ReverseRecordRequest;
import com.example.expensesplit.dto.response.SettlementResponse;
import com.example.expensesplit.entity.ExpenseGroup;
import com.example.expensesplit.entity.GroupMember;
import com.example.expensesplit.entity.GroupMemberBalance;
import com.example.expensesplit.entity.GroupMemberId;
import com.example.expensesplit.entity.Settlement;
import com.example.expensesplit.entity.SettlementReversal;
import com.example.expensesplit.entity.UserAccount;
import com.example.expensesplit.exception.GroupNotFoundException;
import com.example.expensesplit.exception.InsufficientBalanceException;
import com.example.expensesplit.exception.InvalidExpenseException;
import com.example.expensesplit.exception.LedgerRecordAlreadyReversedException;
import com.example.expensesplit.exception.LedgerRecordNotFoundException;
import com.example.expensesplit.repository.ExpenseGroupRepository;
import com.example.expensesplit.repository.GroupMemberBalanceRepository;
import com.example.expensesplit.repository.GroupMemberRepository;
import com.example.expensesplit.repository.SettlementRepository;
import com.example.expensesplit.repository.SettlementReversalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SettlementService {

    private final ExpenseGroupRepository expenseGroupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupMemberBalanceRepository groupMemberBalanceRepository;
    private final SettlementRepository settlementRepository;
    private final SettlementReversalRepository settlementReversalRepository;
    private final CurrencyAmountService currencyAmountService;

    public SettlementService(
            ExpenseGroupRepository expenseGroupRepository,
            GroupMemberRepository groupMemberRepository,
            GroupMemberBalanceRepository groupMemberBalanceRepository,
            SettlementRepository settlementRepository,
            SettlementReversalRepository settlementReversalRepository,
            CurrencyAmountService currencyAmountService
    ) {
        this.expenseGroupRepository = expenseGroupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.groupMemberBalanceRepository = groupMemberBalanceRepository;
        this.settlementRepository = settlementRepository;
        this.settlementReversalRepository = settlementReversalRepository;
        this.currencyAmountService = currencyAmountService;
    }

    @Transactional
    public SettlementResponse recordSettlement(
            UUID actorId,
            UUID groupId,
            RecordSettlementRequest request
    ) {
        ExpenseGroup group = lockGroup(groupId);
        requireActiveGroupMember(actorId, groupId);
        Map<UUID, GroupMember> activeMembers = activeMembers(groupId);
        GroupMember actor = requireActiveMember(activeMembers, actorId);
        GroupMember payer = requireActiveMember(activeMembers, request.payingUserId());
        GroupMember receiver = requireActiveMember(activeMembers, request.receivingUserId());
        if (payer.getUser().getId().equals(receiver.getUser().getId())) {
            throw new InvalidExpenseException("Settlement payer and recipient must be different members.");
        }

        BigDecimal amount = currencyAmountService.requireCurrencyAmount(
                request.amount(),
                group.getCurrencyCode(),
                "settlement amount"
        );
        if (amount.signum() <= 0) {
            throw new InvalidExpenseException("Settlement amount must be greater than zero.");
        }

        GroupMemberBalance payerBalance = balance(groupId, payer.getUser().getId());
        GroupMemberBalance receiverBalance = balance(groupId, receiver.getUser().getId());
        if (payerBalance.getNetBalance().signum() >= 0
                || receiverBalance.getNetBalance().signum() <= 0
                || amount.compareTo(payerBalance.getNetBalance().negate()) > 0
                || amount.compareTo(receiverBalance.getNetBalance()) > 0) {
            throw new InsufficientBalanceException();
        }

        Settlement settlement = settlementRepository.save(new Settlement(
                UUID.randomUUID(),
                group,
                payer.getUser(),
                receiver.getUser(),
                actor.getUser(),
                amount,
                request.settledAt() == null ? Instant.now() : request.settledAt()
        ));
        settlementRepository.flush();
        return toResponse(settlement, false);
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> listSettlements(UUID actorId, UUID groupId) {
        requireActiveGroupMember(actorId, groupId);
        return settlementRepository.findAllByGroup_IdOrderBySettledAtDesc(groupId).stream()
                .map(settlement -> toResponse(
                        settlement,
                        settlementReversalRepository.existsBySettlement_Id(settlement.getId())
                ))
                .toList();
    }

    @Transactional
    public SettlementResponse reverseSettlement(
            UUID actorId,
            UUID groupId,
            UUID settlementId,
            ReverseRecordRequest request
    ) {
        lockGroup(groupId);
        requireActiveGroupMember(actorId, groupId);
        Map<UUID, GroupMember> activeMembers = activeMembers(groupId);
        GroupMember actor = requireActiveMember(activeMembers, actorId);
        Settlement settlement = settlementRepository.findByIdAndGroup_Id(settlementId, groupId)
                .orElseThrow(() -> new LedgerRecordNotFoundException("Settlement"));
        if (settlementReversalRepository.existsBySettlement_Id(settlementId)) {
            throw new LedgerRecordAlreadyReversedException("Settlement");
        }
        settlementReversalRepository.save(new SettlementReversal(
                UUID.randomUUID(),
                settlement,
                actor.getUser(),
                request.reason().trim()
        ));
        settlementReversalRepository.flush();
        return toResponse(settlement, true);
    }

    private ExpenseGroup lockGroup(UUID groupId) {
        return expenseGroupRepository.findByIdForUpdate(groupId)
                .orElseThrow(GroupNotFoundException::new);
    }

    private void requireActiveGroupMember(UUID actorId, UUID groupId) {
        GroupMember membership = groupMemberRepository.findById(new GroupMemberId(groupId, actorId))
                .orElseThrow(GroupNotFoundException::new);
        if (!membership.isActive()) {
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
            throw new InvalidExpenseException("Settlement participants must be active group members.");
        }
        return member;
    }

    private GroupMemberBalance balance(UUID groupId, UUID userId) {
        return groupMemberBalanceRepository.findById(new GroupMemberId(groupId, userId))
                .orElseThrow(() -> new IllegalStateException("Group member balance view returned no row."));
    }

    private SettlementResponse toResponse(Settlement settlement, boolean reversed) {
        ExpenseGroup group = settlement.getGroup();
        UserAccount payer = settlement.getPayingUser();
        UserAccount receiver = settlement.getReceivingUser();
        return new SettlementResponse(
                settlement.getId(),
                group.getId(),
                payer.getId(),
                payer.getDisplayName(),
                receiver.getId(),
                receiver.getDisplayName(),
                settlement.getRecordedBy().getId(),
                currencyAmountService.requireCurrencyAmount(
                        settlement.getAmount(),
                        group.getCurrencyCode(),
                        "settlement amount"
                ),
                group.getCurrencyCode(),
                settlement.getSettledAt(),
                settlement.getCreatedAt(),
                reversed
        );
    }
}
