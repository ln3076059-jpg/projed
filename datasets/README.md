# Nguồn dữ liệu nghiên cứu (Datasets)

## 1. MIMIC-III Clinical Database Demo v1.4
- **Nguồn chính thức:** PhysioNet — https://physionet.org/content/mimiciii-demo/1.4/
- **Trích dẫn khoa học:** Johnson, A. E. W., et al. (2016). *MIMIC-III, a freely accessible critical care database*. Scientific Data, 3, 160035.
- **Giấy phép:** Open Data Commons Open Database License (ODbL) v1.0 (dành cho bản Demo công khai).
- **Tệp dữ liệu sử dụng trong `datasets/raw/`:**
  - `PRESCRIPTIONS.csv` (dữ liệu kê đơn chính)
  - `PATIENTS.csv` (thông tin nhân khẩu học ẩn danh theo `SUBJECT_ID`)
  - `ADMISSIONS.csv` (thông tin đợt nhập viện `HADM_ID`)
  - `DIAGNOSES_ICD.csv` & `D_ICD_DIAGNOSES.csv` (mã bệnh ICD-9 để thống kê theo nhóm bệnh trong EDA)
- **Hạn chế kích thước mẫu của bản Demo:** Bản Demo chỉ gồm ~100 bệnh nhân hồi sức tích cực (ICU) từ bệnh viện Beth Israel Deaconess Medical Center. Khi mở rộng lên bản MIMIC-III v1.4 đầy đủ (https://physionet.org/content/mimiciii/1.4/), người dùng cần hoàn tất khóa đào tạo CITI và xin cấp quyền hợp lệ trên PhysioNet; tuyệt đối không sử dụng bản sao chia sẻ trái phép.

## 2. TWOSIDES (Tài liệu tham khảo tín hiệu tác dụng bất lợi)
- **Nguồn chính thức:** Tatonetti Lab — https://github.com/tatonetti-lab/nsides-release/releases
- **Trích dẫn khoa học:** Tatonetti, N. P., Ye, P. P., Daneshjou, R., & Altman, R. B. (2012). *Data-driven prediction of drug effects and interactions*. Science Translational Medicine, 4(125), 125ra31.
- **Nguyên tắc sử dụng:** Chỉ dùng để hiển thị cảnh báo tham khảo khi tra cứu cặp thuốc; không dùng để chứng minh hiệu quả điều trị hay độ an toàn lâm sàng.

## 3. Cấu trúc thư mục
- `raw/`: Dữ liệu gốc tải từ nguồn hợp lệ.
- `processed/`: Dữ liệu sau làm sạch (`cleaned_prescriptions.csv`), tệp ánh xạ thuốc (`drug_mapping.csv`), thống kê tiền xử lý (`preprocessing_summary.csv`).
- `transactions/`: Tập giao dịch đã mã hóa (`transactions.csv`, `transactions.txt`) phục vụ khai phá Apriori và FP-Growth.
