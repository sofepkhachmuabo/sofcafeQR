# Architectural Plan: Y3 - JUnit 5 Controller Test Suite

## 1. Tech Stack & Dependencies
- `org.junit.jupiter:junit-jupiter:5.12.2` (includes `api`, `params`, `engine`)
- `org.mockito:mockito-core:5.18.0` + `org.mockito:mockito-junit-jupiter:5.18.0` (ByteBuddy compatible with JDK 25/26 class versions; add `-XX:+EnableDynamicAgentLoading` / `-Dnet.bytebuddy.experimental=true` in Surefire `<argLine>` if needed)
- `org.apache.maven.plugins:maven-surefire-plugin:3.5.3` supporting JUnit Platform `@Tag` filtering (`-Dgroups=smoke`).

## 2. Package & Test Structure
- `src/test/java/support/ServletTestSupport.java`:
  - Reusable helper wrapping `HttpServletRequest`, `HttpServletResponse`, `HttpSession`, `ServletContext`, `RequestDispatcher`, `FilterChain`, `StringWriter`/`PrintWriter` capture, and parameter/attribute backing maps.
  - Reusable `ServletConfig` init helper so `servlet.init(config)` sets `ServletContext` properly (`InvoiceServlet`, `MenuServlet`, etc.).
- `src/test/java/filter/AuthFilterTest.java` (`TC_A01`–`TC_A03`)
- `src/test/java/controller/admin/LoginServletTest.java` (`TC_A04`–`TC_A10`)
- `src/test/java/controller/customer/CustomerOrderControllerTest.java` (`TC_B01`–`TC_B13`)
- `src/test/java/controller/admin/AdminCrudControllerTest.java` (`TC_C01`–`TC_C11`)
- `src/test/java/controller/staff/OperationsAndReportControllerTest.java` (`TC_D01`–`TC_D14`)

## 3. TDD & Quality Workflow
1. Configure `pom.xml` dependencies and Surefire.
2. Verify JDK 26 + Mockito smoke compatibility first before scaling tests.
3. Build `ServletTestSupport` and write each test suite verifying negative assertions / failure sensitivity where appropriate, then pass green cleanly.
4. Run full `mvn test`, `mvn test -Dgroups=smoke`, and `mvn package`.
5. Update `Y2_TestPlan_TestCase_CapheQR.docx` (and backup copy in `C:\Users\thanh\Desktop\`) with execution table results.
