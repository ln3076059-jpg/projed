package com.hospital.repository;

import com.hospital.entity.ExperimentRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExperimentRunRepository extends JpaRepository<ExperimentRun, Long> {
    List<ExperimentRun> findByDatasetIdOrderByStartedAtDesc(Long datasetId);
    List<ExperimentRun> findAllByOrderByStartedAtDesc();
    Optional<ExperimentRun> findByExperimentCode(String experimentCode);
}
