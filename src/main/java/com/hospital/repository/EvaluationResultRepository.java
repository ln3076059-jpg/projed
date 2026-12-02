package com.hospital.repository;

import com.hospital.entity.EvaluationResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface EvaluationResultRepository extends JpaRepository<EvaluationResult, Long> {
    @Query("SELECT e FROM EvaluationResult e WHERE e.miningRunId = :miningRunId ORDER BY e.evalScope ASC, e.kValue ASC")
    List<EvaluationResult> findByMiningRunIdOrderByEvalScopeAscKValueAsc(@Param("miningRunId") Long miningRunId);

    List<EvaluationResult> findAllByOrderByEvaluatedAtDesc();
    void deleteByMiningRunIdAndEvalScope(Long miningRunId, String evalScope);
}
