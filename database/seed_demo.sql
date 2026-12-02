-- ============================================================================
-- HospitalDrugMining - Seed Demo Data (UTF-8)
-- LƯU Ý KHOA HỌC: Toàn bộ bệnh nhân, đợt nhập viện, chẩn đoán, đơn thuốc và
-- danh mục thuốc mẫu dưới đây CHỈ LÀ DỮ LIỆU MINH HỌA GIAO DIỆN NGHIỆP VỤ (is_demo = 1),
-- KHÔNG SỬ DỤNG ĐỂ TẠO KẾT QUẢ THỰC NGHIỆM KHOA HỌC.
-- ============================================================================

USE `hospital_drug_mining`;
SET NAMES utf8mb4;

-- 1. Vai trò hệ thống
INSERT INTO `roles` (`id`, `name`, `description`) VALUES
  (1, 'ROLE_ADMIN', 'Quản trị hệ thống, quản lý dataset, thực nghiệm và kích hoạt mô hình'),
  (2, 'ROLE_DOCTOR', 'Bác sĩ điều trị, lập đơn thuốc minh họa và tra cứu tổ hợp thuốc')
ON DUPLICATE KEY UPDATE `description` = VALUES(`description`);

-- 2. Tài khoản mẫu (Mật khẩu gốc demo: Admin@123 và Doctor@123, đã băm BCrypt cost 10)
INSERT INTO `users` (`id`, `username`, `password_hash`, `full_name`, `email`, `enabled`) VALUES
  (1, 'admin', '$2a$10$A0nEtBl95SqXqT9cyVXdaenOkSH.E6.ueipwNv5uZ6lrLOId8YPSy', 'Quản trị viên Hệ thống (Demo)', 'admin@hospital-demo.local', 1),
  (2, 'doctor', '$2a$10$haYm3emD3YiYGOqVqJupQOnC7Nx7nGeaQWZm8u6CRJbfoVTAzwVKO', 'BS. Nguyễn Minh Hoàng (Demo)', 'doctor@hospital-demo.local', 1)
ON DUPLICATE KEY UPDATE `full_name` = VALUES(`full_name`), `password_hash` = VALUES(`password_hash`);

-- Gán vai trò
INSERT IGNORE INTO `user_roles` (`user_id`, `role_id`) VALUES
  (1, 1),
  (2, 2);

-- 3. Bệnh nhân minh họa (is_demo = 1)
INSERT INTO `patients` (`id`, `patient_code`, `full_name`, `gender`, `date_of_birth`, `phone`, `address`, `is_demo`) VALUES
  (1, 'BN-DEMO-001', 'Bệnh nhân Minh họa A', 'Nam', '1962-05-14', '0900-000-001', 'Khoa Nội Tổng hợp (Dữ liệu minh họa)', 1),
  (2, 'BN-DEMO-002', 'Bệnh nhân Minh họa B', 'Nữ', '1958-11-22', '0900-000-002', 'Khoa Tim mạch (Dữ liệu minh họa)', 1),
  (3, 'BN-DEMO-003', 'Bệnh nhân Minh họa C', 'Nam', '1970-03-08', '0900-000-003', 'Khoa Hồi sức tích cực (Dữ liệu minh họa)', 1)
ON DUPLICATE KEY UPDATE
  `full_name` = VALUES(`full_name`),
  `gender` = VALUES(`gender`),
  `address` = VALUES(`address`);

-- 4. Đợt nhập viện minh họa (is_demo = 1)
INSERT INTO `admissions` (`id`, `admission_code`, `patient_id`, `admission_date`, `discharge_date`, `department`, `status`, `notes`, `is_demo`) VALUES
  (1, 'NV-DEMO-001', 1, '2026-01-10 08:30:00', NULL, 'Khoa Tim mạch', 'ACTIVE', 'Hồ sơ minh họa chức năng quản lý bệnh viện', 1),
  (2, 'NV-DEMO-002', 2, '2026-01-12 10:15:00', NULL, 'Khoa Hồi sức tích cực', 'ACTIVE', 'Hồ sơ minh họa chức năng quản lý bệnh viện', 1),
  (3, 'NV-DEMO-003', 3, '2026-01-15 14:00:00', '2026-01-22 09:00:00', 'Khoa Nội Tổng hợp', 'DISCHARGED', 'Hồ sơ minh họa đã xuất viện', 1)
ON DUPLICATE KEY UPDATE
  `department` = VALUES(`department`),
  `status` = VALUES(`status`),
  `notes` = VALUES(`notes`);

-- 5. Chẩn đoán minh họa (is_demo = 1)
INSERT INTO `diagnoses` (`id`, `admission_id`, `icd_code`, `diagnosis_name`, `is_demo`) VALUES
  (1, 1, 'I10', 'Tăng huyết áp nguyên phát (Minh họa)', 1),
  (2, 2, 'I50', 'Suy tim (Minh họa)', 1),
  (3, 3, 'E11', 'Đái tháo đường type 2 (Minh họa)', 1)
ON DUPLICATE KEY UPDATE `diagnosis_name` = VALUES(`diagnosis_name`);

-- 6. Danh mục thuốc minh họa
INSERT INTO `drugs` (`id`, `drug_code`, `drug_name`, `generic_name`, `drug_type`, `route`, `unit`, `description`, `active`, `is_demo`) VALUES
  (1, 'DRUG_ASPIRIN', 'Aspirin', 'ASPIRIN', 'MAIN', 'PO', 'mg', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (2, 'DRUG_FUROSEMIDE', 'Furosemide', 'FUROSEMIDE', 'MAIN', 'IV/PO', 'mg', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (3, 'DRUG_POTASSIUM_CHLORIDE', 'Potassium Chloride', 'POTASSIUM CHLORIDE', 'MAIN', 'PO/IV', 'mEq', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (4, 'DRUG_HEPARIN', 'Heparin', 'HEPARIN', 'MAIN', 'IV/SC', 'units', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (5, 'DRUG_METOPROLOL', 'Metoprolol', 'METOPROLOL', 'MAIN', 'PO/IV', 'mg', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (6, 'DRUG_INSULIN', 'Insulin', 'INSULIN', 'MAIN', 'SC/IV', 'units', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (7, 'DRUG_VANCOMYCIN', 'Vancomycin', 'VANCOMYCIN', 'MAIN', 'IV', 'mg', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (8, 'DRUG_ACETAMINOPHEN', 'Acetaminophen', 'ACETAMINOPHEN', 'MAIN', 'PO', 'mg', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (9, 'DRUG_OMEPRAZOLE', 'Omeprazole', 'OMEPRAZOLE', 'MAIN', 'PO/IV', 'mg', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1),
  (10, 'DRUG_MAGNESIUM_SULFATE', 'Magnesium Sulfate', 'MAGNESIUM SULFATE', 'MAIN', 'IV', 'g', 'Thuốc minh họa đối chiếu danh mục chuẩn hóa', 1, 1)
ON DUPLICATE KEY UPDATE
  `drug_name` = VALUES(`drug_name`),
  `generic_name` = VALUES(`generic_name`),
  `description` = VALUES(`description`);

-- 7. Đơn thuốc minh họa (is_demo = 1)
INSERT INTO `prescriptions` (`id`, `prescription_code`, `admission_id`, `patient_id`, `doctor_id`, `status`, `notes`, `is_demo`) VALUES
  (1, 'DT-DEMO-001', 1, 1, 2, 'SAVED', 'Đơn thuốc minh họa để thử chức năng tra cứu tổ hợp thuốc', 1),
  (2, 'DT-DEMO-002', 2, 2, 2, 'SAVED', 'Đơn thuốc minh họa để thử chức năng tra cứu tổ hợp thuốc', 1)
ON DUPLICATE KEY UPDATE `notes` = VALUES(`notes`);

INSERT INTO `prescription_details` (`id`, `prescription_id`, `drug_id`, `dose_value`, `dose_unit`, `frequency`, `duration_days`, `notes`) VALUES
  (1, 1, 1, '81', 'mg', '1 lần/ngày', 7, 'Minh họa'),
  (2, 1, 5, '25', 'mg', '2 lần/ngày', 7, 'Minh họa'),
  (3, 2, 2, '40', 'mg', '1 lần/ngày', 5, 'Minh họa'),
  (4, 2, 3, '20', 'mEq', '1 lần/ngày', 5, 'Minh họa')
ON DUPLICATE KEY UPDATE
  `dose_value` = VALUES(`dose_value`),
  `frequency` = VALUES(`frequency`),
  `notes` = VALUES(`notes`);

-- 8. Tín hiệu tác dụng bất lợi tham khảo (Nguồn công khai TWOSIDES / Tatonetti et al., 2012)
INSERT INTO `drug_interaction_signals` (`id`, `drug_a_name`, `drug_b_name`, `adverse_event`, `source_name`, `source_id`, `source_version`, `raw_drug_code`, `signal_type`, `mapping_confidence`, `severity_note`, `reference_url`) VALUES
  (1, 'ASPIRIN', 'HEPARIN', 'Increased bleeding risk (Xuất huyết tiêu hóa / chảy máu)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_1', 'TWOSIDES-2012-REF', 'DRUG_ASPIRIN|DRUG_HEPARIN', 'DEMO_REFERENCE_SIGNAL', 0.90, 'Cần theo dõi dấu hiệu xuất huyết khi dùng đồng thời thuốc chống kết tập tiểu cầu và chống đông', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (2, 'ASPIRIN', 'FUROSEMIDE', 'Reduced diuretic efficacy / renal function fluctuation (Biến động chức năng thận)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_2', 'TWOSIDES-2012-REF', 'DRUG_ASPIRIN|DRUG_FUROSEMIDE', 'DEMO_REFERENCE_SIGNAL', 0.90, 'Theo dõi chức năng thận và đáp ứng lợi tiểu', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (3, 'FUROSEMIDE', 'POTASSIUM CHLORIDE', 'Electrolyte imbalance monitoring (Theo dõi rối loạn kali máu)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_3', 'TWOSIDES-2012-REF', 'DRUG_FUROSEMIDE|DRUG_POTASSIUM_CHLORIDE', 'DEMO_REFERENCE_SIGNAL', 0.92, 'Thường kê bù kali khi lợi tiểu quai; cần theo dõi điện giải đồ', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (4, 'VANCOMYCIN', 'FUROSEMIDE', 'Nephrotoxicity / ototoxicity signal (Nguy cơ độc thận / độc tai)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_4', 'TWOSIDES-2012-REF', 'DRUG_VANCOMYCIN|DRUG_FUROSEMIDE', 'DEMO_REFERENCE_SIGNAL', 0.90, 'Theo dõi creatinin huyết thanh và nồng độ thuốc', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (5, 'METOPROLOL', 'INSULIN', 'Masked hypoglycemia symptoms (Che lấp triệu chứng hạ đường huyết)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_5', 'TWOSIDES-2012-REF', 'DRUG_METOPROLOL|DRUG_INSULIN', 'DEMO_REFERENCE_SIGNAL', 0.88, 'Chẹn beta có thể làm mờ triệu chứng nhịp tim nhanh khi hạ đường huyết', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (6, 'ASPIRIN', 'HEPARIN SODIUM', 'Increased bleeding risk (Xuất huyết tiêu hóa / chảy máu)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_6', 'TWOSIDES-2012-REF', 'DRUG_ASPIRIN|DRUG_HEPARIN_SODIUM', 'DEMO_REFERENCE_SIGNAL', 0.85, 'Cần theo dõi dấu hiệu xuất huyết khi dùng đồng thời chống kết tập tiểu cầu và heparin', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (7, 'VANCOMYCIN HCL', 'FUROSEMIDE', 'Nephrotoxicity / ototoxicity signal (Nguy cơ độc thận / độc tai)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_7', 'TWOSIDES-2012-REF', 'DRUG_VANCOMYCIN_HCL|DRUG_FUROSEMIDE', 'DEMO_REFERENCE_SIGNAL', 0.85, 'Theo dõi creatinin huyết thanh và điện giải', 'https://github.com/tatonetti-lab/nsides-release/releases'),
  (8, 'METOPROLOL TARTRATE', 'INSULIN - SLIDING SCALE', 'Masked hypoglycemia symptoms (Che lấp triệu chứng hạ đường huyết)', 'TWOSIDES (Tatonetti et al., 2012)', 'TWOSIDES_DEMO_8', 'TWOSIDES-2012-REF', 'DRUG_METOPROLOL_TARTRATE|DRUG_INSULIN_SLIDING_SCALE', 'DEMO_REFERENCE_SIGNAL', 0.80, 'Chẹn beta có thể làm mờ triệu chứng nhịp tim nhanh khi hạ đường huyết', 'https://github.com/tatonetti-lab/nsides-release/releases')
ON DUPLICATE KEY UPDATE
  `source_id` = VALUES(`source_id`),
  `source_version` = VALUES(`source_version`),
  `raw_drug_code` = VALUES(`raw_drug_code`),
  `signal_type` = VALUES(`signal_type`),
  `mapping_confidence` = VALUES(`mapping_confidence`),
  `adverse_event` = VALUES(`adverse_event`),
  `severity_note` = VALUES(`severity_note`);
