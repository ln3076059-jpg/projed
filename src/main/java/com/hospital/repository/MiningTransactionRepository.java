package com.hospital.repository;

import com.hospital.entity.MiningTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MiningTransactionRepository extends JpaRepository<MiningTransaction, Long> {
    @Query("SELECT DISTINCT mt FROM MiningTransaction mt LEFT JOIN FETCH mt.items " +
           "WHERE mt.datasetId = :datasetId AND mt.transactionMethod = :method AND mt.splitSet = :splitSet")
    List<MiningTransaction> findWithItemsByDatasetAndMethodAndSplit(
            @Param("datasetId") Long datasetId,
            @Param("method") String method,
            @Param("splitSet") String splitSet);

    @Query("SELECT DISTINCT mt FROM MiningTransaction mt LEFT JOIN FETCH mt.items " +
           "WHERE mt.datasetId = :datasetId AND mt.transactionMethod = :method")
    List<MiningTransaction> findWithItemsByDatasetAndMethod(
            @Param("datasetId") Long datasetId,
            @Param("method") String method);

    @Query("SELECT DISTINCT mt FROM MiningTransaction mt LEFT JOIN FETCH mt.items " +
           "WHERE mt.preprocessingRunId = :prId AND mt.transactionMethod = :method AND mt.splitSet = :splitSet")
    List<MiningTransaction> findWithItemsByPreprocessingRunAndMethodAndSplit(
            @Param("prId") Long preprocessingRunId,
            @Param("method") String method,
            @Param("splitSet") String splitSet);

    @Query("SELECT DISTINCT mt FROM MiningTransaction mt LEFT JOIN FETCH mt.items " +
           "WHERE mt.preprocessingRunId = :prId AND mt.transactionMethod = :method")
    List<MiningTransaction> findWithItemsByPreprocessingRunAndMethod(
            @Param("prId") Long preprocessingRunId,
            @Param("method") String method);

    @Query("SELECT COUNT(mt) FROM MiningTransaction mt WHERE mt.datasetId = :datasetId " +
           "AND (:prId IS NULL OR mt.preprocessingRunId = :prId) AND mt.splitSet = :splitSet")
    long countByDatasetAndPrAndSplit(
            @Param("datasetId") Long datasetId,
            @Param("prId") Long preprocessingRunId,
            @Param("splitSet") String splitSet);

    @Query("SELECT mt FROM MiningTransaction mt WHERE mt.datasetId = :datasetId AND mt.transactionMethod = :method " +
           "AND (:splitSet = '' OR mt.splitSet = :splitSet) " +
           "AND (:q = '' OR LOWER(mt.transactionCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR CAST(mt.subjectId AS string) LIKE CONCAT('%', :q, '%') " +
           "OR CAST(mt.hadmId AS string) LIKE CONCAT('%', :q, '%')) ORDER BY mt.id ASC")
    Page<MiningTransaction> searchTransactions(
            @Param("datasetId") Long datasetId,
            @Param("method") String method,
            @Param("splitSet") String splitSet,
            @Param("q") String q,
            Pageable pageable);

    @Query("SELECT mt FROM MiningTransaction mt LEFT JOIN FETCH mt.items WHERE mt.id = :id")
    Optional<MiningTransaction> findByIdWithItems(@Param("id") Long id);

    Page<MiningTransaction> findByDatasetIdAndTransactionMethod(Long datasetId, String transactionMethod, Pageable pageable);
    Page<MiningTransaction> findByDatasetId(Long datasetId, Pageable pageable);
    long countByDatasetIdAndTransactionMethod(Long datasetId, String transactionMethod);
    long countByDatasetIdAndTransactionMethodAndSplitSet(Long datasetId, String transactionMethod, String splitSet);
    void deleteByDatasetIdAndTransactionMethod(Long datasetId, String transactionMethod);
}
