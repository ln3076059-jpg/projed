package com.hospital.repository;

import com.hospital.entity.MiningRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MiningRunRepository extends JpaRepository<MiningRun, Long> {
    List<MiningRun> findAllByOrderByStartedAtDesc();
    List<MiningRun> findByDatasetIdOrderByStartedAtDesc(Long datasetId);
    List<MiningRun> findByStatusOrderByStartedAtDesc(String status);
}
