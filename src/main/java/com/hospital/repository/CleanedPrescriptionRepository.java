package com.hospital.repository;

import com.hospital.entity.CleanedPrescription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CleanedPrescriptionRepository extends JpaRepository<CleanedPrescription, Long> {
    List<CleanedPrescription> findByDatasetIdAndIsValidTrue(Long datasetId);
    Page<CleanedPrescription> findByDatasetId(Long datasetId, Pageable pageable);
    long countByDatasetIdAndIsValidTrue(Long datasetId);
    void deleteByDatasetId(Long datasetId);
}
