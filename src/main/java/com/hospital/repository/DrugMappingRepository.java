package com.hospital.repository;

import com.hospital.entity.DrugMapping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DrugMappingRepository extends JpaRepository<DrugMapping, Long> {
    List<DrugMapping> findByDatasetIdOrderByOccurrenceCountDesc(Long datasetId);
    Optional<DrugMapping> findByDatasetIdAndDrugCode(Long datasetId, String drugCode);
    void deleteByDatasetId(Long datasetId);

    @Query("SELECT d FROM DrugMapping d WHERE d.datasetId = :datasetId AND (" +
           "LOWER(d.canonicalName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(d.drugCode) LIKE LOWER(CONCAT('%', :q, '%'))) ORDER BY d.occurrenceCount DESC")
    Page<DrugMapping> searchByDataset(@Param("datasetId") Long datasetId, @Param("q") String q, Pageable pageable);
}
