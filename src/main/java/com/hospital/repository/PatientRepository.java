package com.hospital.repository;

import com.hospital.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByPatientCode(String patientCode);

    @Query("SELECT p FROM Patient p WHERE :q = '' OR LOWER(p.patientCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(p.phone, '')) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(p.address, '')) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY p.id DESC")
    List<Patient> searchAll(@Param("q") String q);
}
