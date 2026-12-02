package com.hospital.repository;

import com.hospital.entity.Diagnosis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {
    List<Diagnosis> findByAdmissionId(Long admissionId);
}
