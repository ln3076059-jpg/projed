# CHANGELOG

## [2.0.0] - 2026-12-03

### P0 — Sửa lỗi khoa học, chống rò rỉ dữ liệu & Phiên bản hóa bất biến
- **Sửa lỗi regex chuẩn hóa tên thuốc (`DataPreprocessingService`)**: Thay `(?i)\\*?NF\\*?` thành biểu thức có ranh giới từ `(?i)(?<![A-Z0-9])\\*?NF\\*?(?![A-Z0-9])` để không cắt nhầm `"NF"` trong các tên thuốc hợp lệ (`INFLUENZA`, `INTERFERON`, `SULFANILAMIDE`); bổ sung từ điển đồng nghĩa chuẩn hóa, trường `mapping_source`, `mapping_confidence`, `mapping_reason` và thống kê tỷ lệ chưa khớp.
- **Phiên bản hóa bất biến dữ liệu & tách tập (`migration_v2_versioning.sql`)**: Bổ sung các bảng `dataset_versions`, `preprocessing_configs`, `preprocessing_runs`, `split_manifests`, `versioned_drug_mappings`, `experiment_runs`. Ngăn việc chạy tiền xử lý mới ghi đè dữ liệu mà mô hình `APPROVED`/`ACTIVE` đang tham chiếu; tự động kiểm chứng giao tập bệnh nhân (`TRAIN ∩ VAL = ∅`, `TRAIN ∩ TEST = ∅`, `VAL ∩ TEST ∩ ... = ∅`).
- **Sửa công thức biên (`RuleMetricsCalculator`)**: Phân biệt trường hợp mẫu số bằng `0` (`Double.NaN` -> lưu `NULL` an toàn trong MariaDB thay vì trả `0.0` âm thầm), xử lý `Conviction = +Infinity` rõ ràng khi `confidence = 1.0`.
- **Sửa rò rỉ chỉ số đánh giá & Tách trạng thái Validation/Test (`ModelEvaluationService`)**: Loại bỏ nhánh fallback từ `validationLift`/`testLift` sang Train Lift trong `computeMedianLift`; tách cột `validation_evidence_status` và `test_evidence_status`; phân biệt rõ `Strict Retention`, `Relaxed Retention`, `Positive Retention` và `Insufficient Evidence Rate`.
- **Vòng đời quản lý mô hình (`ModelVersionService`)**: Chặn đóng gói/kích hoạt mô hình nếu không phải tập `TRAIN`, bắt buộc hoàn tất cả đánh giá `VALIDATION` & `TEST`, hỗ trợ `approve`, `activate` đồng bộ hóa khóa và `rollbackToPrevious`.

### P1 — Nâng cấp EDA, Đối chiếu Baseline, Statistical CI & RealExperimentRunner
- **EDA chuyên sâu (`DataAnalysisService`)**: Bổ sung thống kê `PATIENTS.csv` (100) vs bệnh nhân có kê đơn (94), `ADMISSIONS.csv` (129) vs đợt có kê đơn (122), tỷ lệ trùng lặp, tỷ lệ thuốc hiếm, thống kê `DRUG_TYPE`, `ROUTE`, phân bố thuốc theo bệnh nhân/đợt nhập viện, phân bố theo chương ICD-9 (`DIAGNOSES_ICD.csv`), so sánh trước/sau chuẩn hóa.
- **Mở rộng Baseline & Metric đánh giá**: Thêm 3 baseline mới (`Jaccard`, `Conditional Probability`, `Cosine Similarity`) bên cạnh `Popularity` và `Pairwise Co-occurrence`; bổ sung `MRR`, `NDCG@K`, `Macro/Micro F1@K`, `QueryCoverage`, `ItemCoverage`, 6 công thức xếp hạng luật và đánh giá đa tỷ lệ ẩn (`Hide-1`, `10%`, `30%`, `50%`).
- **Bộ chọn mô hình khách quan (`ModelSelectionService`)**: Chọn mô hình thuần trên tập `VALIDATION`, thưởng thuật toán thực thi nhanh/ít bộ nhớ (như `FP_GROWTH`) khi chất lượng luật tương đương thay vì thiên vị `APRIORI` theo thứ tự vòng lặp.
- **Thực nghiệm toàn diện (`RealExperimentRunner`)**: Đọc trực tiếp `experiments/configs/experiment_grid.json`, chạy cả `ADMISSION` và `TEMPORAL`, ablation `excludeBaseFluids`, benchmark đa vòng lặp có JVM warm-up (median/IQR/min/max), Group 5-Fold CV theo `subject_id`, Bootstrap 95% CI (200 lần lấy mẫu lại theo bệnh nhân) và Scalability (25/50/75/100%).

### P2 — Tích hợp Đơn thuốc AJAX, Cấu hình Di động, Bảo mật & Scripts
- **Màn hình Lập đơn thuốc (`prescription_form.html`)**: Tích hợp khung AJAX/Fetch (`POST /api/recommendations`) phân tích trực tiếp tổ hợp thuốc, hiển thị phiên bản mô hình, độ hỗ trợ/tin cậy/Lift, tín hiệu TWOSIDES kèm nguồn gốc và tuyên bố miễn trừ lâm sàng (không tự động thêm thuốc hay gợi ý liều).
- **Truy xuất nguồn gốc & Kiểm soát quyền (`RecommendationService`, `SecurityConfig`, `GlobalExceptionHandler`)**: Vai trò `DOCTOR` chỉ gọi được mô hình `ACTIVE`; từ chối khớp mù và báo rõ `unmappedDrugs`; bổ sung `source_id`, `source_version`, `signal_type`, `mapping_confidence` cho `drug_interaction_signals`.
- **Cấu hình chuẩn & CI/CD**: Tham số hóa toàn bộ DB env vars và thư mục tạm `${APP_TEMP_DIR:${java.io.tmpdir}}` (không phụ thuộc cứng `D:/temp`); bổ sung profile `demo`/`dev`/`experiment`, scripts PowerShell `scripts/*.ps1` và GitHub Actions `.github/workflows/ci.yml`.
