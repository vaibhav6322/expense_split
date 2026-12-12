package com.example.expensesplit.service;

import com.example.expensesplit.dto.request.AddGroupMemberRequest;
import com.example.expensesplit.dto.request.CreateGroupRequest;
import com.example.expensesplit.dto.response.GroupDetailsResponse;
import com.example.expensesplit.dto.response.GroupMemberResponse;
import com.example.expensesplit.dto.response.GroupResponse;
import com.example.expensesplit.entity.ExpenseGroup;
import com.example.expensesplit.entity.GroupMember;
import com.example.expensesplit.entity.GroupMemberId;
import com.example.expensesplit.entity.UserAccount;
import com.example.expensesplit.exception.GroupMemberNotFoundException;
import com.example.expensesplit.exception.GroupMembershipConflictException;
import com.example.expensesplit.exception.GroupNotFoundException;
import com.example.expensesplit.exception.GroupOwnerRequiredException;
import com.example.expensesplit.exception.InvalidCurrencyException;
import com.example.expensesplit.exception.UserNotFoundException;
import com.example.expensesplit.repository.ExpenseGroupRepository;
import com.example.expensesplit.repository.GroupMemberRepository;
import com.example.expensesplit.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class GroupService {

    private final ExpenseGroupRepository expenseGroupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserAccountRepository userAccountRepository;

    public GroupService(
            ExpenseGroupRepository expenseGroupRepository,
            GroupMemberRepository groupMemberRepository,
            UserAccountRepository userAccountRepository
    ) {
        this.expenseGroupRepository = expenseGroupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public GroupDetailsResponse createGroup(UUID creatorId, CreateGroupRequest request) {
        UserAccount creator = userAccountRepository.findById(creatorId)
                .orElseThrow(UserNotFoundException::new);
        String currencyCode = validateCurrency(request.currencyCode());
        ExpenseGroup group = expenseGroupRepository.save(new ExpenseGroup(
                UUID.randomUUID(),
                request.name().trim(),
                currencyCode,
                creator
        ));
        GroupMember ownerMembership = groupMemberRepository.save(new GroupMember(group, creator));
        return details(group, List.of(ownerMembership));
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> listGroups(UUID userId) {
        return groupMemberRepository.findActiveGroupsForUser(userId).stream()
                .map(GroupService::toGroupResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupDetailsResponse getGroup(UUID userId, UUID groupId) {
        ExpenseGroup group = requireActiveGroupMember(userId, groupId);
        List<GroupMember> members = groupMemberRepository.findAllById_GroupIdOrderByJoinedAtAsc(groupId);
        return details(group, members);
    }

    @Transactional
    public GroupMemberResponse addMember(UUID actorId, UUID groupId, AddGroupMemberRequest request) {
        ExpenseGroup group = lockAndRequireGroupOwner(actorId, groupId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(UserNotFoundException::new);
        GroupMemberId membershipId = new GroupMemberId(groupId, user.getId());
        GroupMember membership = groupMemberRepository.findById(membershipId)
                .map(existing -> {
                    if (existing.isActive()) {
                        throw new GroupMembershipConflictException("User is already an active member.");
                    }
                    existing.reactivate();
                    return existing;
                })
                .orElseGet(() -> new GroupMember(group, user));

        return toMemberResponse(groupMemberRepository.save(membership));
    }

    @Transactional
    public void leaveGroup(UUID userId, UUID groupId) {
        ExpenseGroup group = expenseGroupRepository.findByIdForUpdate(groupId)
                .orElseThrow(GroupNotFoundException::new);
        requireActiveGroupMember(userId, groupId);
        if (group.getCreatedBy().getId().equals(userId)) {
            throw new GroupMembershipConflictException(
                    "The group creator cannot leave until group ownership transfer is supported."
            );
        }
        GroupMember membership = requireMembership(userId, groupId);
        membership.leave(Instant.now());
        groupMemberRepository.save(membership);
    }

    @Transactional
    public void removeMember(UUID actorId, UUID groupId, UUID userId) {
        ExpenseGroup group = lockAndRequireGroupOwner(actorId, groupId);
        if (group.getCreatedBy().getId().equals(userId)) {
            throw new GroupMembershipConflictException("The group creator cannot be removed.");
        }
        GroupMember membership = requireMembership(userId, groupId);
        membership.leave(Instant.now());
        groupMemberRepository.save(membership);
    }

    private ExpenseGroup lockAndRequireGroupOwner(UUID actorId, UUID groupId) {
        ExpenseGroup group = expenseGroupRepository.findByIdForUpdate(groupId)
                .orElseThrow(GroupNotFoundException::new);
        requireActiveGroupMember(actorId, groupId);
        if (!group.getCreatedBy().getId().equals(actorId)) {
            throw new GroupOwnerRequiredException();
        }
        return group;
    }

    private ExpenseGroup requireActiveGroupMember(UUID userId, UUID groupId) {
        GroupMember membership = groupMemberRepository.findById(new GroupMemberId(groupId, userId))
                .orElseThrow(GroupNotFoundException::new);
        if (!membership.isActive()) {
            throw new GroupNotFoundException();
        }
        return expenseGroupRepository.findById(groupId)
                .orElseThrow(GroupNotFoundException::new);
    }

    private GroupMember requireMembership(UUID userId, UUID groupId) {
        GroupMember membership = groupMemberRepository.findById(new GroupMemberId(groupId, userId))
                .orElseThrow(GroupMemberNotFoundException::new);
        if (!membership.isActive()) {
            throw new GroupMemberNotFoundException();
        }
        return membership;
    }

    private static String validateCurrency(String currencyCode) {
        try {
            Currency currency = Currency.getInstance(currencyCode);
            if (currency.getDefaultFractionDigits() < 0) {
                throw new InvalidCurrencyException();
            }
            return currency.getCurrencyCode();
        } catch (IllegalArgumentException exception) {
            throw new InvalidCurrencyException();
        }
    }

    private static GroupDetailsResponse details(ExpenseGroup group, List<GroupMember> members) {
        return new GroupDetailsResponse(
                toGroupResponse(group),
                members.stream().map(GroupService::toMemberResponse).toList()
        );
    }

    private static GroupResponse toGroupResponse(ExpenseGroup group) {
        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getCurrencyCode(),
                group.getCreatedBy().getId(),
                group.getCreatedAt()
        );
    }

    private static GroupMemberResponse toMemberResponse(GroupMember member) {
        UserAccount user = member.getUser();
        return new GroupMemberResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                member.getJoinedAt(),
                member.isActive()
        );
    }
}
