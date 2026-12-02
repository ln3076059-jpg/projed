package com.hospital.repository;

import com.hospital.entity.AssociationRuleEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AssociationRuleRepository extends JpaRepository<AssociationRuleEntity, Long> {
    Page<AssociationRuleEntity> findByMiningRunIdOrderByLiftDescConfidenceDesc(Long miningRunId, Pageable pageable);

    @Query("SELECT r FROM AssociationRuleEntity r WHERE r.miningRunId = :runId AND (" +
           ":q = '' OR LOWER(r.antecedentNames) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(r.consequentNames) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(r.evidenceStatus, '')) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.lift DESC, r.confidence DESC")
    Page<AssociationRuleEntity> searchByRunId(@Param("runId") Long runId, @Param("q") String q, Pageable pageable);

    List<AssociationRuleEntity> findByMiningRunIdOrderByLiftDescConfidenceDesc(Long miningRunId);
    List<AssociationRuleEntity> findByMiningRunId(Long miningRunId);

    @Query("SELECT DISTINCT r FROM AssociationRuleEntity r LEFT JOIN FETCH r.items WHERE r.miningRunId = :runId")
    List<AssociationRuleEntity> findByMiningRunIdWithItems(@Param("runId") Long runId);
}
