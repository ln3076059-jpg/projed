# TÀI LIỆU ĐẶC TẢ BÀI TOÁN, TỔNG QUAN KHOA HỌC & TỪ ĐIỂN DỮ LIỆU

## 1. Hiểu bài toán (CRISP-DM Giai đoạn 1: Business Understanding)

### 1.1. Mô tả bài toán
Trong môi trường điều trị nội trú và hồi sức tích cực (ICU), mỗi đợt nhập viện thường ghi nhận nhiều loại thuốc khác nhau. Việc phát hiện các cặp hoặc nhóm thuốc thường xuất hiện đồng thời bằng thống kê thủ công là không khả thi khi số lượng đơn thuốc lên tới hàng nghìn đến hàng triệu dòng.
Bài toán được xác định là **Khai phá luật kết hợp (Association Rule Mining)** — một bài toán **học không giám sát (unsupervised learning)** nhằm tìm ra các tập thuốc phổ biến và luật suy diễn thống kê $X \Rightarrow Y$ từ dữ liệu kê đơn lịch sử.

### 1.2. Mục tiêu nghiên cứu
- Xây dựng pipeline hoàn chỉnh bằng Java: Thu thập dữ liệu $\rightarrow$ EDA $\rightarrow$ Làm sạch & chuẩn hóa $\rightarrow$ Tạo giao dịch $\rightarrow$ Chia tập theo `SUBJECT_ID` $\rightarrow$ Apriori & FP-Growth $\rightarrow$ Đánh giá Validation/Test $\rightarrow$ Tích hợp web Spring Boot.
- Tính toán chính xác `Support`, `Confidence`, `Lift`, `Leverage`, `Conviction`.
- Đối chiếu kết quả gợi ý đồng xuất hiện với tín hiệu tác dụng bất lợi tham khảo (TWOSIDES).

### 1.3. Phạm vi và giới hạn lâm sàng
- Hệ thống là **sản phẩm nghiên cứu học thuật**, chỉ phục vụ tra cứu quy luật đồng xuất hiện trong dữ liệu lịch sử.
- **Không** tự động kê đơn, **không** đề xuất liều lượng, **không** thay thế quyết định của bác sĩ.
- Luật kết hợp phản ánh mối liên hệ đồng xuất hiện thống kê, **không phải quan hệ nhân quả** và không chứng minh hiệu quả hay độ an toàn lâm sàng.

### 1.4. Tiêu chí đánh giá thành công
- Dữ liệu thật từ nguồn công khai hợp lệ (PhysioNet MIMIC-III Demo v1.4) với nguồn trích dẫn rõ ràng.
- Thuật toán Apriori và FP-Growth tự cài đặt bằng Java cho kết quả tập phổ biến và tập luật tương đương nhau trên cùng cấu hình.
- Có thực nghiệm đa tham số, so sánh thời gian/bộ nhớ, đánh giá trên tập Validation & Test độc lập (không rò rỉ bệnh nhân), và so sánh với 2 baseline (`Popularity` và `Simple Co-occurrence`).
- Tích hợp thực tế vào chức năng **Phân tích tổ hợp thuốc** trên website Java Spring Boot + MariaDB (XAMPP).

---

## 2. Tổng quan tài liệu khoa học (CRISP-DM Giai đoạn 2)

1. **Agrawal, R., Imielinski, T., & Swami, A. (1993).** *Mining Association Rules between Sets of Items in Large Databases.* ACM SIGMOD, pp. 207–216.
   - Đặt nền móng khái niệm Support, Confidence và bài toán khai phá luật kết hợp trên dữ liệu giao dịch.
2. **Agrawal, R., & Srikant, R. (1994).** *Fast Algorithms for Mining Association Rules.* VLDB, pp. 487–499.
   - Đề xuất thuật toán **Apriori** dựa trên tính chất đóng xuôi (downward closure): mọi tập con của tập phổ biến đều phải phổ biến. Hạn chế: phải sinh tập ứng viên $C_k$ và quét lại dữ liệu nhiều vòng.
3. **Han, J., Pei, J., & Yin, Y. (2000).** *Mining Frequent Patterns without Candidate Generation.* ACM SIGMOD, pp. 1–12.
   - Đề xuất **FP-Growth** sử dụng cây tiền tố nén `FP-Tree` và `Conditional Pattern Base`, tránh sinh ứng viên tốn kém.
4. **Johnson, A. E. W., et al. (2016).** *MIMIC-III, a freely accessible critical care database.* Scientific Data, 3, 160035.
   - Cung cấp bộ dữ liệu hồi sức tích cực chuẩn hóa phục vụ nghiên cứu y tế. Bản Demo công khai gồm 100 bệnh nhân, 129 đợt nhập viện, 10.398 dòng kê đơn.
5. **Tatonetti, N. P., Ye, P. P., Daneshjou, R., & Altman, R. B. (2012).** *Data-driven prediction of drug effects and interactions.* Science Translational Medicine, 4(125), 125ra31.
   - Nghiên cứu phát hiện tín hiệu phản ứng có hại của thuốc và cặp thuốc (tạo cơ sở cho bộ dữ liệu TWOSIDES). Trong dự án này, TWOSIDES chỉ dùng để gắn cờ cảnh báo tham khảo cho các cặp thuốc, **không** dùng làm bằng chứng hiệu quả phối hợp thuốc và **không** quy gán phương pháp Apriori cho công trình này.
6. **Fournier-Viger, P., et al. (2016).** *The SPMF Open-Source Data Mining Library.* PKDD/ECML.
   - Chuẩn định dạng tập giao dịch mã nguyên và đối chiếu nguyên lý thuật toán.
7. **Chapman, P., et al. (2000).** *CRISP-DM 1.0: Step-by-step data mining guide.*
   - Quy trình 6 giai đoạn chuẩn cho dự án khai phá dữ liệu.

---

## 3. Data Dictionary (`PRESCRIPTIONS.csv` - MIMIC-III v1.4)

| Thuộc tính | Kiểu dữ liệu | Vai trò | Mô tả & Xử lý trong hệ thống |
|---|---|---|---|
| `row_id` | BIGINT | Khóa dòng gốc | Lưu đối chiếu trong `raw_prescriptions.mimic_row_id` |
| `subject_id` | BIGINT | Khóa bệnh nhân | Dùng để chia tập Train/Validation/Test (70/15/15) tránh rò rỉ dữ liệu |
| `hadm_id` | BIGINT | Khóa đợt nhập viện | Định danh giao dịch trong phương pháp `Admission-based` |
| `icustay_id` | BIGINT | Đợt ICU (có thể null) | Lưu tham khảo trong bảng dữ liệu gốc |
| `startdate` | DATETIME | Ngày bắt đầu kê đơn | Dùng cho kiểm tra hợp lệ ngày và cửa sổ `Temporal` |
| `enddate` | DATETIME | Ngày kết thúc kê đơn | Kiểm tra `enddate >= startdate` và xác định khoảng chồng lấn |
| `drug_type` | VARCHAR | `MAIN` / `BASE` / `ADDITIVE` | Có tùy chọn lọc bỏ `BASE` (dung môi pha truyền) để tránh nhiễu luật |
| `drug` | VARCHAR | Tên thuốc gốc | Tên dự phòng nếu `drug_name_generic` bị thiếu |
| `drug_name_generic` | VARCHAR | Tên generic chuẩn | Ưu tiên làm tên chuẩn hóa nếu không rỗng/placeholder |
| `drug_name_poe` | VARCHAR | Tên trong hệ thống POE | Lưu đối chiếu nguồn gốc |
| `ndc`, `gsn` | VARCHAR | Mã thuốc quốc gia/GSN | Kiểm tra tính hợp lệ và thống kê tỷ lệ thiếu |
| `route` | VARCHAR | Đường dùng (`PO`, `IV`,...) | Tham gia khóa khử trùng lặp bản ghi |
| `dose_val_rx`, `dose_unit_rx` | VARCHAR | Giá trị và đơn vị liều | Lưu thông tin mô tả gốc (không tự đề xuất liều) |
