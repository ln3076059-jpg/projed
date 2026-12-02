# BÁO CÁO ĐỒ ÁN HỌC PHẦN NHẬP MÔN KHAI PHÁ DỮ LIỆU VÀ MÁY HỌC

**Đề tài:** Ứng dụng kỹ thuật khai phá luật kết hợp tích hợp vào hệ thống quản lý bệnh viện trên công nghệ Java để giải quyết bài toán kết hợp thuốc điều trị (*HospitalDrugMining*).

---

## CHƯƠNG 1. TỔNG QUAN VÀ CƠ SỞ LÝ THUYẾT

### 1.1. Lý do chọn đề tài
Trong điều trị nội trú và hồi sức tích cực (ICU), mỗi bệnh nhân thường được kê nhiều loại thuốc phối hợp trong cùng một đợt nhập viện. Dữ liệu kê đơn tích lũy qua thời gian rất lớn, khiến việc nhận diện các tổ hợp thuốc thường xuất hiện cùng nhau bằng thống kê thủ công trở nên khó khăn. Kỹ thuật khai phá luật kết hợp cho phép phát hiện các quy luật đồng xuất hiện tiềm ẩn một cách có hệ thống và tích hợp kết quả thành công cụ tra cứu trực tiếp trên phần mềm bệnh viện.

### 1.2. Mục tiêu nghiên cứu
- Xây dựng pipeline khai phá dữ liệu hoàn chỉnh bằng Java: thu thập $\rightarrow$ EDA $\rightarrow$ tiền xử lý $\rightarrow$ tạo tập giao dịch $\rightarrow$ chia tập theo bệnh nhân (`SUBJECT_ID`) $\rightarrow$ Apriori & FP-Growth $\rightarrow$ đánh giá Validation/Test $\rightarrow$ triển khai web Spring Boot.
- Cài đặt tường minh thuật toán **Apriori** và **FP-Growth** bằng Java, kiểm chứng tính tương đương bằng Unit Test.
- Đánh giá khách quan bằng `Support`, `Confidence`, `Lift`, `Leverage`, `Conviction`, độ ổn định luật và bài toán khôi phục item bị che giấu (`Precision@K`, `Recall@K`, `HitRate@K`, `F1@K`, `Coverage`) đối chiếu với hai baseline.
- Tích hợp mô hình được lựa chọn vào chức năng **Phân tích tổ hợp thuốc** kèm cảnh báo tham khảo từ dữ liệu tương tác bất lợi.

### 1.3. Đối tượng và phạm vi nghiên cứu
- **Đối tượng:** Dữ liệu kê đơn lịch sử từ tập dữ liệu công khai **MIMIC-III Clinical Database Demo v1.4** (PhysioNet).
- **Phạm vi:** Hỗ trợ tra cứu thống kê các thuốc thường xuất hiện đồng thời. Hệ thống **không** tự động kê đơn, **không** gợi ý liều dùng, **không** thay thế quyết định chuyên môn của bác sĩ và **không** kết luận an toàn/hiệu quả lâm sàng chỉ từ luật kết hợp.

### 1.4. Tổng quan khai phá dữ liệu, học máy và quy trình CRISP-DM
Bài toán thuộc nhóm **học không giám sát (Unsupervised Learning)**. Dự án tuân thủ đầy đủ 6 giai đoạn của quy trình **CRISP-DM**: Business Understanding $\rightarrow$ Data Understanding $\rightarrow$ Data Preparation $\rightarrow$ Modeling $\rightarrow$ Evaluation $\rightarrow$ Deployment.

### 1.5. Cơ sở lý thuyết khai phá luật kết hợp
Cho tập giao dịch $D$ gồm $N$ giao dịch, tập item $I$:
- **Support:** $\text{Support}(X \rightarrow Y) = \frac{\text{Count}(X \cup Y)}{N}$
- **Confidence:** $\text{Confidence}(X \rightarrow Y) = \frac{\text{Support}(X \cup Y)}{\text{Support}(X)}$
- **Lift:** $\text{Lift}(X \rightarrow Y) = \frac{\text{Confidence}(X \rightarrow Y)}{\text{Support}(Y)}$
  - $\text{Lift} > 1$: đồng xuất hiện dương; $\text{Lift} = 1$: độc lập thống kê; $\text{Lift} < 1$: đồng xuất hiện ít hơn kỳ vọng độc lập.
- **Leverage:** $\text{Leverage}(X \rightarrow Y) = \text{Support}(X \cup Y) - \text{Support}(X)\cdot\text{Support}(Y)$
- **Conviction:** $\text{Conviction}(X \rightarrow Y) = \frac{1 - \text{Support}(Y)}{1 - \text{Confidence}(X \rightarrow Y)}$

**Phân biệt luật kết hợp và quan hệ nhân quả:** Luật $X \rightarrow Y$ chỉ phản ánh tần suất xuất hiện đồng thời trong dữ liệu lịch sử, không chứng minh $X$ gây ra $Y$ hay $X$ cần được kê kèm $Y$ trong mọi ca lâm sàng.

### 1.6. Thuật toán Apriori và FP-Growth
- **Apriori** (Agrawal & Srikant, 1994): Sinh tập ứng viên $C_k$ từ $L_{k-1}$, tỉa theo tính chất đóng xuôi (mọi tập con $(k-1)$ phải phổ biến), quét tập giao dịch nhiều vòng.
- **FP-Growth** (Han, Pei & Yin, 2000): Nén tập giao dịch vào cây `FP-Tree` cùng `HeaderTable`, khai phá đệ quy `Conditional Pattern Base` và `Conditional FP-Tree` không sinh ứng viên.

### 1.7. Tổng quan nghiên cứu liên quan
- Agrawal, Imielinski & Swami (1993) và Agrawal & Srikant (1994) đặt nền tảng Apriori.
- Han, Pei & Yin (2000) đề xuất FP-Growth khắc phục nút thắt sinh ứng viên.
- Johnson et al. (2016) công bố cơ sở dữ liệu ICU MIMIC-III.
- Tatonetti et al. (2012) phát triển phương pháp phát hiện tín hiệu tương tác thuốc bất lợi (TWOSIDES), được dự án sử dụng làm nguồn tham chiếu cảnh báo cặp thuốc (không dùng để chứng minh hiệu quả điều trị và không quy gán thuật toán Apriori cho bài báo này).

---

## CHƯƠNG 2. PHÂN TÍCH DỮ LIỆU, XÂY DỰNG VÀ ĐÁNH GIÁ MÔ HÌNH

### 2.1. Nguồn dữ liệu và mô tả tập dữ liệu thật
Dự án sử dụng trực tiếp bộ dữ liệu chính thức **MIMIC-III Clinical Database Demo v1.4** tải từ PhysioNet (`https://physionet.org/content/mimiciii-demo/1.4/`):
- `PRESCRIPTIONS.csv`: **10.398** dòng bản ghi kê đơn.
- `PATIENTS.csv`: **100** bệnh nhân ICU ẩn danh.
- `ADMISSIONS.csv`: **129** đợt nhập viện.
- `DIAGNOSES_ICD.csv` (**1.761** bản ghi chẩn đoán) & `D_ICD_DIAGNOSES.csv` (**14.567** mã ICD-9).

**Hạn chế kích thước mẫu:** Bản Demo chỉ chứa 100 bệnh nhân hồi sức tích cực, do đó độ khái quát còn hạn chế; hệ thống đã thiết kế sẵn pipeline chuẩn hóa theo schema MIMIC-III v1.4 để mở rộng sang bản đầy đủ khi có quyền truy cập hợp lệ từ PhysioNet.

### 2.2. Kết quả phân tích khám phá dữ liệu (EDA) & Tiền xử lý
Thực thi trên module `DataPreprocessingService` và `DataAnalysisService` (`datasets/processed/preprocessing_summary.csv` & `experiments/results/eda_summary.json`):
- **Tổng số dòng gốc:** `10.398`
- **Tỷ lệ thiếu dữ liệu gốc:** `drug`: `0.0%`, `drug_name_generic`: `44.49%`, `startdate`: `0.0%`, `enddate`: `0.01%`, `route`: `0.0%`, `ndc`: `0.01%`.
- **Tổng số dòng bị loại:** `3.441`, gồm:
  - Dung môi pha truyền (`drug_type = BASE`): `2.617` dòng (loại bỏ nhằm tránh nhiễu các luật tầm thường với dung môi như `0.9% Sodium Chloride`).
  - Bản ghi trùng lặp: `792` dòng.
  - Khoảng ngày bất thường (`enddate < startdate`): `32` dòng.
- **Số dòng hợp lệ sau làm sạch:** `6.957` dòng thuộc `94` bệnh nhân, `122` đợt nhập viện.
- **Số thuốc chuẩn hóa duy nhất:** giảm từ `571` tên thuốc thô xuống `540` mã thuốc chuẩn hóa (`D0001`..`D0540`).
- **Top thuốc phổ biến nhất:** `POTASSIUM CHLORIDE` (334), `FUROSEMIDE` (282), `SODIUM CHLORIDE 0.9% FLUSH` (193), `HEPARIN SODIUM` (175), `INSULIN - SLIDING SCALE` (170), `MAGNESIUM SULFATE` (149), `METOPROLOL TARTRATE` (124), `ACETAMINOPHEN` (118), `VANCOMYCIN` (101), `CALCIUM GLUCONATE` (100).
- **Top nhóm chẩn đoán ICD-9:** `4019 - Hypertension NOS` (53), `42731 - Atrial fibrillation` (48), `5849 - Acute kidney failure NOS` (45), `4280 - CHF NOS` (39).

### 2.3. Tạo tập giao dịch và chia dữ liệu
- **Chia dữ liệu theo `SUBJECT_ID` (seed = `42`):** 70% `TRAIN`, 15% `VALIDATION`, 15% `TEST` — đảm bảo cùng một bệnh nhân không xuất hiện đồng thời ở nhiều tập.
- **So sánh hai phương pháp tạo giao dịch:**
  1. **Admission-based (`ADMISSION`):** Tạo **122** giao dịch (`90` trong TRAIN). Đa số đợt điều trị ICU có 11–35 thuốc (phổ biến 21–35 thuốc: 55 đợt).
  2. **Temporal Window (`TEMPORAL`):** Tạo **1.224** giao dịch theo từng ngày có hiệu lực chồng lấn (`933` trong TRAIN).

### 2.4. Kết quả thực nghiệm so sánh Apriori và FP-Growth (Dữ liệu thật)
Cả hai thuật toán tự cài đặt đều tạo ra **chính xác cùng số tập phổ biến và số luật** tại mọi điểm tham số (trích từ `experiments/results/experiment_comparison.csv`, `MaxItemsetSize = 3`, `MinSupportCount = 3`, `MinLift = 1.2`, `ADMISSION`, `N_TRAIN = 90`):

| MinSup | MinConf | Frequent Itemsets | Số luật | Apriori (ms) | FP-Growth (ms) | Apriori Mem (MB) | FP-Growth Mem (MB) | Val F1@5 | Val Retention |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 0.25 | 0.60 | 195 | 114 | 20 | 14 | 3.00 | ~0.00 | 0.2090 | 79.82% |
| 0.25 | 0.70 | 195 | 88 | 16 | 7 | 3.50 | 1.50 | 0.1734 | 86.36% |
| **0.20** | **0.60** | **465** | **376** | **41** | **12** | **7.50** | **3.50** | **0.2392** | **70.74%** |
| 0.20 | 0.70 | 465 | 256 | 36 | 14 | 7.50 | 3.00 | 0.1997 | 73.83% |
| 0.15 | 0.60 | 1.075 | 1.172 | 112 | 19 | 20.00 | 8.00 | 0.2056 | 44.88% |
| 0.15 | 0.70 | 1.075 | 821 | 80 | 18 | 20.00 | 8.00 | 0.2320 | 43.36% |
| 0.12 | 0.60 | 2.290 | 3.071 | 240 | 49 | 48.00 | 19.00 | 0.1804 | 30.09% |
| 0.12 | 0.70 | 2.351* (itemset 2.290) | 2.351 | 218 | 47 | 47.50 | 19.00 | 0.2072 | 26.97% |

*Ghi chú: Trên `TEMPORAL` (`N_TRAIN = 933`, `MinSupport = 0.15`, `MinConfidence = 0.60`, `MinLift = 1.2`), FP-Growth chạy trong **16 ms**, thu được **142** tập phổ biến, **100** luật, độ ổn định trên Validation đạt **83.00%** và `Val F1@5 = 0.2429`.*

### 2.5. Đánh giá trên Validation, Test và đối chiếu Baseline
Trên cấu hình tốt nhất của phương pháp `ADMISSION` (`MinSupport = 0.20`, `MinConfidence = 0.60`, `MinLift = 1.2`, `376` luật):

| Tập đánh giá | K | Precision@K | Recall@K | HitRate@K | F1@K | Coverage | Rule Retention | Baseline Pop P@K | Baseline Co-oc P@K |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| VALIDATION | 3 | 0.3750 | 0.1372 | 0.6875 | 0.2009 | 1.0000 | 70.74% | 0.3333 | 0.3542 |
| VALIDATION | 5 | 0.3125 | 0.1937 | 0.8125 | 0.2392 | 1.0000 | 70.74% | 0.3000 | 0.3125 |
| VALIDATION | 10 | 0.1875 | 0.2307 | 0.8750 | 0.2069 | 1.0000 | 70.74% | 0.2438 | 0.2500 |
| **TEST** | 3 | 0.3750 | 0.1375 | 0.8125 | 0.2012 | 1.0000 | 60.90% | 0.4583 | 0.4583 |
| **TEST** | 5 | 0.3375 | 0.2029 | **1.0000** | **0.2534** | 1.0000 | 60.90% | 0.3750 | 0.4000 |
| **TEST** | 10 | 0.2375 | 0.2786 | **1.0000** | **0.2564** | 1.0000 | 60.90% | 0.2625 | 0.2688 |

**Phân tích trung thực:** Trên tập Validation, mô hình luật kết hợp vượt Baseline Popularity ở `K = 3` (`0.3750` vs `0.3333`) và `K = 5` (`0.3125` vs `0.3000`). Trên tập Test (16 giao dịch), Baseline Popularity/Co-occurrence có `Precision@K` cao hơn do nhóm thuốc phổ thông ICU (`Potassium Chloride`, `Furosemide`) xuất hiện ở đa số ca bệnh, trong khi luật kết hợp đạt `HitRate@5 = 100%`, `Coverage = 100%` và tập trung vào các cặp thuốc có độ nâng cao (`Lift` từ `1.2` đến `2.75`, ví dụ `IPRATROPIUM BROMIDE NEB` $\leftrightarrow$ `ALBUTEROL 0.083% NEB SOLN` với `Confidence = 95–100%`, `Lift = 2.55–2.65`).

### 2.6. Lựa chọn mô hình
- **Apriori** và **FP-Growth** cho chất lượng tập luật và chỉ số khôi phục item **hoàn toàn tương đương**.
- Khi giảm `MinSupport` xuống `0.15` và `0.12`, **FP-Growth nhanh hơn 3.4–5.9 lần** (12 ms vs 41 ms ở `0.20`; 19 ms vs 112 ms ở `0.15`; 49 ms vs 240 ms ở `0.12`) và tiêu tốn bộ nhớ ít hơn ~2.5 lần.
- Phiên bản mô hình `v1.0-APRIORI-MIMIC3-DEMO` (cấu hình `MinSupport=0.20, MinConfidence=0.60, MinLift=1.2`, tương đương tập luật của `FP-Growth` cùng tham số) được kích hoạt phục vụ tra cứu tổ hợp thuốc.

---

## CHƯƠNG 3. XÂY DỰNG HỆ THỐNG VÀ TÍCH HỢP MÔ HÌNH

### 3.1. Kiến trúc phần mềm & Cơ sở dữ liệu
- **Backend:** Java 17, Spring Boot 3.3.5, Spring MVC, Spring Data JPA (Hibernate), Spring Security (BCrypt, phân quyền `ROLE_ADMIN` & `ROLE_DOCTOR`, CSRF), Apache Commons CSV.
- **Database:** XAMPP MariaDB 10.4 (`hospital_drug_mining`, UTF8MB4) gồm **26 bảng** tách biệt rõ nhóm nghiệp vụ minh họa (9 bảng) và nhóm khai phá dữ liệu DMML (17 bảng).
- **Frontend:** HTML5, CSS3, Bootstrap 5, Bootstrap Icons, Thymeleaf, Chart.js với 17 mục điều hướng đầy đủ.
- **Tài liệu sơ đồ:** Xem chi tiết 13 sơ đồ Mermaid trong `docs/diagrams/system_diagrams.md`.

### 3.2. Kiểm thử hệ thống
- `AssociationMiningAlgorithmTest`: 3/3 test case (tính toán thủ công, đối chiếu tương đương Apriori vs FP-Growth, biên ngưỡng support, item trùng, tập rỗng, sinh/tỉa ứng viên) — **PASS**.
- `HospitalDrugMiningIntegrationTest`: Kiểm thử tích hợp toàn bộ Spring Boot Context, phân quyền `ADMIN`/`DOCTOR`, pipeline nhập CSV $\rightarrow$ tiền xử lý $\rightarrow$ Apriori/FP-Growth $\rightarrow$ Evaluation $\rightarrow$ kích hoạt mô hình $\rightarrow$ API `/api/recommendations` — **PASS**.

---

## KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

- **Kết quả đạt được:** Hoàn thành trọn vẹn hệ thống Java Spring Boot + MariaDB tích hợp pipeline khai phá luật kết hợp thuốc thực tế từ dữ liệu MIMIC-III Demo v1.4.
- **Hạn chế:** Quy mô bản Demo nhỏ (100 bệnh nhân) nên một số luật có tần suất xuất hiện ít trên tập kiểm thử bị gắn nhãn `INSUFFICIENT_EVIDENCE`; chưa tích hợp toàn bộ tệp nén TWOSIDES kích thước lớn.
- **Hướng phát triển:** Xin cấp quyền PhysioNet CITI để chạy pipeline trên MIMIC-III v1.4 bản đầy đủ (~46.000+ bệnh nhân), phân tầng khai phá theo nhóm mã bệnh ICD-9 và mở rộng danh mục đối chiếu tương tác thuốc.

---

## TÀI LIỆU THAM KHẢO (IEEE)

1. R. Agrawal, T. Imielinski, and A. Swami, "Mining association rules between sets of items in large databases," in *Proc. ACM SIGMOD Int. Conf. Management of Data*, 1993, pp. 207–216.
2. R. Agrawal and R. Srikant, "Fast algorithms for mining association rules in large databases," in *Proc. 20th Int. Conf. Very Large Data Bases (VLDB)*, 1994, pp. 487–499.
3. J. Han, J. Pei, and Y. Yin, "Mining frequent patterns without candidate generation," in *Proc. ACM SIGMOD Int. Conf. Management of Data*, 2000, pp. 1–12.
4. A. E. W. Johnson et al., "MIMIC-III, a freely accessible critical care database," *Scientific Data*, vol. 3, art. no. 160035, 2016.
5. N. P. Tatonetti, P. P. Ye, R. Daneshjou, and R. B. Altman, "Data-driven prediction of drug effects and interactions," *Science Translational Medicine*, vol. 4, no. 125, p. 125ra31, 2012.
6. P. Chapman et al., *CRISP-DM 1.0: Step-by-step data mining guide*, SPSS Inc., 2000.
7. P. Fournier-Viger et al., "The SPMF open-source data mining library version 2," in *ECML PKDD*, Springer, 2016, pp. 36–40.

---

## PHỤ LỤC: MẪU PHÂN CÔNG NHIỆM VỤ THÀNH VIÊN THEO CRISP-DM

*(Nhóm điều chỉnh họ tên & minh chứng Git commit theo số lượng thành viên thực tế khi nộp báo cáo)*

| Giai đoạn CRISP-DM | Nhiệm vụ cốt lõi | Minh chứng sản phẩm & Git |
|---|---|---|
| 1. Business Understanding | Khảo sát bài toán kê đơn, định nghĩa mục tiêu, phạm vi lâm sàng | `docs/requirements/problem_and_crisp_dm.md` |
| 2. Data Understanding | Thu thập MIMIC-III Demo, thiết kế Data Dictionary & module EDA | `DataAnalysisService.java`, `eda_summary.json` |
| 3. Data Preparation | Cài đặt làm sạch, chuẩn hóa tên thuốc, tạo giao dịch Admission/Temporal, chia 70/15/15 theo `SUBJECT_ID` | `DataPreprocessingService.java`, `preprocessing_summary.csv` |
| 4. Modeling | Tự cài đặt Java Apriori & FP-Growth + module sinh luật chung | `AprioriAlgorithm.java`, `FPGrowthAlgorithm.java`, `AssociationRuleGenerator.java` |
| 5. Evaluation | Viết Unit Test kiểm chứng, thực nghiệm lưới tham số, đánh giá Masked-Item & Baselines | `AssociationMiningAlgorithmTest.java`, `ModelEvaluationService.java`, `experiment_comparison.csv` |
| 6. Deployment & Report | Thiết kế DB MariaDB 26 bảng, REST API, giao diện Bootstrap 5/Thymeleaf, tích hợp tra cứu & báo cáo | `database/schema.sql`, `WebMiningController.java`, `BAO_CAO_DO_AN.md` |
