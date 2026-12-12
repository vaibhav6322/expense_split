package com.example.expensesplit.repository;

import com.example.expensesplit.entity.GroupMemberBalance;
import com.example.expensesplit.entity.GroupMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GroupMemberBalanceRepository extends JpaRepository<GroupMemberBalance, GroupMemberId> {

    List<GroupMemberBalance> findAllById_GroupId(UUID groupId);
}
