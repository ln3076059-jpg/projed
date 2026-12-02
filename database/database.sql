-- ============================================================================
-- HospitalDrugMining - Database Initialization Script (MariaDB / XAMPP)
-- ============================================================================
-- Tạo cơ sở dữ liệu chuẩn UTF8MB4 cho hệ thống khai phá luật kết hợp thuốc.
-- Chạy script này bằng tài khoản root trong phpMyAdmin hoặc MySQL CLI trước khi
-- import schema.sql, indexes.sql và seed_demo.sql.

CREATE DATABASE IF NOT EXISTS `hospital_drug_mining`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `hospital_drug_mining`;

-- Tài khoản ứng dụng dành riêng cho Spring Boot (chỉ cấp quyền trên database dự án).
-- Thay đổi mật khẩu trước khi triển khai thực tế và truyền qua biến môi trường DB_USER / DB_PASSWORD.
CREATE USER IF NOT EXISTS 'hospital_app'@'localhost' IDENTIFIED BY '';
GRANT ALL PRIVILEGES ON `hospital_drug_mining`.* TO 'hospital_app'@'localhost';
FLUSH PRIVILEGES;
