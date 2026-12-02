package com.hospital.controller;

import com.hospital.entity.*;
import com.hospital.repository.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.*;

@Controller
public class WebDashboardController {

    private final DatasetRepository datasetRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final DrugRepository drugRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final MiningRunRepository miningRunRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final ModelVersionRepository modelVersionRepository;
    private final RecommendationLogRepository recommendationLogRepository;

    public WebDashboardController(
            DatasetRepository datasetRepository,
            DrugMappingRepository drugMappingRepository,
            DrugRepository drugRepository,
            MiningTransactionRepository miningTransactionRepository,
            MiningRunRepository miningRunRepository,
            AssociationRuleRepository associationRuleRepository,
            ModelVersionRepository modelVersionRepository,
            RecommendationLogRepository recommendationLogRepository) {
        this.datasetRepository = datasetRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.drugRepository = drugRepository;
        this.miningTransactionRepository = miningTransactionRepository;
        this.miningRunRepository = miningRunRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.modelVersionRepository = modelVersionRepository;
        this.recommendationLogRepository = recommendationLogRepository;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("activePage", "dashboard");

        List<Dataset> datasets = datasetRepository.findAllByOrderByUploadedAtDesc();
        Dataset latestDataset = datasets.isEmpty() ? null : datasets.get(0);

        long totalRawRecords = datasets.stream().mapToLong(Dataset::getTotalRows).sum();
        long totalStdDrugs = latestDataset != null
                ? drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(latestDataset.getId()).size()
                : drugRepository.count();
        long totalTransactions = miningTransactionRepository.count();
        long totalRules = associationRuleRepository.count();
        long totalRecommendationQueries = recommendationLogRepository.count();

        Optional<ModelVersion> activeModelOpt = modelVersionRepository.findByIsActiveTrue();
        String activeModelName = activeModelOpt.map(ModelVersion::getVersionCode).orElse("Chưa kích hoạt");
        String activeAlgorithm = activeModelOpt.map(ModelVersion::getAlgorithmName).orElse("Chưa chọn");

        List<DrugMapping> topDrugs = latestDataset != null
                ? drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(latestDataset.getId()).stream().limit(10).toList()
                : Collections.emptyList();

        List<MiningRun> recentRuns = miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED")
                .stream().limit(8).toList();

        model.addAttribute("totalDrugs", totalStdDrugs);
        model.addAttribute("totalTransactions", totalTransactions);
        model.addAttribute("totalRawRecords", totalRawRecords);
        model.addAttribute("totalRules", totalRules);
        model.addAttribute("activeAlgorithm", activeAlgorithm);
        model.addAttribute("activeModelName", activeModelName);
        model.addAttribute("totalQueries", totalRecommendationQueries);
        model.addAttribute("latestDataset", latestDataset);
        model.addAttribute("topDrugs", topDrugs);
        model.addAttribute("recentRuns", recentRuns);

        return "dashboard";
    }
}
