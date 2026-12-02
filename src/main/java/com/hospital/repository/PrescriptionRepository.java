package com.hospital.repository;

import com.hospital.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    @Query("SELECT DISTINCT p FROM Prescription p " +
           "LEFT JOIN FETCH p.patient " +
           "LEFT JOIN FETCH p.admission " +
           "LEFT JOIN FETCH p.details d " +
           "LEFT JOIN FETCH d.drug " +
           "ORDER BY p.prescribedAt DESC")
    List<Prescription> findAllWithDetails();

    @Query("SELECT DISTINCT p FROM Prescription p " +
           "LEFT JOIN FETCH p.patient pt " +
           "LEFT JOIN FETCH p.admission adm " +
           "LEFT JOIN FETCH p.details d " +
           "LEFT JOIN FETCH d.drug dr " +
           "WHERE :q = '' OR LOWER(p.prescriptionCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(pt.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(p.notes, '')) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.status) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "ORDER BY p.prescribedAt DESC")
    List<Prescription> searchWithDetails(@Param("q") String q);

    @Query("SELECT p FROM Prescription p LEFT JOIN FETCH p.patient LEFT JOIN FETCH p.admission LEFT JOIN FETCH p.details d LEFT JOIN FETCH d.drug WHERE p.id = :id")
    Optional<Prescription> findByIdWithDetails(@Param("id") Long id);
}
