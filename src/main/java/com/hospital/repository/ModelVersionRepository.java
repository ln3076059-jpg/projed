package com.hospital.repository;

import com.hospital.entity.ModelVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ModelVersionRepository extends JpaRepository<ModelVersion, Long> {
    Optional<ModelVersion> findByIsActiveTrue();
    List<ModelVersion> findAllByOrderByCreatedAtDesc();

    @Query("SELECT m FROM ModelVersion m WHERE :q = '' OR LOWER(m.versionCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(m.algorithmName) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY m.createdAt DESC")
    List<ModelVersion> searchAll(@Param("q") String q);
}
