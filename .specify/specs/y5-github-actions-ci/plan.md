# Architectural Plan: Y5 - GitHub Actions CI/CD & Safe Repository Setup

## 1. Security & Configuration Layer
1. **Extract Secret Safely**: Script PowerShell đọc trực tiếp giá trị DB URL/user/password từ `src/main/java/META-INF/persistence.xml` và ghi ra `src/main/resources/db.local.properties` (không in secret ra console).
2. **Placeholders & Templates**:
   - Cập nhật `src/main/java/META-INF/persistence.xml` thành placeholder an toàn (`jdbc:postgresql://localhost:5432/capheqr`, `postgres`, `CHANGE_ME`).
   - Tạo `src/main/resources/db.local.properties.example` và `.env.example`.
3. **Dynamic JPA Configuration (`utils.JpaUtils`)**:
   - Bổ sung helper method `resolvePersistenceOverrides(...)` (package-private/public testable) để đọc biến môi trường `DB_URL`, `DB_USER`, `DB_PASSWORD`, sau đó fallback sang `db.local.properties` trên classpath nếu tồn tại.
   - `JpaUtils.getFactory()` truyền map override vào `Persistence.createEntityManagerFactory("CoffeeShopPU", overrides)`.
   - Áp dụng TDD (`src/test/java/utils/JpaUtilsConfigTest.java` viết trước, test Red -> code Green).

## 2. Repository Hygiene & PII Cleanup
- Tạo `.gitignore` chặn toàn bộ DB dumps, file dữ liệu bảng tính, logs, uploads, build output, local config.
- Chuẩn hóa `@test.com` và số điện thoại mẫu trong `src/test/java/controller/**` sang `@example.com` và `09000000xx` / `03000000xx` đúng tiêu chuẩn `secret-leak-prevention`.

## 3. JUnit 5 ExtentReports CI Listener
- Kiểm tra chữ ký `org.junit.platform.launcher.TestExecutionListener` trong `junit-platform-launcher:1.12.2`.
- Tạo `src/test/java/support/ExtentJunitListener.java` (ghi nhận kết quả Pass/Fail/Skipped theo class & test method, flush ra `test-output/ExtentReport.html` khi `testPlanExecutionFinished`). Bỏ qua nếu đang chạy suite Selenium (`ui.tests.*`) để không ghi đè listener TestNG `ExtentTestListener`.
- Đăng ký tại `src/test/resources/META-INF/services/org.junit.platform.launcher.TestExecutionListener`.

## 4. GitHub Actions CI/CD (`.github/workflows/ci.yml`)
- Runner: `ubuntu-latest`, JDK `25` (`temurin`), Maven dependency caching (`cache: 'maven'`).
- Triggers: `push` (`main`), `pull_request` (`main`), `workflow_dispatch` với input choice `test_scope` (`all` / `smoke`).
- Jobs / Steps:
  1. `actions/checkout@v4` & `actions/setup-java@v4`
  2. Chạy `mvn test -Dgroups=smoke` (always runs as fast gate)
  3. Khi `test_scope != 'smoke'`, chạy `mvn clean package` (full JUnit 5 + Mockito controller suite + WAR packaging verify)
  4. Upload Artifacts (`if: always()`): `test-output/ExtentReport.html` và `target/surefire-reports/` bằng `actions/upload-artifact@v4`.

## 5. Git Initialization & Verification
- Khởi tạo `git init -b main` tại thư mục gốc dự án.
- Kiểm tra `git status` và quét regex mọi file staged (`git diff --cached --name-only`) trước khi `git commit`.
- Hướng dẫn người dùng tạo repo trống mới trên GitHub và gắn `origin` mới.
