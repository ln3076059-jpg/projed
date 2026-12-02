package com.hospital.repository;

import com.hospital.entity.SplitManifest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SplitManifestRepository extends JpaRepository<SplitManifest, Long> {
    List<SplitManifest> findByDatasetIdOrderByCreatedAtDesc(Long datasetId);
    Optional<SplitManifest> findByPreprocessingRunId(Long preprocessingRunId);
    Optional<SplitManifest> findTopByDatasetIdOrderByCreatedAtDesc(Long datasetId);
}
