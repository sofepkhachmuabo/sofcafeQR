# Hồ Sơ Tổng Hợp Minh Chứng Sử Dụng AI (Y6)
**Môn học:** Kiểm thử nâng cao cùng AI (JAVA) – `SOF3033`  
**Giảng viên hướng dẫn:** Thầy Lại Minh Đăng  
**Sinh viên thực hiện:** Lê Minh Nhân – MSSV: `TS02658` – Lớp: `SD2003`  
**Dự án:** Hệ thống Quản lý & Đặt món Quán Cà Phê QR (`QRCoffeePoly` / `capheQR-main`)  
**Repository GitHub:** https://github.com/sofepkhachmuabo/sofcafeQR.git  

---

## Tổng quan 5 giai đoạn sử dụng AI theo rubric Assignment (Y6)

| Giai đoạn | Yêu cầu sử dụng AI | Minh chứng đã thực hiện | Tệp đối chiếu chính |
|---|---|---|---|
| **1. Thiết kế Test Case & Test Plan (Y2)** | Gen AI + kỹ thuật RAG (Business Rules) | Ngữ cảnh RAG + Prompt + Bản AI sinh ban đầu vs 48 Test Case hoàn chỉnh | `Y2_Prompt_AI_Va_BanChinhSua.docx`, `Y2_TestPlan_TestCase_CapheQR_DaChayY3.docx` |
| **2. Viết Page Object & Test Script (Y3–Y4)** | Gen AI sinh cấu trúc POM & Test Script | Prompt + Code AI đề xuất ban đầu vs Code cuối sau khi khớp DOM JSP thực tế | `BasePage.java`, `LoginPage.java`, `EmployeePage.java`, `DrinkPage.java`, `ServletTestSupport.java` |
| **3. Xử lý lỗi & Debug** | Đưa stack trace/log lỗi cho AI phân tích | Log lỗi thực tế (`TimeoutException`, `ElementClickInterceptedException`, TDD Red `JpaUtilsConfigTest`) + nguyên nhân gốc rễ + cách sửa | `WebDriverFactory.java`, `BasePage.java`, `DrinkPage.java`, `JpaUtils.java`, `pom.xml` |
| **4. Viết GitHub Actions (Y5)** | AI sinh workflow YAML + giải thích | File `.github/workflows/ci.yml` hoàn chỉnh + giải thích từng block + kết quả Run #1 (`success`) | `.github/workflows/ci.yml`, `ExtentJunitListener.java`, GitHub Actions Run `#1` |
| **5. Tối ưu & Review** | Yêu cầu AI review code & đề xuất cải tiến | Danh sách đề xuất bảo mật/chất lượng + quyết định **Áp dụng** hoặc **Hoãn** có lý do | `JpaUtils.java`, `.gitignore`, `persistence.xml`, test data `@example.com` |

---

## Giai đoạn 1. Thiết kế Test Case & Test Plan (Gen AI + RAG)

### 1.1. Tóm tắt ngữ cảnh RAG & Prompt gửi AI
Thay vì yêu cầu AI đoán nghiệp vụ chung chung, toàn bộ **Business Rules** trích trực tiếp từ các Controller & Filter trong `capheQR-main` được đưa vào làm ngữ cảnh RAG (`AdminAuthFilter`, `StaffAuthFilter`, `LoginServlet`, `MenuServlet`, `CheckPointsServlet`, `PlaceOrderServlet`, `DrinkServlet`, `TableServlet`, `CustomerServlet`, `EmployeeServlet`, `StaffOrderServlet`, `StaffOrderDetailServlet`, `StaffAttendanceServlet`, `InvoiceServlet`, `AttendanceServlet`, `DashboardServlet`, `RevenueReportServlet`, `OrderPollServlet`, `AttendancePollServlet`).

```text
Prompt gửi Gen AI (kèm RAG Context):
"Bạn là Kỹ sư Kiểm thử Phần mềm (QA Engineer) có kinh nghiệm với Java Servlet/JSP.
Dựa trên bộ tài liệu Business Rules (RAG Context) của dự án capheQR-main được cung cấp ở trên, hãy thực hiện:
1. Thiết kế Test Plan ngắn gọn (Mục tiêu, Phạm vi theo Controller/Filter, Môi trường Tomcat 11 + JDK 26 + PostgreSQL, Chiến lược/Kỹ thuật kiểm thử, Tiêu chí Entry/Exit).
2. Áp dụng đầy đủ 5 kỹ thuật: Phân vùng tương đương (EP), Phân tích giá trị biên (BVA), Bảng quyết định (Decision Table), Chuyển đổi trạng thái (State Transition) và Đoán lỗi (Error Guessing) để sinh bộ Test Case chi tiết cho các phương thức (doGet, doPost, doFilter) trong Controller của hệ thống.
3. Xuất bảng Test Case gồm các cột: Mã TC, Controller/Phương thức, Kỹ thuật áp dụng, Điều kiện tiên quyết, Dữ liệu & Các bước thực hiện, Kết quả mong đợi, Độ ưu tiên."
```

### 1.2. Đối chiếu Bản AI sinh ban đầu vs Bản sinh viên chỉnh sửa
Chi tiết đầy đủ nguyên vănPrompt, Raw AI Output và bảng đối chiếu đã được ghi trong `Y2_Prompt_AI_Va_BanChinhSua.docx`. Dưới đây là các chỉnh sửa trọng tâm đã áp dụng từ bản AI thô (`TC01..TC09`) sang bộ **48 Test Cases (`TC_A01..TC_D14`)**:

1. **Đường dẫn URL & Phương thức thực tế:** AI viết chung `/login`, `AuthFilter` và gộp CRUD; đã sửa đúng `/admin/login`, `/admin/logout`, tách `AdminAuthFilter` và `StaffAuthFilter`, phủ đủ 16 Servlet và 2 Filter.
2. **Phân quyền kép & Khóa ca (`TC_A04–TC_A10`):** Bổ sung ca Admin sở hữu đồng thời `hasAdminAccess` + `hasStaffAccess`, kiểm tra `logout?scope=staff`, quy tắc khóa đăng nhập lại sau hoàn thành ca theo mốc `13:30` / `19:15`, và `logout?checkout=true`.
3. **Biên đặt món & Quy đổi điểm (`TC_B05–TC_B13`):** Chuẩn hóa regex SĐT `^(03|05|07|08|09)\d{8}$`, các mốc biên điểm `49` (0%), `50` (7%), `120` (làm tròn 100 = 14%), `250` (giới hạn tối đa 200 = 28%), và phân biệt đơn `TaiCho` (bắt buộc bàn) vs `MangVe`.
4. **Hủy đơn, Chấm công & Đoán lỗi (`TC_C01–TC_D14`):** Bổ sung cắt lý do hủy 250 ký tự (`247 + "..."`), trừ điểm hoàn đơn, biên trễ 15 phút (`CoMat`) vs 16 phút (`DiMuon`), tự sinh QR `TABLE_XX`, bắt lỗi khóa ngoại FK khi xóa bàn đã có hóa đơn.

---

## Giai đoạn 2. Viết Page Object & Test Script (Gen AI)

### 2.1. Prompt sử dụng cho Y4 Selenium + POM + TestNG
```text
Prompt gửi Gen AI:
"Dựa trên kiến trúc Page Object Model và các trang JSP thực tế của capheQR-main
(admin/login.jsp, admin/employees.jsp, admin/drinks.jsp), hãy tạo:
1. WebDriverFactory (ThreadLocal<WebDriver>, hỗ trợ -Dheadless và -Dapp.url) + BasePage.
2. Các lớp Page Object: LoginPage, EmployeePage, DrinkPage.
3. Hai lớp TestNG UI Test (AuthAndRegistrationUiTest, DrinkCrudUiTest) gắn groups {'smoke', 'ui'} / {'regression', 'ui'}
để kiểm thử Đăng nhập, Đăng ký tài khoản nhân viên mới rồi đăng nhập thử + tự dọn dữ liệu test,
và vòng đời CRUD Thức uống (Create -> Read -> Update -> Delete)."
```

### 2.2. Đối chiếu Code AI đề xuất ban đầu vs Code cuối cùng trong dự án

| Thành phần | Code AI gợi ý ban đầu | Vấn đề khi chạy thực tế trên JSP | Code cuối cùng đã chỉnh sửa |
|---|---|---|---|
| **Selector nút Submit Form CRUD (`EmployeePage`, `DrinkPage`)** | `By.cssSelector("form[action*='/admin/drinks'] button[type='submit']")` | Trang `admin/drinks.jsp` và `admin/employees.jsp` có **2 thẻ `<form>`** cùng `action` (`/admin/drinks` và `/admin/employees`): form lọc tìm kiếm (`method="get"`) nằm trên và form thêm/sửa (`method="post"`) nằm dưới, khiến Selenium bấm nhầm nút Tìm kiếm. | Tách rõ `form[action*='/admin/drinks'][method='post'] button[type='submit']` và `form[action*='/admin/drinks'][method='get'] button[type='submit']` (tương tự ở `EmployeePage.java`). |
| **Tìm kiếm sau khi thêm/sửa bản ghi (`DrinkPage`, `EmployeePage`)** | Kỳ vọng dòng mới xuất hiện ngay tại trang 1 của bảng `<table class="custom-table">` sau submit. | Bảng danh sách có phân trang **5 bản ghi / trang**, bản ghi mới có thể nằm ở trang sau nên XPath kiểm tra dòng trực tiếp bị fail. | Bổ sung hàm `filterByKeywordIfSearchExists(name)` (trong `DrinkPage.java`) và `filterByEmailIfSearchExists(email)` (trong `EmployeePage.java`) trước khi assert sự hiện diện hoặc click Sửa/Xóa. |
| **Cuộn và Click phần tử (`BasePage.clickElement`)** | `scrollIntoView(true)` + `el.click()` ngay lập tức. | Bootstrap 5 bật `scroll-behavior: smooth` làm phần tử chưa dừng chuyển động hoặc bị thanh header che ở mép trên (`point (913, -20)`). | Dùng `scrollIntoView({behavior:'instant', block:'center', inline:'nearest'})` sau đó `wait.until(ExpectedConditions.elementToBeClickable(locator)).click()` (`BasePage.java`, dòng 39–44). |
| **Chiến lược tải trang Chrome (`WebDriverFactory`)** | Khởi tạo `new ChromeDriver(options)` mặc định (`PageLoadStrategy.NORMAL`). | Tài nguyên CDN/font ngoài làm renderer Chrome bị `TimeoutException` 25s trong môi trường headless. | Đặt `options.setPageLoadStrategy(PageLoadStrategy.EAGER)` kèm `--window-size=1920,1080`, `pageLoadTimeout(60s)`, `scriptTimeout(30s)` (`WebDriverFactory.java`, dòng 31–48). |

Trích đoạn thực tế trong `src/test/java/ui/pages/BasePage.java` (bản cuối):
```java
protected void clickElement(By locator) {
    WebElement el = wait.until(ExpectedConditions.elementToBeClickable(locator));
    ((JavascriptExecutor) driver).executeScript(
            "arguments[0].scrollIntoView({behavior:'instant', block:'center', inline:'nearest'});", el);
    wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
}
```

---

## Giai đoạn 3. Xử lý lỗi & Debug (Log lỗi thật + Cách AI hỗ trợ)

### Lỗi 1: `TimeoutException` renderer 25.000 ms khi chạy Chrome Headless trên Tomcat 11
- **Log lỗi thực tế thu được khi chạy `mvn test -Pselenium`:**
```text
[ERROR] ui.tests.AuthAndRegistrationUiTest.testAdminLoginSuccess -- Time elapsed: 26.38 s <<< FAILURE!
org.openqa.selenium.TimeoutException:
timeout: Timed out receiving message from renderer: 25.000
  (Session info: chrome=158.0.8127.108)
Driver info: org.openqa.selenium.chrome.ChromeDriver
Command: [5dd8f59466f4787468ec16bc93d9940d, getCurrentUrl {}]
	at org.openqa.selenium.remote.RemoteWebDriver.getCurrentUrl(RemoteWebDriver.java:325)
	at org.openqa.selenium.support.ui.ExpectedConditions$4.apply(ExpectedConditions.java:124)
	at ui.pages.LoginPage.waitForDashboardRedirect(LoginPage.java:69)
```
- **Phân tích của AI & Cách khắc phục:** Với `PageLoadStrategy.NORMAL`, WebDriver chặn `getCurrentUrl()` cho tới khi mọi script/CDN phụ trợ tải xong, dễ vượt ngưỡng renderer timeout. Chuyển sang `PageLoadStrategy.EAGER` trong `WebDriverFactory.java` và cấu hình `window-size=1920,1080` giúp DOM sẵn sàng ngay sau chuyển hướng mà không treo renderer.

### Lỗi 2: `ElementClickInterceptedException` tại tọa độ âm `(913, -20)` trong CRUD Đồ uống
- **Log lỗi thực tế thu được trong `DrinkCrudUiTest`:**
```text
[ERROR] ui.tests.DrinkCrudUiTest.testDrinkFullCrudLifecycle -- Time elapsed: 6.240 s <<< FAILURE!
org.openqa.selenium.ElementClickInterceptedException:
element click intercepted: Element is not clickable at point (913, -20)
  (Session info: chrome=158.0.8127.108)
Element: [[ChromeDriver: chrome on windows (9a4cb5f7d90e143e0b63d922df916abc)] -> css selector: form[action*='/admin/drinks'] button[type='submit']]
	at org.openqa.selenium.remote.RemoteWebElement.click(RemoteWebElement.java:76)
	at ui.pages.BasePage.clickElement(BasePage.java:42)
```
- **Phân tích của AI & Cách khắc phục:** Log chỉ rõ 2 điểm: (1) nút bị kéo lên trên viewport tại `y = -20` do cuộn mượt Bootstrap + header che; (2) CSS selector `form[action*='/admin/drinks'] button[type='submit']` khớp nhầm vào form tìm kiếm `GET` ở đầu trang. Sau khi sửa thành `form[action*='/admin/drinks'][method='post'] button[type='submit']` và `scrollIntoView({behavior:'instant', block:'center'})`, bộ Selenium UI Test chuyển sang **4/4 PASS** (Smoke **3/3 PASS**).

### Lỗi 3: Quy trình TDD Red-Green cho cấu hình DB bảo mật (`JpaUtilsConfigTest`) & Tách profile Surefire
- **Log lỗi giai đoạn Red (viết test trước khi sửa `JpaUtils.java`):**
```text
[ERROR] COMPILATION ERROR :
[ERROR] /C:/Users/thanh/capheQR-main/src/test/java/utils/JpaUtilsConfigTest.java:[29,48] cannot find symbol
  symbol:   method resolvePersistenceOverrides(env::get,java.util.Properties)
  location: class utils.JpaUtils
```
- **Phân tích & Khắc phục:** Tuân thủ TDD khi tách thông tin kết nối Supabase DB khỏi `persistence.xml` trong Y5: viết `JpaUtilsConfigTest` kiểm thử 3 mức ưu tiên (`DB_URL`/`DB_USER`/`DB_PASSWORD` -> `db.local.properties` -> fallback), xác nhận fail trước (Red), sau đó cài đặt `resolvePersistenceOverrides` và `loadLocalDbProperties` trong `JpaUtils.java` để đạt **3/3 PASS** (tổng cộng toàn bộ suite JUnit đạt **51/51 PASS**). Đồng thời trong `pom.xml`, tách 2 profile riêng (`junit` mặc định dùng `surefire-junit-platform:3.5.3` với `-XX:+EnableDynamicAgentLoading -Dnet.bytebuddy.experimental=true` cho Mockito trên JDK 25/26, và `selenium` dùng `surefire-testng:3.2.5`) để tránh xung đột runner.

---

## Giai đoạn 4. Viết GitHub Actions (File YAML + Giải thích)

### 4.1. Toàn bộ nội dung `.github/workflows/ci.yml`
```yaml
name: capheQR CI Pipeline (Y5)

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]
  workflow_dispatch:
    inputs:
      test_scope:
        description: "Phạm vi kiểm thử cần chạy"
        required: true
        default: "all"
        type: choice
        options:
          - all
          - smoke

jobs:
  build-and-test:
    name: Build WAR & Automated Tests (${{ inputs.test_scope || 'all' }})
    runs-on: ubuntu-latest

    steps:
      - name: Checkout source code
        uses: actions/checkout@v4

      - name: Set up JDK 25 (Temurin) with Maven cache
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "25"
          cache: maven

      - name: Run Smoke Test Suite (-Dgroups=smoke)
        run: mvn -B test -Dgroups=smoke

      - name: Preserve Smoke ExtentReport snapshot
        if: always() && inputs.test_scope != 'smoke'
        run: |
          if [ -f test-output/ExtentReport.html ]; then
            cp test-output/ExtentReport.html test-output/ExtentReport-smoke.html
          fi

      - name: Run Full Test Suite & Package WAR
        if: inputs.test_scope != 'smoke'
        run: mvn -B clean package

      - name: Upload ExtentReport & Surefire Reports to Artifacts
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: capheqr-test-reports-${{ github.run_number }}
          path: |
            test-output/ExtentReport.html
            test-output/ExtentReport-smoke.html
            target/surefire-reports/
          if-no-files-found: warn
          retention-days: 14
```

### 4.2. Giải thích chi tiết từng thành phần YAML & Cách tạo ExtentReport trong CI
- **`on` (`push`, `pull_request`, `workflow_dispatch`):** Tự động chạy CI mỗi khi có commit đẩy lên hoặc mở Pull Request vào nhánh `main`. Ngoài ra `workflow_dispatch` cho phép bấm chạy thủ công trên giao diện GitHub với lựa chọn `test_scope`: `smoke` (chạy nhanh cổng kiểm thử khói) hoặc `all` (chạy đầy đủ và đóng gói `.war`).
- **`runs-on: ubuntu-latest` & `actions/setup-java@v4`:** Khởi tạo runner Ubuntu kèm JDK `25` (`temurin`) khớp `<release>25</release>` trong `pom.xml`, bật `cache: maven` để tái sử dụng thư viện `~/.m2`, rút ngắn thời gian tải dependency.
- **`mvn -B test -Dgroups=smoke`:** Cờ `-B` (Batch mode) tránh log tiến trình rườm rà; `-Dgroups=smoke` lọc riêng các test case gắn `@Tag("smoke")` (`16` test case khói).
- **Cơ chế tự xuất `ExtentReport.html` cho JUnit 5:** Để Maven Surefire (`mvn test`) tự sinh báo cáo ExtentReports HTML giống Y4, dự án bổ sung `support.ExtentJunitListener` (cài đặt `TestExecutionListener`) và đăng ký qua SPI `src/test/resources/META-INF/services/org.junit.platform.launcher.TestExecutionListener`. Sau bước smoke, workflow sao chép `test-output/ExtentReport-smoke.html` trước khi chạy `mvn -B clean package` (`51/51` test + đóng gói `.war`) sinh `test-output/ExtentReport.html` đầy đủ.
- **`upload-artifact@v4` với `if: always()`:** Đảm bảo dù test Pass hay Fail, báo cáo `ExtentReport.html`, `ExtentReport-smoke.html` và thư mục `target/surefire-reports/` luôn được lưu lên **GitHub Actions Artifacts** trong 14 ngày để giảng viên/dev tải xuống kiểm tra.
- **Kết quả thực tế đã xác nhận trên GitHub Actions:** Run `#1` (`https://github.com/sofepkhachmuabo/sofcafeQR/actions/runs/47729141179`) đạt trạng thái `completed / success` ở mọi bước và tạo thành công artifact `capheqr-test-reports-1` (`43895` bytes).

---

## Giai đoạn 5. Tối ưu & Review (Đề xuất của AI + Quyết định của sinh viên)

| STT | Vấn đề phát hiện khi AI Review | Đề xuất cải tiến | Quyết định của sinh viên & Lý do |
|---|---|---|---|
| **1** | Mật khẩu & chuỗi kết nối Supabase thật bị hardcode trong `persistence.xml`, file `database_postgres.sql` chứa dữ liệu seed nằm trong thư mục dự án. | Chuyển cấu hình thật sang `src/main/resources/db.local.properties` (chặn bằng `.gitignore`), sửa `JpaUtils.java` đọc theo thứ tự `Env -> db.local.properties -> placeholder`, tạo `.env.example` và `db.local.properties.example`. | **Áp dụng ngay (Y5).** Bảo mật tuyệt đối trước khi đưa lên GitHub công khai, vẫn giữ app chạy bình thường ở local Tomcat. |
| **2** | Dữ liệu test trong controller mock dùng domain `@test.com` và chuỗi SĐT dễ nhầm với dữ liệu thật (`0912345678`, `0987654321`). | Chuẩn hóa email test sang `@example.com` (RFC dành cho test) và SĐT giả lập sang dải `09000000xx` / `0300000011` khớp regex `^(03|05|07|08|09)\d{8}$`. | **Áp dụng ngay (Y5).** Vượt qua kiểm tra PII pre-commit 100% mà không ảnh hưởng assertion của 51 unit test. |
| **3** | Lệnh `mvn test` mặc định dùng JUnit 5 chưa tự xuất `ExtentReport.html` cho GitHub Actions Artifacts như profile `selenium`. | Cài đặt `ExtentJunitListener` đăng ký tự động qua Java SPI (`META-INF/services/org.junit.platform.launcher.TestExecutionListener`). | **Áp dụng ngay (Y5).** Không cần sửa bất kỳ lớp test Y3 nào vẫn xuất đầy đủ `ExtentReport.html` cho cả `smoke` và `all`. |
| **4** | Mật khẩu tài khoản trong `User` / `LoginServlet` của ứng dụng Y1 đang so sánh chuỗi thuần (plain-text) để tương thích dữ liệu khởi tạo cũ. | Nâng cấp sang băm mật khẩu bằng BCrypt (`jbcrypt`) và thêm CSRF Token cho form POST. | **Hoãn (ghi nhận đề xuất sau bảo vệ).** Theo đúng nguyên tắc không làm thay đổi hành vi/DB của sản phẩm Y1 khi đang phục vụ kiểm thử bảo vệ môn học. |
| **5** | Bộ Selenium UI (`-Pselenium`) hiện chạy trực tiếp với Tomcat 11 + DB cục bộ, chưa chạy trong workflow CI trên cloud. | Mở rộng thêm job `ui-tests` trên GitHub Actions dùng `services: postgres`, chạy Tomcat headless bằng Docker/Cargo và Selenium Chrome headless. | **Hoãn (mở rộng nâng cao).** CI hiện tại chạy toàn bộ Unit/Controller test trong ~30s rất ổn định và không phụ thuộc DB ngoài, phù hợp phạm vi Y5. |
