package com.hospital.repository;

import com.hospital.entity.DataQualityReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DataQualityReportRepository extends JpaRepository<DataQualityReport, Long> {
    Optional<DataQualityReport> findTopByDatasetIdOrderByCreatedAtDesc(Long datasetId);
    void deleteByDatasetId(Long datasetId);
}
