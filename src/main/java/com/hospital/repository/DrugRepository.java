package com.hospital.repository;

import com.hospital.entity.Drug;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DrugRepository extends JpaRepository<Drug, Long> {
    Optional<Drug> findByDrugCode(String drugCode);

    @Query("SELECT d FROM Drug d WHERE LOWER(d.drugName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.genericName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.drugCode) LIKE LOWER(CONCAT('%', :q, '%'))")
    Page<Drug> search(@Param("q") String query, Pageable pageable);

    @Query("SELECT d FROM Drug d WHERE :q = '' OR LOWER(d.drugName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.genericName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.drugCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(d.route, '')) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY d.id DESC")
    List<Drug> searchList(@Param("q") String query);

    List<Drug> findByActiveTrueOrderByDrugNameAsc();
}
