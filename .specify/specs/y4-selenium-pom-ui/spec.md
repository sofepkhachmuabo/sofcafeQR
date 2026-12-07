# Specification: Y4 - Selenium WebDriver + Page Object Model + TestNG UI Suite

## 1. Overview
Integrate Selenium WebDriver (`4.29.0`), TestNG (`7.10.2`), and ExtentReports (`5.1.1`) into `capheQR-main` using a dedicated Maven profile (`-Pselenium`) to automate browser UI testing for **Registration**, **Login**, and **CRUD** workflows while keeping Y3's 48 JUnit 5 tests runnable via default `mvn test`.

## 2. Functional Requirements
1. Configure `selenium-java`, `testng`, and `extentreports` dependencies plus Maven profile `selenium` in `pom.xml`.
2. Implement `WebDriverFactory` (`ThreadLocal<WebDriver>`, `-Dheadless=true|false` support, configurable `-Dapp.url=http://localhost:8080/capheQR`).
3. Implement `ExtentManager` and `ExtentTestListener` (`ITestListener` + `ISuiteListener`) writing `test-output/ExtentReport.html` and capturing failure screenshots under `test-output/screenshots/`.
4. Implement Page Object Model (`ui.pages`):
   - `LoginPage`: login form interactions, password visibility toggle, error alert extraction.
   - `EmployeePage` (`/admin/employees`): register new user account, verify row in table, clean up created test account.
   - `DrinkPage` (`/admin/drinks`): full Create -> Read -> Update -> Delete (accept confirm alert) lifecycle on drinks.
5. Implement TestNG test suites (`ui.tests`) with `groups = {"smoke", "ui"}` and `{"regression", "ui"}`:
   - `AuthAndRegistrationUiTest`: Login failure (wrong password), Admin login success, Register new staff account -> verify in list -> Login as newly registered staff -> Admin deletes test account cleanly.
   - `DrinkCrudUiTest`: Full Create -> Read -> Update -> Delete verification on `/admin/drinks` leaving zero leftover test data.

## 3. Acceptance Criteria
- **AC1**: `mvn test` continues running all 48 JUnit 5 Controller tests (`0` failures/errors/skipped).
- **AC2**: `mvn test -Pselenium` executes TestNG Selenium suite (`testng-selenium.xml`) against live Tomcat 11 with all UI tests passing (`0` failures).
- **AC3**: `mvn test -Pselenium -Dgroups=smoke` runs only the `@Test(groups = "smoke")` subset cleanly.
- **AC4**: `test-output/ExtentReport.html` is generated with pass/fail metrics and clean test steps.
- **AC5**: `mvn package` builds the `.war` without regressions.
