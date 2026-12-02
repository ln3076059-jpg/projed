package com.hospital.repository;

import com.hospital.entity.FrequentItemset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FrequentItemsetRepository extends JpaRepository<FrequentItemset, Long> {
    Page<FrequentItemset> findByMiningRunIdOrderByItemsetSizeAscSupportCountDesc(Long miningRunId, Pageable pageable);
    List<FrequentItemset> findByMiningRunId(Long miningRunId);
}
