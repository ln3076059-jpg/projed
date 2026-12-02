package com.hospital.repository;

import com.hospital.entity.PreprocessingConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PreprocessingConfigRepository extends JpaRepository<PreprocessingConfig, Long> {
    Optional<PreprocessingConfig> findByConfigCode(String configCode);
}
