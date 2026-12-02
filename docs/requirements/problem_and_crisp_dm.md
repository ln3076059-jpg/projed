# TÀI LIỆU ĐẶC TẢ BÀI TOÁN, TỔNG QUAN KHOA HỌC & TỪ ĐIỂN DỮ LIỆU (CRISP-DM)

## 1. Hiểu bài toán (CRISP-DM Giai đoạn 1: Business Understanding)

### 1.1. Mô tả bài toán
Trong môi trường điều trị nội trú và hồi sức tích cực (ICU), mỗi đợt nhập viện thường ghi nhận đồng thời nhiều thuốc điều trị khác nhau. Khi dữ liệu kê đơn đạt quy mô hàng nghìn đến hàng triệu bản ghi, việc thống kê thủ công các cặp hoặc tổ hợp thuốc hay dùng cùng nhau là không khả thi.

Bài toán trọng tâm được xác định là **Khai phá luật kết hợp (Association Rule Mining)** — một phương pháp **học không giám sát (unsupervised learning)** nhằm phát hiện các tập thuốc phổ biến và luật suy diễn thống kê $X \Rightarrow Y$ từ dữ liệu kê đơn lịch sử thật, đồng thời tích hợp mô hình đã kiểm chứng vào hệ thống quản lý bệnh viện trên nền tảng **Java Spring Boot + MariaDB**.

### 1.2. Câu hỏi nghiên cứu (Research Questions)
- **RQ1 (Tính tương đương thuật toán):** Thuật toán **Apriori** và **FP-Growth** tự cài đặt bằng Java có tạo ra tập phổ biến và tập luật kết hợp đồng nhất về mặt toán học khi sử dụng cùng tập giao dịch, cùng bộ tham số (`minSupport`, `minConfidence`, `minLift`, `minSupportCount`, `maxItemsetSize`) và cùng định nghĩa chỉ số hay không?
- **RQ2 (Ảnh hưởng của cách biểu diễn giao dịch và tiền xử lý):** Phương pháp tạo giao dịch **ADMISSION** (gom theo đợt nhập viện `hadm_id`) và **TEMPORAL** (gom theo ngày/cửa sổ thời gian `startdate–enddate`), cùng cấu hình lọc dung môi nền (`excludeBaseFluids = true/false`), ảnh hưởng như thế nào đến số lượng giao dịch, độ dài giao dịch, số lượng tập phổ biến/luật, chất lượng khôi phục thuốc và độ ổn định trên tập Validation/Test?
- **RQ3 (Khả năng khôi phục thuốc bị che giấu so với Baseline):** Phương pháp khai phá luật kết hợp (và các chiến lược xếp hạng luật trên tập Validation) có khôi phục được thuốc bị che giấu tốt hơn hoặc bù đắp những tình huống ngữ cảnh mà các phương pháp cơ sở (`Popularity`, `Pairwise Co-occurrence`, `Jaccard`, `Conditional Probability`, `Cosine Similarity`) không nắm bắt hết hay không?
- **RQ4 (Hiệu năng thực thi, bộ nhớ và khả năng mở rộng):** Thời gian thực thi, mức sử dụng bộ nhớ (đo qua nhiều vòng lặp có JVM warm-up) và khả năng mở rộng theo kích thước dữ liệu (`25%`, `50%`, `75%`, `100%` số bệnh nhân) giữa Apriori và FP-Growth khác biệt ra sao trên dữ liệu y tế thực tế?

*Lưu ý khoa học:* Tài liệu đặc tả **không đặt trước kết luận** rằng FP-Growth luôn vượt trội ở mọi ngưỡng thưa hay luật kết hợp luôn thắng mọi baseline trên mọi chỉ số `@K`. Mọi kết luận chỉ được rút ra sau khi chạy thực nghiệm đối chứng thực tế trên dữ liệu sau khi khóa tiêu chí chọn mô hình trên Validation.

### 1.3. Tiêu chí đánh giá thành công có thể đo lường
1. **Tính xác thực và minh bạch dữ liệu:** 100% dữ liệu khai phá đến từ nguồn công khai hợp lệ (PhysioNet MIMIC-III Clinical Database Demo v1.4, giấy phép ODbL v1.0), có `dataset_manifest.json` với mã băm SHA-256, phân biệt rõ số lượng dòng kê đơn (`10.398`), số bệnh nhân (`100` tổng / `94` có kê đơn), số đợt nhập viện (`129` tổng / `122` có kê đơn).
2. **Độ chính xác cài đặt thuật toán:** Sai khác tập phổ biến và tập luật giữa Apriori, FP-Growth và thuật toán vét cạn kiểm chứng (Brute-Force Oracle) trên các bộ dữ liệu kiểm thử ngẫu nhiên là **0%**.
3. **Không rò rỉ dữ liệu (Zero Leakage):** Chia tập theo `subject_id` (Train/Validation/Test = 70/15/15%), khẳng định giao tập bệnh nhân bằng 0; chỉ mô hình từ tập `TRAIN` mới được phép phê duyệt/kích hoạt; không dùng metric tập Train khi đánh giá Validation/Test.
4. **Đo lường chất lượng mô hình đa chiều:** Báo cáo đầy đủ `Precision@K`, `Recall@K`, `HitRate@K`, `Macro/Micro F1@K`, `MRR`, `NDCG@K`, `QueryCoverage`, `ItemCoverage` ở các tỷ lệ ẩn thuốc (`Hide-1`, `10%`, `30%`, `50%`), kèm tỷ lệ bảo toàn luật (`Strict/Relaxed/Positive Retention`), `Insufficient Evidence Rate`, độ ổn định qua Group K-Fold và Bootstrap 95% CI.
5. **Tích hợp phần mềm đầy đủ:** Hệ thống Spring Boot + MariaDB chạy ổn định với phân quyền `ADMIN`/`DOCTOR`, quản lý phiên bản tiền xử lý/mô hình bất biến và tích hợp **Phân tích tổ hợp thuốc** trực tiếp vào màn hình lập đơn thuốc.

### 1.4. Phạm vi và giới hạn lâm sàng bắt buộc
- Hệ thống là **sản phẩm nghiên cứu học thuật**, chỉ phục vụ tra cứu quy luật đồng xuất hiện thống kê trong dữ liệu lịch sử.
- **Không** tự động kê đơn, **không** đề xuất liều lượng điều trị, **không** thay thế quyết định chuyên môn của bác sĩ.
- Luật kết hợp chỉ phản ánh mối liên hệ đồng xuất hiện thống kê, **không phải quan hệ nhân quả** và không chứng minh hiệu quả hoặc độ an toàn lâm sàng của thuốc.

### 1.5. Bảng đối chiếu yêu cầu đề tài (Mục 2.2 – 2.6)

| Mục đề tài | Yêu cầu cốt lõi | Thành phần hệ thống đáp ứng | Trạng thái kiểm chứng |
|---|---|---|---|
| **2.2** Quản lý dữ liệu nguồn & EDA | Nhập/lưu dữ liệu MIMIC-III, báo cáo chất lượng dữ liệu, thống kê mô tả đa chiều | `datasets`, `raw_prescriptions`, `dataset_versions`, `DataAnalysisService`, `/eda` | Đã có & đang nâng cấp EDA chuyên sâu |
| **2.3** Tiền xử lý & Biểu diễn giao dịch | Làm sạch, chuẩn hóa tên thuốc, xử lý `BASE`, tạo giao dịch `ADMISSION` & `TEMPORAL`, chia tập theo `subject_id` | `DataPreprocessingService`, `preprocessing_runs`, `split_manifests`, `versioned_drug_mappings` | Đang nâng cấp chống ghi đè & sửa regex `*NF*` |
| **2.4** Cài đặt thuật toán & Thực nghiệm | Tự cài đặt Apriori & FP-Growth, công thức Support/Confidence/Lift/Leverage/Conviction, thực nghiệm grid đa tham số | `AprioriAlgorithm`, `FPGrowthAlgorithm`, `AssociationRuleGenerator`, `RealExperimentRunner` | Đang nâng cấp full grid, multi-run & stats CI |
| **2.5** Đánh giá, So sánh Baseline & Quản lý mô hình | Đánh giá Validation/Test độc lập, đối chiếu baseline, chọn và quản lý vòng đời phiên bản mô hình | `ModelEvaluationService`, `ModelSelectionService`, `ModelVersionService`, `/evaluation`, `/models` | Đang sửa leakage metric & nâng cấp lifecycle |
| **2.6** Tích hợp Website Quản lý Bệnh viện | Quản lý bệnh nhân/đợt nhập viện/thuốc/đơn thuốc minh họa + tích hợp tra cứu tổ hợp thuốc & cảnh báo TWOSIDES | `WebHospitalController`, `RecommendationService`, `prescription_form.html`, `/recommendations` | Đang tích hợp AJAX phân tích tại form đơn thuốc |

---

## 2. Tổng quan tài liệu khoa học (CRISP-DM Giai đoạn 2)

1. **Agrawal, R., Imielinski, T., & Swami, A. (1993).** *Mining Association Rules between Sets of Items in Large Databases.* ACM SIGMOD, pp. 207–216.
2. **Agrawal, R., & Srikant, R. (1994).** *Fast Algorithms for Mining Association Rules.* VLDB, pp. 487–499.
3. **Han, J., Pei, J., & Yin, Y. (2000).** *Mining Frequent Patterns without Candidate Generation.* ACM SIGMOD, pp. 1–12.
4. **Johnson, A. E. W., et al. (2016).** *MIMIC-III, a freely accessible critical care database.* Scientific Data, 3, 160035.
5. **Tatonetti, N. P., Ye, P. P., Daneshjou, R., & Altman, R. B. (2012).** *Data-driven prediction of drug effects and interactions.* Science Translational Medicine, 4(125), 125ra31 (nguồn tham khảo cảnh báo TWOSIDES, không dùng làm chứng cứ hiệu quả điều trị và không gán thuật toán Apriori cho công trình này).
6. **Fournier-Viger, P., et al. (2016).** *The SPMF Open-Source Data Mining Library.* PKDD/ECML.
7. **Chapman, P., et al. (2000).** *CRISP-DM 1.0: Step-by-step data mining guide.*

---

## 3. Data Dictionary (`PRESCRIPTIONS.csv` - MIMIC-III v1.4)

| Thuộc tính | Kiểu dữ liệu | Vai trò | Mô tả & Xử lý trong hệ thống |
|---|---|---|---|
| `row_id` | BIGINT | Khóa dòng gốc | Lưu đối chiếu trong `raw_prescriptions.mimic_row_id` |
| `subject_id` | BIGINT | Khóa bệnh nhân | Dùng để chia tập Train/Validation/Test (70/15/15) tránh rò rỉ dữ liệu |
| `hadm_id` | BIGINT | Khóa đợt nhập viện | Định danh giao dịch trong phương pháp `ADMISSION` |
| `icustay_id` | BIGINT | Đợt ICU (có thể null) | Lưu tham khảo và thống kê tỷ lệ thiếu |
| `startdate` | DATETIME | Ngày bắt đầu kê đơn | Kiểm tra hợp lệ ngày và gom cửa sổ `TEMPORAL` |
| `enddate` | DATETIME | Ngày kết thúc kê đơn | Kiểm tra `enddate >= startdate` và độ rộng khoảng thời gian kê đơn |
| `drug_type` | VARCHAR | `MAIN` / `BASE` / `ADDITIVE` | Có tùy chọn lọc bỏ `BASE` (dung môi pha truyền) có kiểm soát trong `preprocessing_configs` |
| `drug` | VARCHAR | Tên thuốc gốc | Tên dự phòng nếu `drug_name_generic` bị thiếu |
| `drug_name_generic` | VARCHAR | Tên generic chuẩn | Ưu tiên làm tên chuẩn hóa nếu không rỗng/placeholder |
| `drug_name_poe` | VARCHAR | Tên trong hệ thống POE | Lưu đối chiếu nguồn gốc và thống kê thiếu |
| `ndc`, `gsn` | VARCHAR | Mã thuốc quốc gia/GSN | Thống kê tỷ lệ thiếu và tra cứu chuẩn hóa |
| `route` | VARCHAR | Đường dùng (`PO`, `IV`,...) | Tham gia khóa khử trùng lặp bản ghi và thống kê EDA |
| `dose_val_rx`, `dose_unit_rx` | VARCHAR | Giá trị và đơn vị liều | Chỉ dùng thống kê mô tả, **không** dùng để đề xuất liều |
