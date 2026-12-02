package com.hospital.repository;

import com.hospital.entity.DrugInteractionSignal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DrugInteractionSignalRepository extends JpaRepository<DrugInteractionSignal, Long> {
    @Query("SELECT s FROM DrugInteractionSignal s WHERE " +
           "(UPPER(s.drugAName) = UPPER(:d1) AND UPPER(s.drugBName) = UPPER(:d2)) OR " +
           "(UPPER(s.drugAName) = UPPER(:d2) AND UPPER(s.drugBName) = UPPER(:d1))")
    List<DrugInteractionSignal> findSignalsBetween(@Param("d1") String drug1, @Param("d2") String drug2);

    @Query("SELECT s FROM DrugInteractionSignal s WHERE UPPER(s.drugAName) = UPPER(:name) OR UPPER(s.drugBName) = UPPER(:name)")
    List<DrugInteractionSignal> findSignalsForDrug(@Param("name") String drugName);
}
