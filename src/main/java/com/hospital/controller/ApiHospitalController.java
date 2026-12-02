package com.hospital.controller;

import com.hospital.entity.Drug;
import com.hospital.entity.DrugInteractionSignal;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.DrugInteractionSignalRepository;
import com.hospital.repository.DrugRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiHospitalController {

    private final DrugRepository drugRepository;
    private final DrugInteractionSignalRepository interactionSignalRepository;

    public ApiHospitalController(
            DrugRepository drugRepository,
            DrugInteractionSignalRepository interactionSignalRepository) {
        this.drugRepository = drugRepository;
        this.interactionSignalRepository = interactionSignalRepository;
    }

    @GetMapping("/drugs/search")
    public Page<Drug> searchDrugs(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return drugRepository.search(q, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/drugs/{id}/interaction-signals")
    public List<DrugInteractionSignal> getInteractionSignals(@PathVariable Long id) {
        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thuốc ID=" + id));
        return interactionSignalRepository.findSignalsForDrug(drug.getGenericName());
    }
}
