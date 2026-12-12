package com.example.expensesplit.repository;

import com.example.expensesplit.entity.Settlement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SettlementRepository extends JpaRepository<Settlement, UUID> {

    @EntityGraph(attributePaths = {"group", "payingUser", "receivingUser", "recordedBy"})
    List<Settlement> findAllByGroup_IdOrderBySettledAtDesc(UUID groupId);

    @EntityGraph(attributePaths = {"group", "payingUser", "receivingUser", "recordedBy"})
    Optional<Settlement> findByIdAndGroup_Id(UUID id, UUID groupId);
}
