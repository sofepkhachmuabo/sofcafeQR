# QRCoffeePoly (`capheQR`) - Coffee Shop QR Ordering & Test Automation

Hệ thống quản lý & đặt món tại bàn qua mã QR dành cho quán cà phê (Java Servlet/JSP, Jakarta EE 10, Hibernate/JPA 6, PostgreSQL), kèm bộ kiểm thử tự động đa tầng (Y2–Y5) cho môn **SOF3033 - Kiểm thử nâng cao cùng AI**.

## Cấu trúc kiểm thử & CI/CD
- **Y3 - Unit & Controller Tests (JUnit 5 + Mockito 5)**: `src/test/java/filter/`, `src/test/java/controller/`, `src/test/java/utils/`.
- **Y4 - UI Automation (Selenium 4 + TestNG 7 + POM + ExtentReports 5)**: `src/test/java/ui/`.
- **Y5 - GitHub Actions CI/CD**: `.github/workflows/ci.yml` tự động build WAR, chạy nhóm `smoke`, chạy toàn bộ JUnit 5 suite và upload báo cáo `test-output/ExtentReport.html` + `target/surefire-reports/` lên Actions Artifacts.
- **Y6 - Hồ sơ minh chứng sử dụng AI**: [docs/Y6_MinhChung_SuDung_AI_CapheQR.md](docs/Y6_MinhChung_SuDung_AI_CapheQR.md) tổng hợp 5 giai đoạn sử dụng AI (RAG Test Plan/Test Case, POM vs Code cuối, Log lỗi & Debug, YAML CI/CD, Review & Cải tiến).

## Cấu hình Database cục bộ (Bảo mật)
1. Copy `src/main/resources/db.local.properties.example` thành `src/main/resources/db.local.properties` (file này đã được `.gitignore` chặn tuyệt đối).
2. Điền `db.url`, `db.user`, `db.password` thực tế của PostgreSQL / Supabase, hoặc truyền qua biến môi trường `DB_URL`, `DB_USER`, `DB_PASSWORD` (tham khảo `.env.example`).

## Lệnh Maven thường dùng
```bash
# Chạy nhanh nhóm Smoke Tests (JUnit 5) & xuất test-output/ExtentReport.html
mvn -B test -Dgroups=smoke

# Chạy toàn bộ JUnit 5 Controller/Unit Tests + đóng gói file .war
mvn -B clean package

# Chạy Selenium UI Tests (yêu cầu Tomcat 11 đang chạy tại http://localhost:8080/capheQR)
mvn -B test -Pselenium -Dheadless=true
mvn -B test -Pselenium -Dgroups=smoke -Dheadless=true
```
