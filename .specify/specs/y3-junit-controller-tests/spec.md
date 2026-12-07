# Specification: Y3 - JUnit 5 Controller Test Suite for capheQR-main

## 1. Overview
Implement automated JUnit 5 controller/filter unit tests integrated directly into `capheQR-main` covering all 48 test cases designed in Y2 (`Y2_TestPlan_TestCase_CapheQR.docx`), execute them via Maven Surefire, verify zero regression in WAR packaging, and complete the Y2 test case document with actual execution results.

## 2. Functional Requirements
1. Configure JUnit 5 (`junit-jupiter`, `junit-jupiter-params`) and Mockito 5.x (`mockito-core`, `mockito-junit-jupiter`) plus `maven-surefire-plugin` in `pom.xml`.
2. Keep production Servlet/Filter source code intact (zero behavioral risk to Y1 application), isolating DB/Hibernate via Mockito (`MockedConstruction`, `MockedStatic<JpaUtils>`) and Servlet API interface mocks.
3. Implement tests mapped 1-to-1 to Y2 IDs `TC_A01..TC_A10`, `TC_B01..TC_B13`, `TC_C01..TC_C11`, `TC_D01..TC_D14`.
4. Tag tests with `@Tag("smoke")` and `@Tag("regression")` to prepare for Y5 CI/CD selective execution.
5. Update `C:\Users\thanh\OneDrive\Desktop\Y2_TestPlan_TestCase_CapheQR.docx` with execution results (`Kết quả thực tế` & `Trạng thái`).

## 3. Acceptance Criteria
- **AC1**: `pom.xml` includes JUnit 5, Mockito 5.x, and Surefire plugin configured cleanly for Java 25/26.
- **AC2**: Shared helper `ServletTestSupport` provides reusable request, response, session, servlet-context, and writer mocks without duplication.
- **AC3**: All 48 test cases (`TC_A01..TC_D14`) are implemented with clear `@DisplayName`, JUnit `@Tag`, and meaningful assertions on redirects, forwards, session attributes, JSON outputs, and DAO interactions.
- **AC4**: `mvn test` executes all 48+ test methods with 0 failures, 0 errors, and 0 skipped tests.
- **AC5**: `mvn test -Dgroups=smoke` executes the smoke subset cleanly, and `mvn package` succeeds cleanly.
- **AC6**: `Y2_TestPlan_TestCase_CapheQR.docx` on Desktop reflects actual execution outcomes (PASS) and test summary.
