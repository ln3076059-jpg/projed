package com.hospital.repository;

import com.hospital.entity.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
    List<Dataset> findAllByOrderByUploadedAtDesc();

    @Query("SELECT d FROM Dataset d WHERE :q = '' OR LOWER(d.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.sourceName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.versionLabel) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(d.status) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY d.uploadedAt DESC")
    List<Dataset> searchAll(@Param("q") String q);
}
