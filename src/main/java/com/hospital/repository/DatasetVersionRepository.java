package com.hospital.repository;

import com.hospital.entity.DatasetVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DatasetVersionRepository extends JpaRepository<DatasetVersion, Long> {
    List<DatasetVersion> findByDatasetIdOrderByCreatedAtDesc(Long datasetId);
    Optional<DatasetVersion> findTopByDatasetIdOrderByCreatedAtDesc(Long datasetId);
    Optional<DatasetVersion> findByDatasetIdAndVersionTag(Long datasetId, String versionTag);
}
