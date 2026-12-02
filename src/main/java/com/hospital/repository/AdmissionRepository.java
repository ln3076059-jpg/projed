package com.hospital.repository;

import com.hospital.entity.Admission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    @Query("SELECT a FROM Admission a JOIN FETCH a.patient ORDER BY a.admissionDate DESC")
    List<Admission> findAllWithPatient();

    @Query("SELECT a FROM Admission a JOIN FETCH a.patient p WHERE :q = '' " +
           "OR LOWER(a.admissionCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(a.department) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(a.status) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY a.admissionDate DESC")
    List<Admission> searchWithPatient(@Param("q") String q);
}
