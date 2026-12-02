-- ============================================================================
-- HospitalDrugMining - Complete Relational Schema (MariaDB 10.4+ / UTF8MB4)
-- Tách biệt nhóm bảng nghiệp vụ minh họa và nhóm bảng khai phá dữ liệu (DMML).
-- ============================================================================

USE `hospital_drug_mining`;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `audit_logs`;
DROP TABLE IF EXISTS `recommendation_logs`;
DROP TABLE IF EXISTS `drug_interaction_signals`;
DROP TABLE IF EXISTS `model_versions`;
DROP TABLE IF EXISTS `evaluation_results`;
DROP TABLE IF EXISTS `association_rule_items`;
DROP TABLE IF EXISTS `association_rules`;
DROP TABLE IF EXISTS `frequent_itemset_items`;
DROP TABLE IF EXISTS `frequent_itemsets`;
DROP TABLE IF EXISTS `mining_runs`;
DROP TABLE IF EXISTS `mining_transaction_items`;
DROP TABLE IF EXISTS `mining_transactions`;
DROP TABLE IF EXISTS `data_quality_reports`;
DROP TABLE IF EXISTS `drug_mappings`;
DROP TABLE IF EXISTS `cleaned_prescriptions`;
DROP TABLE IF EXISTS `raw_prescriptions`;
DROP TABLE IF EXISTS `datasets`;
DROP TABLE IF EXISTS `prescription_details`;
DROP TABLE IF EXISTS `prescriptions`;
DROP TABLE IF EXISTS `drugs`;
DROP TABLE IF EXISTS `diagnoses`;
DROP TABLE IF EXISTS `admissions`;
DROP TABLE IF EXISTS `patients`;
DROP TABLE IF EXISTS `user_roles`;
DROP TABLE IF EXISTS `roles`;
DROP TABLE IF EXISTS `users`;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- NHÓM 1: BẢNG NGHIỆP VỤ BỆNH VIỆN MINH HỌA & PHÂN QUYỀN
-- ============================================================================

CREATE TABLE `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `full_name` VARCHAR(120) NOT NULL,
  `email` VARCHAR(120) DEFAULT NULL,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `roles` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL,
  `description` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_roles_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `user_roles` (
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`user_id`, `role_id`),
  CONSTRAINT `fk_user_roles_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_user_roles_role` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `patients` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `patient_code` VARCHAR(40) NOT NULL,
  `full_name` VARCHAR(120) NOT NULL,
  `gender` VARCHAR(16) NOT NULL,
  `date_of_birth` DATE DEFAULT NULL,
  `phone` VARCHAR(30) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `is_demo` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_patients_code` (`patient_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `admissions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `admission_code` VARCHAR(40) NOT NULL,
  `patient_id` BIGINT NOT NULL,
  `admission_date` DATETIME NOT NULL,
  `discharge_date` DATETIME DEFAULT NULL,
  `department` VARCHAR(120) NOT NULL,
  `status` VARCHAR(40) NOT NULL DEFAULT 'ACTIVE',
  `notes` TEXT DEFAULT NULL,
  `is_demo` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admissions_code` (`admission_code`),
  CONSTRAINT `fk_admissions_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `diagnoses` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `admission_id` BIGINT NOT NULL,
  `icd_code` VARCHAR(20) NOT NULL,
  `diagnosis_name` VARCHAR(255) NOT NULL,
  `diagnosed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `is_demo` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_diagnoses_admission` FOREIGN KEY (`admission_id`) REFERENCES `admissions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `drugs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `drug_code` VARCHAR(64) NOT NULL,
  `drug_name` VARCHAR(191) NOT NULL,
  `generic_name` VARCHAR(191) NOT NULL,
  `drug_type` VARCHAR(64) DEFAULT 'MAIN',
  `route` VARCHAR(64) DEFAULT NULL,
  `unit` VARCHAR(64) DEFAULT NULL,
  `description` TEXT DEFAULT NULL,
  `active` TINYINT(1) NOT NULL DEFAULT 1,
  `is_demo` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_drugs_code` (`drug_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `prescriptions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `prescription_code` VARCHAR(40) NOT NULL,
  `admission_id` BIGINT NOT NULL,
  `patient_id` BIGINT NOT NULL,
  `doctor_id` BIGINT DEFAULT NULL,
  `prescribed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `status` VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
  `notes` TEXT DEFAULT NULL,
  `is_demo` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_prescriptions_code` (`prescription_code`),
  CONSTRAINT `fk_prescriptions_admission` FOREIGN KEY (`admission_id`) REFERENCES `admissions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_prescriptions_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_prescriptions_doctor` FOREIGN KEY (`doctor_id`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `prescription_details` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `prescription_id` BIGINT NOT NULL,
  `drug_id` BIGINT NOT NULL,
  `dose_value` VARCHAR(64) DEFAULT NULL,
  `dose_unit` VARCHAR(64) DEFAULT NULL,
  `frequency` VARCHAR(100) DEFAULT NULL,
  `duration_days` INT DEFAULT NULL,
  `notes` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_pd_prescription` FOREIGN KEY (`prescription_id`) REFERENCES `prescriptions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_pd_drug` FOREIGN KEY (`drug_id`) REFERENCES `drugs` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

-- ============================================================================
-- NHÓM 2: BẢNG DỮ LIỆU NGHIÊN CỨU & PIPELINE KHAI PHÁ DỮ LIỆU (DMML)
-- ============================================================================

CREATE TABLE `datasets` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(191) NOT NULL,
  `source_name` VARCHAR(191) NOT NULL,
  `version_label` VARCHAR(64) NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `file_path` VARCHAR(500) NOT NULL,
  `total_rows` BIGINT NOT NULL DEFAULT 0,
  `patient_count` BIGINT NOT NULL DEFAULT 0,
  `admission_count` BIGINT NOT NULL DEFAULT 0,
  `drug_count` BIGINT NOT NULL DEFAULT 0,
  `status` VARCHAR(40) NOT NULL DEFAULT 'IMPORTED',
  `description` TEXT DEFAULT NULL,
  `uploaded_by` VARCHAR(64) DEFAULT NULL,
  `uploaded_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `raw_prescriptions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `dataset_id` BIGINT NOT NULL,
  `mimic_row_id` BIGINT DEFAULT NULL,
  `subject_id` BIGINT DEFAULT NULL,
  `hadm_id` BIGINT DEFAULT NULL,
  `icustay_id` BIGINT DEFAULT NULL,
  `startdate` VARCHAR(64) DEFAULT NULL,
  `enddate` VARCHAR(64) DEFAULT NULL,
  `drug_type` VARCHAR(64) DEFAULT NULL,
  `drug` VARCHAR(255) DEFAULT NULL,
  `drug_name_generic` VARCHAR(255) DEFAULT NULL,
  `drug_name_poe` VARCHAR(255) DEFAULT NULL,
  `ndc` VARCHAR(64) DEFAULT NULL,
  `gsn` VARCHAR(64) DEFAULT NULL,
  `route` VARCHAR(64) DEFAULT NULL,
  `dose_val_rx` VARCHAR(64) DEFAULT NULL,
  `dose_unit_rx` VARCHAR(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_raw_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `cleaned_prescriptions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `dataset_id` BIGINT NOT NULL,
  `raw_id` BIGINT DEFAULT NULL,
  `subject_id` BIGINT DEFAULT NULL,
  `hadm_id` BIGINT DEFAULT NULL,
  `startdate` DATETIME DEFAULT NULL,
  `enddate` DATETIME DEFAULT NULL,
  `drug_normalized` VARCHAR(191) DEFAULT NULL,
  `drug_generic_std` VARCHAR(191) DEFAULT NULL,
  `drug_code` VARCHAR(64) DEFAULT NULL,
  `route` VARCHAR(64) DEFAULT NULL,
  `is_valid` TINYINT(1) NOT NULL DEFAULT 1,
  `removal_reason` VARCHAR(191) DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_cleaned_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `drug_mappings` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `dataset_id` BIGINT NOT NULL,
  `drug_code` VARCHAR(64) NOT NULL,
  `canonical_name` VARCHAR(191) NOT NULL,
  `original_variants` TEXT DEFAULT NULL,
  `occurrence_count` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_drug_mappings_ds_code` (`dataset_id`, `drug_code`),
  CONSTRAINT `fk_dm_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `data_quality_reports` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `dataset_id` BIGINT NOT NULL,
  `total_raw_rows` BIGINT NOT NULL DEFAULT 0,
  `valid_rows` BIGINT NOT NULL DEFAULT 0,
  `removed_rows` BIGINT NOT NULL DEFAULT 0,
  `duplicate_rows` BIGINT NOT NULL DEFAULT 0,
  `missing_drug_rows` BIGINT NOT NULL DEFAULT 0,
  `missing_hadm_rows` BIGINT NOT NULL DEFAULT 0,
  `invalid_date_rows` BIGINT NOT NULL DEFAULT 0,
  `unique_patients` BIGINT NOT NULL DEFAULT 0,
  `unique_admissions` BIGINT NOT NULL DEFAULT 0,
  `unique_raw_drugs` BIGINT NOT NULL DEFAULT 0,
  `unique_std_drugs` BIGINT NOT NULL DEFAULT 0,
  `missing_stats_json` TEXT DEFAULT NULL,
  `summary_notes` TEXT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_dqr_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `mining_transactions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `dataset_id` BIGINT NOT NULL,
  `transaction_code` VARCHAR(80) NOT NULL,
  `subject_id` BIGINT NOT NULL,
  `hadm_id` BIGINT NOT NULL,
  `transaction_method` VARCHAR(32) NOT NULL,
  `split_set` VARCHAR(16) NOT NULL,
  `item_count` INT NOT NULL DEFAULT 0,
  `window_date` DATE DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_mt_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `mining_transaction_items` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `transaction_id` BIGINT NOT NULL,
  `drug_mapping_id` BIGINT DEFAULT NULL,
  `drug_code` VARCHAR(64) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_mti_transaction` FOREIGN KEY (`transaction_id`) REFERENCES `mining_transactions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_mti_mapping` FOREIGN KEY (`drug_mapping_id`) REFERENCES `drug_mappings` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `mining_runs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `run_code` VARCHAR(64) NOT NULL,
  `dataset_id` BIGINT NOT NULL,
  `algorithm_name` VARCHAR(32) NOT NULL,
  `transaction_method` VARCHAR(32) NOT NULL,
  `split_scope` VARCHAR(24) NOT NULL DEFAULT 'TRAIN',
  `min_support` DOUBLE NOT NULL,
  `min_confidence` DOUBLE NOT NULL,
  `min_lift` DOUBLE NOT NULL,
  `min_support_count` INT NOT NULL DEFAULT 2,
  `max_itemset_size` INT NOT NULL DEFAULT 3,
  `total_transactions` BIGINT NOT NULL DEFAULT 0,
  `frequent_itemset_count` BIGINT NOT NULL DEFAULT 0,
  `rule_count` BIGINT NOT NULL DEFAULT 0,
  `itemset_mining_ms` BIGINT NOT NULL DEFAULT 0,
  `rule_gen_ms` BIGINT NOT NULL DEFAULT 0,
  `execution_time_ms` BIGINT NOT NULL DEFAULT 0,
  `memory_used_bytes` BIGINT NOT NULL DEFAULT 0,
  `status` VARCHAR(24) NOT NULL DEFAULT 'PENDING',
  `error_message` TEXT DEFAULT NULL,
  `started_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `completed_at` DATETIME DEFAULT NULL,
  `created_by` VARCHAR(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mining_runs_code` (`run_code`),
  CONSTRAINT `fk_mr_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `frequent_itemsets` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `mining_run_id` BIGINT NOT NULL,
  `itemset_key` VARCHAR(191) NOT NULL,
  `itemset_size` INT NOT NULL,
  `support_count` BIGINT NOT NULL,
  `support` DOUBLE NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_fi_run` FOREIGN KEY (`mining_run_id`) REFERENCES `mining_runs` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `frequent_itemset_items` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `frequent_itemset_id` BIGINT NOT NULL,
  `drug_code` VARCHAR(64) NOT NULL,
  `drug_name` VARCHAR(191) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_fii_itemset` FOREIGN KEY (`frequent_itemset_id`) REFERENCES `frequent_itemsets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `association_rules` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `mining_run_id` BIGINT NOT NULL,
  `antecedent_key` VARCHAR(191) NOT NULL,
  `consequent_key` VARCHAR(191) NOT NULL,
  `antecedent_names` VARCHAR(500) NOT NULL,
  `consequent_names` VARCHAR(500) NOT NULL,
  `antecedent_size` INT NOT NULL DEFAULT 1,
  `consequent_size` INT NOT NULL DEFAULT 1,
  `support_count` BIGINT NOT NULL,
  `support` DOUBLE NOT NULL,
  `confidence` DOUBLE NOT NULL,
  `lift` DOUBLE NOT NULL,
  `leverage` DOUBLE NOT NULL,
  `conviction` DOUBLE NOT NULL,
  `validation_support` DOUBLE DEFAULT NULL,
  `validation_confidence` DOUBLE DEFAULT NULL,
  `validation_lift` DOUBLE DEFAULT NULL,
  `validation_support_count` BIGINT DEFAULT NULL,
  `test_support` DOUBLE DEFAULT NULL,
  `test_confidence` DOUBLE DEFAULT NULL,
  `test_lift` DOUBLE DEFAULT NULL,
  `test_support_count` BIGINT DEFAULT NULL,
  `evidence_status` VARCHAR(64) DEFAULT 'PENDING_EVALUATION',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_ar_run` FOREIGN KEY (`mining_run_id`) REFERENCES `mining_runs` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `association_rule_items` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `rule_id` BIGINT NOT NULL,
  `role_type` VARCHAR(20) NOT NULL,
  `drug_code` VARCHAR(64) NOT NULL,
  `drug_name` VARCHAR(191) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_ari_rule` FOREIGN KEY (`rule_id`) REFERENCES `association_rules` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `evaluation_results` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `mining_run_id` BIGINT NOT NULL,
  `eval_scope` VARCHAR(24) NOT NULL,
  `k_value` INT NOT NULL,
  `precision_at_k` DOUBLE NOT NULL,
  `recall_at_k` DOUBLE NOT NULL,
  `hit_rate_at_k` DOUBLE NOT NULL,
  `f1_at_k` DOUBLE NOT NULL,
  `coverage` DOUBLE NOT NULL,
  `rule_retention_rate` DOUBLE NOT NULL DEFAULT 0.0,
  `median_lift` DOUBLE NOT NULL DEFAULT 0.0,
  `baseline_pop_precision` DOUBLE NOT NULL DEFAULT 0.0,
  `baseline_cooc_precision` DOUBLE NOT NULL DEFAULT 0.0,
  `evaluated_transactions` INT NOT NULL DEFAULT 0,
  `evaluated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_er_run` FOREIGN KEY (`mining_run_id`) REFERENCES `mining_runs` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `model_versions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `version_code` VARCHAR(64) NOT NULL,
  `mining_run_id` BIGINT NOT NULL,
  `dataset_id` BIGINT NOT NULL,
  `algorithm_name` VARCHAR(32) NOT NULL,
  `min_support` DOUBLE NOT NULL,
  `min_confidence` DOUBLE NOT NULL,
  `min_lift` DOUBLE NOT NULL,
  `rule_count` BIGINT NOT NULL DEFAULT 0,
  `validation_f1_at_5` DOUBLE DEFAULT NULL,
  `test_f1_at_5` DOUBLE DEFAULT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 0,
  `selection_rationale` TEXT DEFAULT NULL,
  `activated_by` VARCHAR(64) DEFAULT NULL,
  `activated_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_model_versions_code` (`version_code`),
  CONSTRAINT `fk_mv_run` FOREIGN KEY (`mining_run_id`) REFERENCES `mining_runs` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_mv_dataset` FOREIGN KEY (`dataset_id`) REFERENCES `datasets` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `drug_interaction_signals` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `drug_a_name` VARCHAR(191) NOT NULL,
  `drug_b_name` VARCHAR(191) NOT NULL,
  `adverse_event` VARCHAR(255) NOT NULL,
  `source_name` VARCHAR(120) NOT NULL,
  `severity_note` VARCHAR(255) DEFAULT NULL,
  `reference_url` VARCHAR(500) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `recommendation_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `model_version_id` BIGINT DEFAULT NULL,
  `user_id` BIGINT DEFAULT NULL,
  `input_drugs` TEXT NOT NULL,
  `matched_rule_count` INT NOT NULL DEFAULT 0,
  `returned_drugs` TEXT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_rl_model` FOREIGN KEY (`model_version_id`) REFERENCES `model_versions` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rl_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

CREATE TABLE `audit_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `action_type` VARCHAR(64) NOT NULL,
  `target_entity` VARCHAR(120) DEFAULT NULL,
  `details` TEXT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;
