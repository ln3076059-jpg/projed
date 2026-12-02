package com.hospital.repository;

import com.hospital.entity.RawPrescription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RawPrescriptionRepository extends JpaRepository<RawPrescription, Long> {
    long countByDatasetId(Long datasetId);
    List<RawPrescription> findByDatasetId(Long datasetId);
    Page<RawPrescription> findByDatasetId(Long datasetId, Pageable pageable);
    void deleteByDatasetId(Long datasetId);
}
