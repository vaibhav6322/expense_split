package com.example.expensesplit.repository;

import com.example.expensesplit.entity.ExpenseGroup;
import com.example.expensesplit.entity.GroupMember;
import com.example.expensesplit.entity.GroupMemberId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GroupMemberRepository extends JpaRepository<GroupMember, GroupMemberId> {

    @Query("""
            select membership.group
            from GroupMember membership
            where membership.user.id = :userId
              and membership.leftAt is null
            order by membership.joinedAt desc
            """)
    List<ExpenseGroup> findActiveGroupsForUser(@Param("userId") UUID userId);

    @EntityGraph(attributePaths = "user")
    List<GroupMember> findAllById_GroupIdOrderByJoinedAtAsc(UUID groupId);

    @EntityGraph(attributePaths = "user")
    List<GroupMember> findAllById_GroupIdAndLeftAtIsNullOrderByJoinedAtAsc(UUID groupId);
}
