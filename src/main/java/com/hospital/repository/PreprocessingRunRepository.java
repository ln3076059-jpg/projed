package com.hospital.repository;

import com.hospital.entity.PreprocessingRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PreprocessingRunRepository extends JpaRepository<PreprocessingRun, Long> {
    List<PreprocessingRun> findByDatasetIdOrderByCreatedAtDesc(Long datasetId);
    Optional<PreprocessingRun> findTopByDatasetIdOrderByCreatedAtDesc(Long datasetId);
    Optional<PreprocessingRun> findByRunCode(String runCode);
}
