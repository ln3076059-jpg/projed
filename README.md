# HospitalDrugMining

**Ứng dụng kỹ thuật khai phá luật kết hợp tích hợp vào hệ thống quản lý bệnh viện trên công nghệ Java để giải quyết bài toán kết hợp thuốc điều trị.**

> **Lưu ý học thuật:** Đây là sản phẩm nghiên cứu học phần *Nhập môn Khai phá Dữ liệu và Máy học*. Chức năng phân tích tổ hợp thuốc chỉ tra cứu các quy luật đồng xuất hiện thống kê trong dữ liệu lịch sử (`PhysioNet MIMIC-III Clinical Database Demo v1.4`), **không** tự động kê đơn, **không** gợi ý liều lượng và **không** thay thế chỉ định của bác sĩ.

---

## 1. Công nghệ sử dụng
- **Backend:** Java 17, Spring Boot 3.3.5, Spring MVC, Spring Data JPA (Hibernate 6), Spring Security (BCrypt + RBAC `ADMIN`/`DOCTOR` + CSRF), Apache Commons CSV, JUnit 5 + MockMvc.
- **Frontend:** SB Admin 2 (Bootstrap 4, FontAwesome, DataTables), Thymeleaf, Chart.js, AJAX/Fetch tích hợp trực tiếp tại màn hình lập đơn thuốc (`/prescriptions/new`).
- **Database:** XAMPP MariaDB 10.4 (`hospital_drug_mining`, UTF8MB4, **32 bảng** kèm bảng phiên bản hóa bất biến `dataset_versions`, `preprocessing_runs`, `split_manifests`, `versioned_drug_mappings`, `experiment_runs`), MariaDB Connector/J.
- **Khai phá dữ liệu (DMML):** Tự cài đặt hoàn toàn bằng Java cho **Apriori** (`CandidateGenerator`, `SupportCalculator`, `AprioriAlgorithm`) và **FP-Growth** (`FPTree`, `FPNode`, `HeaderTable`, `ConditionalPatternBase`, `FPGrowthAlgorithm`), dùng chung `AssociationRuleGenerator` & `RuleMetricsCalculator`, kết hợp `ModelEvaluationService` (5 Baselines + 6 chiến lược ranking) & `ModelSelectionService`.

## 2. Cấu trúc thư mục
- `database/`: `database.sql`, `schema.sql`, `indexes.sql`, `seed_demo.sql`, `migration_v2_versioning.sql`
- `datasets/`: `dataset_manifest.json` (mã SHA-256 MIMIC-III Demo v1.4), `raw/`, `processed/`, `transactions/`.
- `experiments/`: `configs/experiment_grid.json`, kết quả tổng hợp (`results/`), kết quả chi tiết từng đợt có phiên bản (`runs/EXP-*/`).
- `docs/`: `PROJECT_AUDIT.md`, `COURSE_REQUIREMENTS_TRACEABILITY.md`, `requirements/problem_and_crisp_dm.md`, **17 sơ đồ Mermaid** (`diagrams/system_diagrams.md`), Báo cáo đồ án (`reports/BAO_CAO_DO_AN.md`).
- `scripts/`: `setup-database.ps1`, `start-dev.ps1`, `run-experiments.ps1`, `run-tests.ps1`.
- `.github/workflows/ci.yml`: Kiểm thử tự động GitHub Actions trên `ubuntu-latest` (JDK 17).

## 3. Hướng dẫn cài đặt và chạy trên Windows + XAMPP

### Bước 1: Chuẩn bị môi trường
1. Cài **JDK 17** và cấu hình `JAVA_HOME`.
2. Cài **XAMPP** (MariaDB 10.4+) và khởi động **MySQL** (và Apache nếu dùng phpMyAdmin).
3. *(Tùy chọn)* Sao chép `.env.example` thành cấu hình biến môi trường (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `APP_TEMP_DIR` mặc định dùng `${java.io.tmpdir}` của hệ điều hành).

### Bước 2: Khởi tạo hoặc nâng cấp cơ sở dữ liệu MariaDB
- **Cài mới từ đầu:**
  ```powershell
  .\scripts\setup-database.ps1 -FreshInstall
  ```
- **Nâng cấp giữ nguyên dữ liệu cũ (Safe Migration v2):**
  ```powershell
  .\scripts\setup-database.ps1
  ```

### Bước 3: Chạy kiểm thử, thực nghiệm và khởi động ứng dụng
```powershell
# Chạy toàn bộ unit & integration tests (không phụ thuộc ổ D cố định)
.\scripts\run-tests.ps1

# Khởi chạy ứng dụng web (http://localhost:8080)
.\scripts\start-dev.ps1

# Chạy lại thực nghiệm khoa học đầy đủ trên MIMIC-III Demo v1.4
.\scripts\run-experiments.ps1
```
Truy cập hệ thống tại: **http://localhost:8080**
- Tài khoản Quản trị (`ROLE_ADMIN`): `admin` / `Admin@123`
- Tài khoản Bác sĩ (`ROLE_DOCTOR`): `doctor` / `Doctor@123`

## 4. Xử lý các lỗi thường gặp trên Windows / XAMPP
- **MySQL không khởi động / trùng cổng 3306:** Kiểm tra dịch vụ MySQL khác hoặc đổi `DB_PORT`.
- **Trùng cổng 8080:** Truyền `SERVER_PORT=8081` hoặc dừng tiến trình đang giữ cổng 8080.
- **Thiếu dung lượng ổ C khi tải Maven / file tạm:** Truyền `"-Dmaven.repo.local=D:\.m2\repository"` và `APP_TEMP_DIR=D:/temp` (mặc định tự dùng `${java.io.tmpdir}`).
- **Lỗi mã hóa UTF-8 khi import SQL:** Dùng `--default-character-set=utf8mb4` (đã cấu hình sẵn trong `scripts/setup-database.ps1`).
