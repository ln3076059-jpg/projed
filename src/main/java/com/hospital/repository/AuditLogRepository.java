package com.hospital.repository;

import com.hospital.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE :q = '' OR LOWER(a.username) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(a.actionType) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(a.targetEntity, '')) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(COALESCE(a.details, '')) LIKE LOWER(CONCAT('%', :q, '%')) ORDER BY a.createdAt DESC")
    Page<AuditLog> searchAll(@Param("q") String q, Pageable pageable);
}
