package ui.tests;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;
import ui.utils.ExtentTestListener;
import ui.utils.WebDriverFactory;

/**
 * Lớp test cơ sở cho các kịch bản Selenium UI Test (Y4): quản lý vòng đời WebDriver và cấu hình chung.
 */
@Listeners(ExtentTestListener.class)
public abstract class BaseUiTest {

    protected static final String ADMIN_EMAIL = resolveConfig("admin.email", "CAPHEQR_ADMIN_EMAIL", "admin@qrcoffee.com");
    protected static final String ADMIN_PASS = resolveConfig("admin.password", "CAPHEQR_ADMIN_PASSWORD", "admin123");

    private static String resolveConfig(String sysProp, String envVar, String defaultVal) {
        String value = System.getProperty(sysProp);
        if (value != null && !value.isBlank()) {
            return value;
        }
        value = System.getenv(envVar);
        if (value != null && !value.isBlank()) {
            return value;
        }
        return defaultVal;
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        WebDriverFactory.initDriver();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        WebDriverFactory.quitDriver();
    }
}
