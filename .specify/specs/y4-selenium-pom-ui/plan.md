# Architectural Plan: Y4 - Selenium WebDriver + POM + TestNG

## 1. Dual-Framework Coexistence (`JUnit 5` + `TestNG`)
- Default `<build>` plugin `maven-surefire-plugin:3.5.3` keeps `junit-jupiter` provider for Y3 (`<excludes><exclude>**/ui/**</exclude></excludes>`).
- Dedicated `<profile><id>selenium</id>` configures `maven-surefire-plugin` with `<suiteXmlFiles><suiteXmlFile>src/test/resources/testng-selenium.xml</suiteXmlFile></suiteXmlFiles>` and TestNG `groups` property forwarding (`-Dgroups=smoke`).
- Keeping `testng` on `test` classpath allows Eclipse `Run As -> TestNG Suite` on `src/test/resources/testng-selenium.xml`, while Surefire's default execution explicitly excludes `**/ui/**` and pins JUnit Platform so `mvn test` never drops Y3's 48 JUnit tests!

## 2. Page Object & Test Organization
- `src/test/java/ui/utils/WebDriverFactory.java`
- `src/test/java/ui/utils/ExtentManager.java`
- `src/test/java/ui/utils/ExtentTestListener.java`
- `src/test/java/ui/pages/BasePage.java` (shared WebDriverWait & safe click/type helpers, avoiding duplicated wait logic)
- `src/test/java/ui/pages/LoginPage.java`
- `src/test/java/ui/pages/EmployeePage.java`
- `src/test/java/ui/pages/DrinkPage.java`
- `src/test/java/ui/tests/AuthAndRegistrationUiTest.java`
- `src/test/java/ui/tests/DrinkCrudUiTest.java`
- `src/test/resources/testng-selenium.xml`
