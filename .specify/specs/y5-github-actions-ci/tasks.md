# Implementation Tasks: Y5 - GitHub Actions CI/CD

- [x] **T01**: Extract DB credentials from `persistence.xml` into `src/main/resources/db.local.properties`, create `.example` files, replace secrets in `persistence.xml` with safe placeholders.
- [x] **T02 (TDD Red)**: Write `src/test/java/utils/JpaUtilsConfigTest.java` verifying env var > `db.local.properties` > none override priority and run it to observe fail.
- [x] **T03 (TDD Green)**: Implement `resolvePersistenceOverrides(...)` and wire into `JpaUtils.getFactory()`, verify `JpaUtilsConfigTest` passes.
- [x] **T04**: Create `.gitignore` enforcing `secret-leak-prevention` and normalize `@test.com` / synthetic phones in `src/test/java/controller/**`.
- [x] **T05**: Inspect `TestExecutionListener` API via `javap`, implement `support.ExtentJunitListener` + SPI service file, verify `test-output/ExtentReport.html` generation.
- [x] **T06**: Create `.github/workflows/ci.yml` supporting `push`/`pull_request`/`workflow_dispatch`, `smoke` group, full build/test, and `ExtentReport.html` + `surefire-reports` artifact upload.
- [x] **T07**: Run `mvn test -Dgroups=smoke` and `mvn clean package` to confirm 100% pass and updated `ExtentReport.html`.
- [x] **T08**: Initialize local Git (`git init -b main`), run strict pre-commit secret/PII scan over `git diff --cached --name-only`, create clean initial commit, sync `.antigravity/`, and guide user to push to a brand-new GitHub repository.
