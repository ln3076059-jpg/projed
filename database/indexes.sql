-- ============================================================================
-- HospitalDrugMining - Secondary Indexes for Query & Mining Performance
-- ============================================================================

USE `hospital_drug_mining`;

CREATE INDEX `idx_raw_dataset_hadm` ON `raw_prescriptions` (`dataset_id`, `hadm_id`);
CREATE INDEX `idx_raw_dataset_subject` ON `raw_prescriptions` (`dataset_id`, `subject_id`);
CREATE INDEX `idx_cleaned_dataset_valid` ON `cleaned_prescriptions` (`dataset_id`, `is_valid`, `hadm_id`);
CREATE INDEX `idx_cleaned_drug_code` ON `cleaned_prescriptions` (`dataset_id`, `drug_code`);
CREATE INDEX `idx_mt_dataset_method_split` ON `mining_transactions` (`dataset_id`, `transaction_method`, `split_set`);
CREATE INDEX `idx_mti_tx_drug` ON `mining_transaction_items` (`transaction_id`, `drug_code`);
CREATE INDEX `idx_fi_run_size` ON `frequent_itemsets` (`mining_run_id`, `itemset_size`);
CREATE INDEX `idx_ar_run_metrics` ON `association_rules` (`mining_run_id`, `lift`, `confidence`);
CREATE INDEX `idx_ar_antecedent` ON `association_rules` (`mining_run_id`, `antecedent_key`);
CREATE INDEX `idx_ari_rule_role_code` ON `association_rule_items` (`rule_id`, `role_type`, `drug_code`);
CREATE INDEX `idx_dis_pair` ON `drug_interaction_signals` (`drug_a_name`, `drug_b_name`);
CREATE INDEX `idx_audit_created` ON `audit_logs` (`created_at`);
CREATE INDEX `idx_pr_dataset` ON `preprocessing_runs` (`dataset_id`, `created_at`);
CREATE INDEX `idx_sm_dataset` ON `split_manifests` (`dataset_id`, `preprocessing_run_id`);
CREATE INDEX `idx_mt_pr_method_split` ON `mining_transactions` (`preprocessing_run_id`, `transaction_method`, `split_set`);
CREATE INDEX `idx_mr_pr_scope` ON `mining_runs` (`preprocessing_run_id`, `split_scope`);
CREATE INDEX `idx_mv_status_active` ON `model_versions` (`lifecycle_status`, `is_active`);
