# HospitalDrugMining

**Ứng dụng kỹ thuật khai phá luật kết hợp tích hợp vào hệ thống quản lý bệnh viện trên công nghệ Java để giải quyết bài toán kết hợp thuốc điều trị.**

> **Lưu ý học thuật:** Đây là sản phẩm nghiên cứu học phần *Nhập môn Khai phá Dữ liệu và Máy học*. Chức năng phân tích tổ hợp thuốc chỉ tra cứu các quy luật đồng xuất hiện thống kê trong dữ liệu lịch sử (MIMIC-III Demo v1.4), **không** tự động kê đơn và **không** thay thế chỉ định của bác sĩ.

---

## 1. Công nghệ sử dụng
- **Backend:** Java 17, Spring Boot 3.3.5, Spring MVC, Spring Data JPA (Hibernate), Spring Security (BCrypt + RBAC `ADMIN` / `DOCTOR`), Apache Commons CSV, JUnit 5.
- **Frontend:** HTML5, CSS3, Bootstrap 5, Bootstrap Icons, Thymeleaf, Chart.js.
- **Database:** XAMPP MariaDB 10.4 (`hospital_drug_mining`, UTF8MB4, 26 bảng), MariaDB Connector/J.
- **Khai phá dữ liệu (DMML):** Tự cài đặt hoàn toàn bằng Java cho cả **Apriori** (`CandidateGenerator`, `SupportCalculator`, `AprioriAlgorithm`) và **FP-Growth** (`FPTree`, `FPNode`, `HeaderTable`, `ConditionalPatternBase`, `FPGrowthAlgorithm`), dùng chung `AssociationRuleGenerator` & `RuleMetricsCalculator`.

## 2. Cấu trúc thư mục
- `database/`: `database.sql`, `schema.sql`, `indexes.sql`, `seed_demo.sql`
- `datasets/`: Dữ liệu gốc MIMIC-III Demo (`raw/`), dữ liệu sau làm sạch (`processed/`), tập giao dịch (`transactions/`).
- `experiments/`: Cấu hình tham số (`configs/`), kết quả thực nghiệm thật CSV/JSON (`results/`).
- `docs/`: Đặc tả bài toán & CRISP-DM (`requirements/`), 13 sơ đồ Mermaid (`diagrams/`), Báo cáo đồ án (`reports/`).
- `src/`: Mã nguồn Java Spring Boot, templates Thymeleaf và bộ kiểm thử JUnit 5.

## 3. Hướng dẫn cài đặt và chạy trên Windows + XAMPP

### Bước 1: Chuẩn bị môi trường
1. Cài **JDK 17** và cấu hình `JAVA_HOME`.
2. Cài **XAMPP** (MariaDB 10.4+) và **Apache Maven 3.9+**.
3. Khởi động **MySQL** (và **Apache** nếu muốn mở `http://localhost/phpmyadmin`) trong XAMPP Control Panel.

### Bước 2: Khởi tạo cơ sở dữ liệu MariaDB
Chạy lần lượt các script SQL trong thư mục `database/` (qua `phpMyAdmin` hoặc MySQL CLI):
1. `database/database.sql` (tạo database `hospital_drug_mining` UTF8MB4)
2. `database/schema.sql` (tạo 26 bảng)
3. `database/indexes.sql` (tạo chỉ mục tối ưu)
4. `database/seed_demo.sql` (dữ liệu tài khoản & bệnh viện minh họa)

### Bước 3: Cấu hình kết nối
Trong `src/main/resources/application.properties`:
- Mặc định kết nối `jdbc:mariadb://localhost:3306/hospital_drug_mining`.
- Có thể thiết lập biến môi trường `DB_USER` (mặc định `root`) và `DB_PASSWORD` (mặc định rỗng cho XAMPP chuẩn).

### Bước 4: Chạy kiểm thử và khởi động ứng dụng
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
# Nếu muốn lưu cache Maven & temp sang ổ D:
mvn -Dmaven.repo.local=D:\.m2\repository test
mvn -Dmaven.repo.local=D:\.m2\repository spring-boot:run
```
Truy cập hệ thống tại: **http://localhost:8080**
- Tài khoản Quản trị (`ROLE_ADMIN`): `admin` / `Admin@123`
- Tài khoản Bác sĩ (`ROLE_DOCTOR`): `doctor` / `Doctor@123`

*(Tùy chọn) Chạy lại toàn bộ thực nghiệm hàng loạt trên MIMIC-III Demo:*
```powershell
mvn -Dmaven.repo.local=D:\.m2\repository spring-boot:run "-Dspring-boot.run.profiles=experiment" "-Dspring-boot.run.arguments=--server.port=0"
```

## 4. Xử lý các lỗi thường gặp trên Windows / XAMPP
- **MySQL không khởi động / trùng cổng 3306:** Kiểm tra dịch vụ MySQL khác đang chạy hoặc đổi cổng trong `my.ini` và `application.properties`.
- **Trùng cổng 8080:** Đổi `server.port=8081` trong `application.properties` hoặc dừng tiến trình đang giữ cổng 8080.
- **Access denied / Unknown database:** Kiểm tra `DB_USER`/`DB_PASSWORD` và xác nhận đã import `database.sql` + `schema.sql`.
- **Sai phiên bản JDK:** Đảm bảo `java -version` và `JAVA_HOME` trỏ đúng JDK 17.
- **Lỗi thiếu dung lượng ổ C khi tải Maven / file tạm:** Truyền `-Dmaven.repo.local=D:\.m2\repository` và đặt `$env:TEMP="D:\temp"`, `$env:TMP="D:\temp"`.
- **Lỗi mã hóa UTF-8 khi import SQL:** Dùng `--default-character-set=utf8mb4` hoặc chọn `utf8mb4_unicode_ci` trong phpMyAdmin.
- **Thiếu bộ nhớ khi khai phá dữ liệu lớn:** Tăng heap JVM bằng `-Xmx2048m` và tăng ngưỡng `MinSupport` / giới hạn `MaxItemsetSize = 3`.
