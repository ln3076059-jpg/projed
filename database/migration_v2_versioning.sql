-- ============================================================================
-- HospitalDrugMining - Safe Non-Destructive Migration v2.0 (MariaDB 10.4+ / XAMPP)
-- Bổ sung kiểm soát phiên bản dữ liệu, tiền xử lý, split manifest, thực nghiệm,
-- trạng thái vòng đời mô hình (gate lifecycle) và truy xuất nguồn gốc tín hiệu.
-- AN TOÀN: Không xóa dữ liệu cũ, tương thích chạy lại nhiều lần (idempotent).
-- ============================================================================

USE `hospital_drug_mining`;
SET NAMES utf8mb4;

-- 1. Bảng mới phục vụ phiên bản dữ liệu, cấu hình và thực nghiệm
CREATE TABLE IF NOT EXISTS `dataset_versions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `dataset_id` BIGINT NOT NULL,
  `version_tag` VARCHAR(64) NOT NULL,
  `sha256_checksum` VARCHAR(128) DEFAULT NULL,
  `file_size_bytes` BIGINT NOT NULL DEFAULT 0,
  `row_count` BIGINT NOT NULL DEFAULT 0,
  `patient_count` BIGINT NOT NULL DEFAULT 0,
  `admission_count` BIGINT NOT NULL DEFAULT 0,
  `manifest_json` TEXT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dv_dataset_tag` (`dataset_id`, `version_tag`),
  CONSTRAINT `fk_dv_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE IF NOT EXISTS `preprocessing_configs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `config_code` VARCHAR(64) NOT NULL,
  `exclude_base_fluids` TINYINT(1) NOT NULL DEFAULT 1,
  `temporal_window_days` INT NOT NULL DEFAULT 1,
  `temporal_max_span_days` INT NOT NULL DEFAULT 30,
  `deduplicate_same_day` TINYINT(1) NOT NULL DEFAULT 1,
  `normalization_rules_version` VARCHAR(32) NOT NULL DEFAULT 'v2.0',
  `train_ratio` DOUBLE NOT NULL DEFAULT 0.70,
  `val_ratio` DOUBLE NOT NULL DEFAULT 0.15,
  `test_ratio` DOUBLE NOT NULL DEFAULT 0.15,
  `random_seed` BIGINT NOT NULL DEFAULT 42,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pc_code` (`config_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE IF NOT EXISTS `preprocessing_runs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `run_code` VARCHAR(64) NOT NULL,
  `dataset_id` BIGINT NOT NULL,
  `dataset_version_id` BIGINT DEFAULT NULL,
  `config_id` BIGINT DEFAULT NULL,
  `transaction_method` VARCHAR(32) NOT NULL DEFAULT 'BOTH',
  `exclude_base_fluids` TINYINT(1) NOT NULL DEFAULT 1,
  `random_seed` BIGINT NOT NULL DEFAULT 42,
  `total_raw_rows` BIGINT NOT NULL DEFAULT 0,
  `valid_rows` BIGINT NOT NULL DEFAULT 0,
  `removed_rows` BIGINT NOT NULL DEFAULT 0,
  `unique_std_drugs` BIGINT NOT NULL DEFAULT 0,
  `unmapped_count` BIGINT NOT NULL DEFAULT 0,
  `status` VARCHAR(32) NOT NULL DEFAULT 'COMPLETED',
  `is_locked` TINYINT(1) NOT NULL DEFAULT 0,
  `created_by` VARCHAR(64) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pr_code` (`run_code`),
  CONSTRAINT `fk_pr_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_pr_dv` FOREIGN KEY (`dataset_version_id`) REFERENCES `dataset_versions` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_pr_config` FOREIGN KEY (`config_id`) REFERENCES `preprocessing_configs` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE IF NOT EXISTS `split_manifests` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `manifest_code` VARCHAR(64) NOT NULL,
  `preprocessing_run_id` BIGINT NOT NULL,
  `dataset_id` BIGINT NOT NULL,
  `group_by_column` VARCHAR(64) NOT NULL DEFAULT 'subject_id',
  `random_seed` BIGINT NOT NULL DEFAULT 42,
  `train_patients` BIGINT NOT NULL DEFAULT 0,
  `val_patients` BIGINT NOT NULL DEFAULT 0,
  `test_patients` BIGINT NOT NULL DEFAULT 0,
  `train_transactions` BIGINT NOT NULL DEFAULT 0,
  `val_transactions` BIGINT NOT NULL DEFAULT 0,
  `test_transactions` BIGINT NOT NULL DEFAULT 0,
  `disjoint_verified` TINYINT(1) NOT NULL DEFAULT 1,
  `patient_assignments_json` TEXT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sm_code` (`manifest_code`),
  CONSTRAINT `fk_sm_pr` FOREIGN KEY (`preprocessing_run_id`) REFERENCES `preprocessing_runs` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_sm_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE IF NOT EXISTS `versioned_drug_mappings` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `preprocessing_run_id` BIGINT NOT NULL,
  `dataset_id` BIGINT NOT NULL,
  `drug_code` VARCHAR(64) NOT NULL,
  `canonical_name` VARCHAR(191) NOT NULL,
  `mapping_source` VARCHAR(64) NOT NULL DEFAULT 'NORMALIZATION_V2',
  `mapping_confidence` DOUBLE NOT NULL DEFAULT 1.0,
  `mapping_reason` VARCHAR(255) DEFAULT NULL,
  `original_variants` TEXT DEFAULT NULL,
  `occurrence_count` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vdm_pr_code` (`preprocessing_run_id`, `drug_code`),
  CONSTRAINT `fk_vdm_pr` FOREIGN KEY (`preprocessing_run_id`) REFERENCES `preprocessing_runs` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_vdm_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE IF NOT EXISTS `experiment_runs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `experiment_code` VARCHAR(64) NOT NULL,
  `dataset_id` BIGINT NOT NULL,
  `preprocessing_run_id` BIGINT DEFAULT NULL,
  `split_manifest_id` BIGINT DEFAULT NULL,
  `config_json` TEXT DEFAULT NULL,
  `git_commit_sha` VARCHAR(64) DEFAULT NULL,
  `summary_json` TEXT DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'COMPLETED',
  `started_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `completed_at` DATETIME DEFAULT NULL,
  `created_by` VARCHAR(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_exp_code` (`experiment_code`),
  CONSTRAINT `fk_exp_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_exp_pr` FOREIGN KEY (`preprocessing_run_id`) REFERENCES `preprocessing_runs` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_exp_sm` FOREIGN KEY (`split_manifest_id`) REFERENCES `split_manifests` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

-- 2. Mở rộng cột an toàn trên các bảng hiện có
ALTER TABLE `cleaned_prescriptions`
  ADD COLUMN IF NOT EXISTS `preprocessing_run_id` BIGINT DEFAULT NULL;

ALTER TABLE `drug_mappings`
  ADD COLUMN IF NOT EXISTS `preprocessing_run_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `mapping_source` VARCHAR(64) NOT NULL DEFAULT 'NORMALIZATION_V2',
  ADD COLUMN IF NOT EXISTS `mapping_confidence` DOUBLE NOT NULL DEFAULT 1.0,
  ADD COLUMN IF NOT EXISTS `mapping_reason` VARCHAR(255) DEFAULT NULL;

ALTER TABLE `data_quality_reports`
  ADD COLUMN IF NOT EXISTS `preprocessing_run_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `unmapped_drugs_count` BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS `temporal_skipped_missing_date` BIGINT NOT NULL DEFAULT 0;

ALTER TABLE `mining_transactions`
  ADD COLUMN IF NOT EXISTS `preprocessing_run_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `split_manifest_id` BIGINT DEFAULT NULL;

ALTER TABLE `mining_runs`
  ADD COLUMN IF NOT EXISTS `preprocessing_run_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `split_manifest_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `dataset_version_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `config_snapshot_json` TEXT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `random_seed` BIGINT DEFAULT 42,
  ADD COLUMN IF NOT EXISTS `git_commit_sha` VARCHAR(64) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `dataset_checksum` VARCHAR(128) DEFAULT NULL;

ALTER TABLE `association_rules`
  ADD COLUMN IF NOT EXISTS `validation_evidence_status` VARCHAR(64) DEFAULT 'PENDING_EVALUATION',
  ADD COLUMN IF NOT EXISTS `test_evidence_status` VARCHAR(64) DEFAULT 'PENDING_EVALUATION';

ALTER TABLE `evaluation_results`
  ADD COLUMN IF NOT EXISTS `macro_f1_at_k` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `micro_f1_at_k` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `mrr` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `ndcg_at_k` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `query_coverage` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `item_coverage` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `strict_retention_rate` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `relaxed_retention_rate` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `positive_retention_rate` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `insufficient_evidence_rate` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `baseline_jaccard_precision` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `baseline_cond_prob_precision` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `baseline_cosine_precision` DOUBLE NOT NULL DEFAULT 0.0,
  ADD COLUMN IF NOT EXISTS `hide_ratio` DOUBLE NOT NULL DEFAULT 0.30,
  ADD COLUMN IF NOT EXISTS `ranking_strategy` VARCHAR(64) NOT NULL DEFAULT 'LIFT_X_CONF';

ALTER TABLE `model_versions`
  ADD COLUMN IF NOT EXISTS `lifecycle_status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
  ADD COLUMN IF NOT EXISTS `dataset_version_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `preprocessing_run_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `mapping_version_tag` VARCHAR(64) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `split_manifest_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `validation_eval_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `test_eval_id` BIGINT DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `approved_by` VARCHAR(64) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `approved_at` DATETIME DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `archived_at` DATETIME DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `version_lock` BIGINT NOT NULL DEFAULT 0;

ALTER TABLE `drug_interaction_signals`
  ADD COLUMN IF NOT EXISTS `source_id` VARCHAR(64) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `source_version` VARCHAR(32) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `raw_drug_code` VARCHAR(64) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS `signal_type` VARCHAR(64) NOT NULL DEFAULT 'DEMO_REFERENCE_SIGNAL',
  ADD COLUMN IF NOT EXISTS `mapping_confidence` DOUBLE NOT NULL DEFAULT 0.85;

-- 3. Đồng bộ dữ liệu cũ an toàn
UPDATE `model_versions`
SET `lifecycle_status` = 'ACTIVE'
WHERE `is_active` = 1 AND `lifecycle_status` = 'DRAFT';

UPDATE `association_rules`
SET `validation_evidence_status` = COALESCE(`evidence_status`, 'PENDING_EVALUATION')
WHERE `validation_support_count` IS NOT NULL AND `validation_evidence_status` = 'PENDING_EVALUATION';

UPDATE `association_rules`
SET `test_evidence_status` = COALESCE(`evidence_status`, 'PENDING_EVALUATION')
WHERE `test_support_count` IS NOT NULL AND `test_evidence_status` = 'PENDING_EVALUATION';

UPDATE `drug_interaction_signals`
SET `source_id` = CONCAT('TWOSIDES_DEMO_', `id`),
    `source_version` = 'TWOSIDES-2012-REF',
    `signal_type` = 'DEMO_REFERENCE_SIGNAL',
    `mapping_confidence` = 0.85
WHERE `source_id` IS NULL;

-- 4. Chỉ mục bổ sung an toàn
CREATE INDEX IF NOT EXISTS `idx_pr_dataset` ON `preprocessing_runs` (`dataset_id`, `created_at`);
CREATE INDEX IF NOT EXISTS `idx_sm_dataset` ON `split_manifests` (`dataset_id`, `preprocessing_run_id`);
CREATE INDEX IF NOT EXISTS `idx_mt_pr_method_split` ON `mining_transactions` (`preprocessing_run_id`, `transaction_method`, `split_set`);
CREATE INDEX IF NOT EXISTS `idx_mr_pr_scope` ON `mining_runs` (`preprocessing_run_id`, `split_scope`);
CREATE INDEX IF NOT EXISTS `idx_mv_status_active` ON `model_versions` (`lifecycle_status`, `is_active`);
