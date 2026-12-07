# Feature Specification: Y5 - GitHub Actions CI/CD & Safe Repository Setup

**Feature Branch**: `main` (Brand-new isolated GitHub repository)  
**Status**: Approved via Gate 0 (`grill-me`)  
**Scope**: Y5 - SOF3033 Kiểm thử nâng cao cùng AI (`capheQR-main`)

## 1. User Scenarios & Requirements
- Đưa toàn bộ mã nguồn dự án `capheQR-main` (bao gồm Y1 app, Y3 JUnit 5 + Mockito suite, Y4 Selenium + TestNG + ExtentReports suite) lên **một GitHub Repository mới hoàn toàn**, tách biệt khỏi các repository hiện có của người dùng.
- Tuyệt đối không làm rò rỉ thông tin kết nối cơ sở dữ liệu thật (Supabase host/user/password), file SQL dump (`database_postgres.sql`), hay dữ liệu giả lập giống PII thật lên GitHub.
- Thiết lập GitHub Actions CI/CD (`.github/workflows/ci.yml`) tự động chạy kiểm thử mỗi khi `push` hoặc tạo `pull_request` vào nhánh `main`, hỗ trợ chạy riêng nhóm `smoke` qua `workflow_dispatch`, và xuất báo cáo `ExtentReport.html` + `target/surefire-reports/` lên GitHub Actions Artifacts.

## 2. Acceptance Criteria (AC)
- **AC1 (Gitignore & Hygiene)**: `.gitignore` chặn đầy đủ file dữ liệu/DB/logs/env/build artifacts (`*.sql`, `*.csv`, `*.xlsx`, `*.db`, `*.log`, `.env`, `.env.*` trừ `.env.example`, `src/main/resources/db.local.properties`, `target/`, `build/`, `test-output/`, `*.war`, `.settings/`, `logs/`, `temp/`, `tmp/`, `backups/`, `uploads/`, `exports/`).
- **AC2 (DB Credential Externalization)**: Thông tin kết nối DB thật trong `src/main/java/META-INF/persistence.xml` được chuyển ra `src/main/resources/db.local.properties` (bị gitignore); `persistence.xml`, `db.local.properties.example`, `.env.example` chỉ giữ placeholder an toàn; `JpaUtils.java` nạp động theo thứ tự ưu tiên: Environment Variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`) -> `db.local.properties` trên classpath -> fallback `persistence.xml`.
- **AC3 (Test Data Anonymization)**: Toàn bộ email test trong `src/test/java` chuẩn hóa sang domain `@example.com` / `@test.local` và số điện thoại giả lập dùng dải tổng hợp (`09000000xx` / `03000000xx`) hợp lệ regex nghiệp vụ.
- **AC4 (ExtentReports cho JUnit CI)**: `ExtentJunitListener` đăng ký tự động qua SPI (`META-INF/services/org.junit.platform.launcher.TestExecutionListener`) sinh `test-output/ExtentReport.html` khi chạy `mvn test` hoặc `mvn test -Dgroups=smoke`, đồng thời tránh đụng độ khi chạy profile `-Pselenium`.
- **AC5 (GitHub Actions Workflow)**: `.github/workflows/ci.yml` kích hoạt khi `push`/`pull_request` (`main`) và `workflow_dispatch` (`test_scope`: `all` | `smoke`); chạy JDK 25 Temurin + Maven cache; chạy smoke test (`mvn test -Dgroups=smoke`) và full controller test + build WAR (`mvn clean package` khi `test_scope != 'smoke'`); upload `test-output/ExtentReport.html` và `target/surefire-reports/` lên Actions Artifacts (`if: always()`).
- **AC6 (Safe Git Commit)**: Khởi tạo local repo (`git init -b main`), quét toàn bộ file staged xác nhận 0 secret, 0 file `.sql`, 0 PII trước khi `git commit`, sẵn sàng `git push` khi người dùng cung cấp URL repository mới.
