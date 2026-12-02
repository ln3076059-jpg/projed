package com.hospital.repository;

import com.hospital.entity.RecommendationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecommendationLogRepository extends JpaRepository<RecommendationLog, Long> {
    List<RecommendationLog> findTop20ByOrderByCreatedAtDesc();
}
