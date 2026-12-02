# BÁO CÁO ĐỒ ÁN HỌC PHẦN: NHẬP MÔN KHAI PHÁ DỮ LIỆU VÀ MÁY HỌC

**Đề tài:** Ứng dụng kỹ thuật khai phá luật kết hợp tích hợp vào hệ thống quản lý bệnh viện trên công nghệ Java để giải quyết bài toán kết hợp thuốc điều trị.  
**Repository:** `https://github.com/ln3076059-jpg/projed`  
**Mã thực nghiệm chuẩn hóa mới nhất:** `EXP-20261203-003021` (ngày 2026-12-03)

---

## CHƯƠNG 1. ĐẶT VẤN ĐỀ & PHÂN TÍCH NGHIỆP VỤ (CRISP-DM)

### 1.1. Bối cảnh và mục tiêu nghiên cứu
Trong điều trị nội trú và hồi sức tích cực (ICU), mỗi đợt nhập viện thường sử dụng đồng thời nhiều hoạt chất thuốc (trung vị **31,0 thuốc/đợt** trong tập MIMIC-III Demo v1.4 sau lọc). Việc phát hiện các tổ hợp thuốc hay xuất hiện đồng thời bằng phương pháp thống kê thủ công gặp nhiều hạn chế khi quy mô đơn thuốc mở rộng. Hệ thống **HospitalDrugMining** được xây dựng trên nền tảng **Java 17 + Spring Boot 3.3.5 + MariaDB 10.4 (XAMPP) + SB Admin 2** nhằm:
1. Thực hiện toàn bộ quy trình **CRISP-DM** cho bài toán **Khai phá luật kết hợp (Association Rule Mining)** trên dữ liệu thật **PhysioNet MIMIC-III Clinical Database Demo v1.4**.
2. Tự cài đặt từ đầu hai thuật toán **Apriori** và **FP-Growth**, chia sẻ chung bộ sinh luật và tính toán các độ đo `Support`, `Confidence`, `Lift`, `Leverage`, `Conviction`.
3. Đánh giá khách quan trên tập độc lập theo bệnh nhân (`TRAIN / VALIDATION / TEST = 70% / 15% / 15%`), đối chiếu với 5 mô hình cơ sở (`Popularity`, `Pairwise Co-occurrence`, `Jaccard`, `Conditional Probability`, `Cosine`).
4. Tích hợp mô hình đã kiểm chứng vào quy trình lập đơn thuốc của bệnh viện kèm cảnh báo tương tác tham khảo từ `TWOSIDES (Tatonetti et al., 2012)`.

### 1.2. Các câu hỏi nghiên cứu (Research Questions)
- **RQ1 (Tính tương đương):** Apriori và FP-Growth tự cài đặt bằng Java có sinh ra cùng tập phổ biến và cùng tập luật kết hợp trên cùng dữ liệu, ngưỡng tham số và định nghĩa chỉ số hay không?
- **RQ2 (Biểu diễn giao dịch & lọc dung môi):** Cách tạo giao dịch `ADMISSION` vs `TEMPORAL`, và tùy chọn `excludeBaseFluids`, ảnh hưởng thế nào đến quy mô luật và độ ổn định qua tập Validation/Test?
- **RQ3 (Khả năng khôi phục thuốc vs Baselines):** Luật kết hợp và các công thức xếp hạng luật khôi phục thuốc bị che giấu tốt ra sao so với 5 baseline cơ sở?
- **RQ4 (Hiệu năng & khả năng mở rộng):** Thời gian thực thi (đo qua 5 vòng lặp sau warm-up JVM) và tốc độ tăng theo tỷ lệ dữ liệu `25% -> 100%` giữa Apriori và FP-Growth khác biệt thế nào?

### 1.3. Phạm vi, giới hạn lâm sàng và đạo đức dữ liệu
- Hệ thống là sản phẩm nghiên cứu học thuật; **không tự động kê đơn**, **không gợi ý liều lượng**, và **không thay thế bác sĩ**.
- Mối liên hệ đồng xuất hiện thống kê ($X \Rightarrow Y$) **không chứng minh hiệu quả điều trị hoặc độ an toàn lâm sàng**. Việc không hiển thị tín hiệu bất lợi không có nghĩa là tổ hợp thuốc an toàn.
- Chỉ sử dụng dữ liệu công khai hợp lệ **MIMIC-III Demo v1.4** (giấy phép **ODbL v1.0**), không đưa dữ liệu y tế hạn chế quyền truy cập hoặc thông tin xác thực lên GitHub.

---

## CHƯƠNG 2. DỮ LIỆU, PHƯƠNG PHÁP & KIẾN TRÚC HỆ THỐNG

### 2.1. Kiểm chứng nguồn dữ liệu thật (`datasets/dataset_manifest.json`)
Toàn bộ thực nghiệm được chạy trên bộ dữ liệu chính thức `MIMIC-III Clinical Database Demo v1.4` (`https://physionet.org/content/mimiciii-demo/1.4/`):
- `PATIENTS.csv` (8.605 bytes, **100 bệnh nhân** giải danh, SHA-256: `f65803...`).
- `ADMISSIONS.csv` (26.823 bytes, **129 đợt nhập viện**, SHA-256: `487e0b...`).
- `PRESCRIPTIONS.csv` (1.667.845 bytes, **10.398 dòng kê đơn gốc**, SHA-256: `053a01...`), ghi nhận trên **94 bệnh nhân** và **122 đợt nhập viện** có đơn thuốc (6 bệnh nhân / 7 đợt không phát sinh dòng kê đơn).
- `DIAGNOSES_ICD.csv` (48.997 bytes, **1.761 bản ghi chẩn đoán ICD-9**) và `D_ICD_DIAGNOSES.csv` (1.313.178 bytes, **14.567 mã từ điển**).

### 2.2. Phân tích khám phá dữ liệu (EDA thực tế từ `eda_summary.json`)
- **Chất lượng dữ liệu thô (10.398 dòng):** `drug` thiếu `0,00%`, `drug_name_generic` thiếu `44,49%`, `startdate` thiếu `0,00%`, `enddate` thiếu `0,01%`, `ndc` thiếu `0,01%`.
- **Phân bố theo `DRUG_TYPE`:** `MAIN` (**7.709** dòng), `BASE` (**2.617** dòng dung môi pha truyền), `ADDITIVE` (**72** dòng).
- **Phân bố theo đường dùng (`ROUTE`) dẫn đầu:** `IV` (5.312), `PO` (2.545), `IV DRIP` (828), `SC` (470), `PO/NG` (262).
- **Trước & sau làm sạch/chuẩn hóa (`DataPreprocessingService` v2.0):**
  - Tổng dòng hợp lệ: **6.957 dòng**; loại bỏ **3.441 dòng** (gồm **2.617** dung môi `BASE`, **792** bản ghi trùng lặp — tỷ lệ trùng `7,62%`, và **32** bản ghi lỗi ngày `enddate < startdate`).
  - Biến thể tên thuốc thô giảm từ **571** xuống **540 thuốc chuẩn hóa** (giảm `5,43%`), trong đó **203 thuốc hiếm** ($\le 2$ lần xuất hiện, chiếm `37,59%`).
  - Số thuốc duy nhất theo bệnh nhân (94 BN): `Min=5`, `Median=31,5`, `Mean=34,56`, `Max=139`, `IQR=20,75`.
  - Số thuốc duy nhất theo đợt nhập viện (122 đợt): `Min=5`, `Median=31,0`, `Mean=31,84`, `Max=132`, `IQR=16,75`.
  - Top chẩn đoán ICD-9 đi kèm kê đơn tập trung cao ở nhóm bệnh lý `Hệ Tuần hoàn (390-459)` (**11.491** lượt liên kết), `Nội tiết & Chuyển hóa (240-279)` (**7.936**), `Hệ Hô hấp (460-519)` (**5.475**), dẫn đầu là `4019 - Hypertension NOS` (53 lượt) và `42731 - Atrial fibrillation` (48 lượt).

### 2.3. Chuẩn hóa tên thuốc, phiên bản hóa & chống rò rỉ dữ liệu
1. **Sửa lỗi chuẩn hóa tên thuốc (AUD-01):** Sửa biểu thức xóa nhãn `NF` bằng ranh giới từ `(?i)(?<![A-Z0-9])\*?NF\*?(?![A-Z0-9])` để bảo toàn tuyệt đối các tên thuốc chứa `"NF"` hợp lệ như `INFLUENZA`, `INTERFERON`, `SULFANILAMIDE`.
2. **Phiên bản hóa bất biến (`migration_v2_versioning.sql`):** Tạo bảng `dataset_versions`, `preprocessing_configs`, `preprocessing_runs`, `split_manifests`, `versioned_drug_mappings`, `experiment_runs`. Không ghi đè dữ liệu của mô hình đã phê duyệt.
3. **Chia tập theo `subject_id` (Zero Leakage):** 94 bệnh nhân có đơn thuốc được chia cố định với `seed=42` theo tỷ lệ `70% / 15% / 15%` -> `TRAIN` (90 đợt `ADMISSION`, 933 cửa sổ ngày `TEMPORAL`), `VALIDATION` (16 đợt `ADMISSION`, 140 cửa sổ `TEMPORAL`), `TEST` (16 đợt `ADMISSION`, 151 cửa sổ `TEMPORAL`, 14 bệnh nhân). `SplitManifest` khẳng định giao tập bệnh nhân giữa các tập luôn rỗng.
4. **Cổng kiểm soát vòng đời mô hình (`ModelVersionService`):** Chặn đóng gói từ `ALL/VALIDATION/TEST`, bắt buộc có đủ kết quả đánh giá `VALIDATION` và `TEST` trước khi `APPROVE`/`ACTIVE`, hỗ trợ `rollback`, và sửa dứt điểm lỗi rò rỉ `computeMedianLift` (không fallback về Train Lift) cũng như tách riêng `validation_evidence_status` và `test_evidence_status`.

---

## CHƯƠNG 3. KẾT QUẢ THỰC NGHIỆM KHOA HỌC & TÍCH HỢP HỆ THỐNG

Toàn bộ kết quả dưới đây trích xuất trực tiếp từ thực nghiệm **`EXP-20261203-003021`** chạy trên Java 17 + MariaDB với lưới tham số đầy đủ (`experiments/configs/experiment_grid.json`: 320 điểm thực nghiệm, 2 vòng warm-up + 5 vòng đo chuẩn cho mỗi điểm).

### 3.1. Trả lời RQ1 — Tính tương đương Apriori vs FP-Growth
- Trên **25 bài kiểm thử ngẫu nhiên** đối chứng với thuật toán vét cạn (`BruteForceAndStatisticalRigorTest`) và trên toàn bộ **320 cấu hình thực nghiệm** của MIMIC-III Demo (`EXP-20261203-003021`), số lượng vi phạm tương đương là **0** (`equivalenceViolations = 0`).
- Cùng tập giao dịch và bộ tham số, `Apriori` và `FP-Growth` tạo ra **100% tập phổ biến và tập luật giống hệt nhau**.

### 3.2. Trả lời RQ2 — So sánh `ADMISSION` vs `TEMPORAL` và Ablation `excludeBaseFluids`
1. **Ảnh hưởng lọc dung môi nền (`excludeBaseFluids` trên `ADMISSION` tại `minSup=0.10, minConf=0.50, minLift=1.2`):**
   - Giữ `BASE` (`excludeBaseFluids=false`): 8.531 itemsets -> **16.167 luật**.
   - Lọc bỏ `BASE` (`excludeBaseFluids=true`): 4.036 itemsets -> **7.184 luật** (giảm **55,6%** luật nhiễu gắn với dung môi truyền dịch thông thường).
2. **So sánh `ADMISSION` vs `TEMPORAL` (tại `minConf=0.50, minLift=1.2`):**

| Phương pháp | MinSup | Số GD Train | Itemsets | Số luật | Val F1@5 | Val NDCG@5 | Strict Retention | Relaxed Retention |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `ADMISSION` | 0.05 | 90 | 17.445 | 30.829 | 0.2432 | 0.2955 | 3,70% | 12,27% |
| `ADMISSION` | 0.10 | 90 | 4.036 | 7.184 | 0.1869 | 0.2748 | 12,95% | 26,98% |
| `ADMISSION` | 0.15 | 90 | 1.075 | 1.573 | 0.1786 | 0.2716 | 30,13% | 46,79% |
| `ADMISSION` | 0.20 | 90 | 465 | 521 | 0.2554 | 0.3615 | 51,63% | 69,48% |
| `TEMPORAL` | 0.05 | 933 | 2.575 | 3.874 | 0.2038 | 0.2471 | 29,30% | 34,90% |
| `TEMPORAL` | 0.08 | 933 | 748 | 814 | 0.2475 | 0.2968 | 54,05% | 61,18% |
| `TEMPORAL` | 0.10 | 933 | 414 | 457 | **0.2781** | **0.3395** | 62,80% | 70,68% |
| `TEMPORAL` | **0.15** | 933 | 142 | 132 | **0.2563** | 0.3281 | **75,00%** | **85,61%** |
| `TEMPORAL` | 0.20 | 933 | 61 | 31 | 0.1707 | 0.2471 | 70,97% | 80,65% |

- **Kiểm chứng chéo 5-Fold Group CV theo `subject_id` (`minSup=0.10, minConf=0.50`):**
  - `ADMISSION`: `F1@5` dao động `0.1344–0.2385` (trung bình ~`0.1710`), `RelaxedRetention` `30,08%–66,86%`.
  - `TEMPORAL`: `F1@5` dao động `0.1812–0.2339` (trung bình ~`0.2024`), `RelaxedRetention` **`73,04%–89,82%`**.
  - **Kết luận RQ2:** `TEMPORAL` hạn chế bùng nổ tổ hợp giả trong các ca ICU dài ngày và mang lại **độ ổn định luật vượt trội** trên dữ liệu mới so với `ADMISSION`.

### 3.3. Lựa chọn mô hình & Trả lời RQ3 — Đánh giá trên tập TEST, 5 Baselines và Phân tích trung thực
- Bộ chọn đa tiêu chí `ModelSelectionService` trên Validation đã chọn **`v2.0-FP_GROWTH-TEMPORAL-DEMO`** (`runCode = FP_-20261203003654382-3E18`, `minSup=0.15, minConf=0.50, minLift=1.20`, **132 luật**, `QueryCov=97,86%`, `StrictRetention=75,00%`, `RelaxedRetention=85,61%`, `Val F1@5=0.2563`, `Time=14ms`).
- **Kết quả đánh giá 1 lần cuối trên tập TEST (`151` giao dịch TEMPORAL / `14` bệnh nhân):**
  - Độ ổn định luật trên TEST: `StrictRetention = 44,70%`, `RelaxedRetention = 50,00%`, `InsufficientEvidenceRate = 36,36%`, `Median Lift (TEST) = 1.4869` (Validation: `1.3427`).
  - Đối chiếu 5 Baselines trên TEST (`baseline_comparison.csv`, che giấu 30% thuốc):

| Giá trị K | Mô hình | Precision@K | Recall@K | HitRate@K | F1@K | MRR | NDCG@K |
|---:|---|---:|---:|---:|---:|---:|---:|
| 3 | `ARM (LIFT_X_CONF)` | 0.2163 | 0.1170 | 0.5298 | 0.1518 | 0.4029 | 0.2372 |
| 3 | `Popularity` | 0.2340 | 0.1384 | 0.5364 | 0.1740 | 0.4007 | 0.2523 |
| 3 | `ConditionalProbability` | 0.2539 | 0.1469 | 0.5828 | 0.1861 | 0.4426 | 0.2773 |
| 3 | `Cosine` | 0.2494 | 0.1439 | 0.5695 | 0.1825 | 0.4547 | 0.2802 |
| 5 | `ARM (LIFT_X_CONF)` | 0.1523 | 0.1336 | 0.5695 | **0.1423** | 0.4121 | 0.1937 |
| 5 | `Popularity` | 0.2172 | 0.2011 | 0.7285 | 0.2089 | 0.4454 | 0.2498 |
| 5 | `PairwiseCooccurrence` | 0.2199 | 0.2037 | 0.7219 | 0.2115 | 0.4547 | 0.2567 |
| 5 | `Jaccard` | 0.2159 | 0.2022 | 0.7285 | 0.2088 | 0.4806 | 0.2588 |
| 5 | **`Cosine`** | **0.2265** | **0.2081** | **0.7417** | **0.2169** | **0.4948** | **0.2694** |
| 10 | `ARM (LIFT_X_CONF)` | 0.0854 | 0.1465 | 0.5828 | 0.1079 | 0.4143 | 0.1789 |
| 10 | `Cosine` | 0.1722 | 0.3116 | 0.8609 | 0.2218 | 0.5107 | 0.2976 |

- **Khoảng tin cậy Bootstrap 95% (200 lần lấy mẫu lại theo 14 bệnh nhân TEST, `bootstrap_ci.json`):**
  - `ARM F1@5`: trung bình `0.1690` (`95% CI: [0.1216, 0.2227]`).
  - `Delta Precision@5 (ARM - Popularity)`: `-0.0592` (`95% CI: [-0.0886, -0.0346]`).
  - `Delta Precision@5 (ARM - Cooccurrence)`: `-0.0659` (`95% CI: [-0.0935, -0.0362]`).
- **Độ nhạy tỷ lệ che giấu & Chiến lược xếp hạng trên Validation (`ranking_ablation.csv`, `hide_ratio_sensitivity.csv`):**
  - Khi thay đổi công thức xếp hạng từ `LIFT_X_CONF` (`F1@5 = 0.2563, MRR = 0.5811`) sang **`CONFIDENCE`** (`F1@5 = 0.2641, P@5 = 0.2814, MRR = 0.6470, NDCG@5 = 0.3556`), chất lượng xếp hạng tăng rõ rệt. Luật có vế phải tổng quát (`ALL_CONSEQUENTS`) đạt độ phủ gợi ý tốt hơn lọc đơn (`SINGLE_CONSEQUENT`: `0.2490` F1@5).
  - Trên bài toán `HIDE_1` (ẩn 1 thuốc tại K=3), ARM (`0.1000`) vượt `Popularity` (`0.0833`) và tiệm cận `Co-occurrence` (`0.1024`), nhưng khi tăng `K=5, 10` hoặc trên tập TEST nhỏ, ngưỡng `minSupport = 0.15` chỉ giữ **132 luật** (`itemCoverage = 2,85%`) khiến các vị trí xếp hạng thấp bị trống, trong khi các baseline toàn cục luôn điền đủ K ứng viên.
- **Giải thích khoa học trung thực cho RQ3:** Trên tập Demo 100 bệnh nhân, mô hình ARM tinh gọn (`minSup=0.15`) mạnh về **tính giải thích tường minh theo điều kiện đa tiền đề** ($X \Rightarrow Y$ có `Lift > 1.48`) và độ ổn định luật (`85,61%` Val / `50,00%` Test), nhưng **không vượt qua** các baseline tương đồng cặp toàn cục (`Cosine`, `Co-occurrence`) về chỉ số khôi phục Top-K trên TEST do độ bao phủ danh mục hạn chế khi đặt `minSupport` cao để ưu tiên độ tin cậy luật.

### 3.4. Trả lời RQ4 — Hiệu năng thực thi và Khả năng mở rộng (`experiment_comparison.csv`, `scalability_results.csv`)
- **So sánh trung vị thời gian (5 vòng lặp sau warm-up):**
  - `ADMISSION` (`90 tx`, `minSup=0.05`, 30.829 luật): `Apriori = 3.151,024 ms` (`IQR 142,41 ms`) vs `FP-Growth = 531,856 ms` (`IQR 28,55 ms`, nhanh hơn **5,92 lần**).
  - `TEMPORAL` (`933 tx`, `minSup=0.05`, 3.874 luật): `Apriori = 1.084,952 ms` (`IQR 114,51 ms`) vs `FP-Growth = 73,573 ms` (`IQR 5,65 ms`, nhanh hơn **14,75 lần**).
- **Khả năng mở rộng theo tỷ lệ bệnh nhân TRAIN `TEMPORAL` (`minSup=0.08`):**

| Tỷ lệ | Bệnh nhân | Giao dịch | Apriori Median (ms) | FP-Growth Median (ms) | Luật |
|---:|---:|---:|---:|---:|---:|
| 25% | 17 | 144 | 22,311 | 10,500 | 2.075 |
| 50% | 33 | 415 | 78,913 | 15,078 | 2.430 |
| 75% | 50 | 805 | 139,275 | 14,060 | 786 |
| 100% | 66 | 933 | 161,299 | **29,802** | 814 |

`FP-Growth` tăng trưởng thời gian rất phẳng và nhanh hơn Apriori **5,41 lần** ở mốc 100% dữ liệu.

### 3.5. Tích hợp hệ thống quản lý bệnh viện & Kiểm thử tự động
- Màn hình lập đơn thuốc (`/prescriptions/new`) tích hợp khung phân tích tổ hợp thuốc AJAX/Fetch thời gian thực gọi `POST /api/recommendations` (bảo vệ bằng CSRF + phân quyền `ROLE_DOCTOR` chỉ tra cứu mô hình `ACTIVE`), cảnh báo ngay thuốc chưa có trong từ điển (`unmappedDrugs`), hiển thị bảng luật đồng xuất hiện và tín hiệu bất lợi tham khảo `TWOSIDES` kèm mã nguồn (`source_id`, `signal_type`, `mapping_confidence`).
- Toàn bộ hệ thống kiểm thử mở rộng **9/9 test PASS** trên `mvn test`, gồm kiểm chứng brute-force oracle 25 vòng ngẫu nhiên, chống rò rỉ dữ liệu bệnh nhân, kiểm tra cổng vòng đời & rollback mô hình, và kiểm thử bảo mật CSRF/RBAC.
