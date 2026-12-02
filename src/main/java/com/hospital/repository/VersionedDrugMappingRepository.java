package com.hospital.repository;

import com.hospital.entity.VersionedDrugMapping;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VersionedDrugMappingRepository extends JpaRepository<VersionedDrugMapping, Long> {
    List<VersionedDrugMapping> findByPreprocessingRunIdOrderByOccurrenceCountDesc(Long preprocessingRunId);
    List<VersionedDrugMapping> findByDatasetIdOrderByOccurrenceCountDesc(Long datasetId);
}
