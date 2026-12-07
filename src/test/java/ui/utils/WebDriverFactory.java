package ui.utils;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

/**
 * Quản lý Chrome WebDriver theo ThreadLocal cho bộ kiểm thử giao diện Selenium (Y4).
 * Hỗ trợ cấu hình URL hệ thống qua -Dapp.url và chế độ chạy ẩn qua -Dheadless=true|false.
 */
public class WebDriverFactory {

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    public static String getBaseUrl() {
        String url = System.getProperty("app.url");
        if (url == null || url.isBlank()) {
            url = System.getenv("CAPHEQR_APP_URL");
        }
        if (url == null || url.isBlank()) {
            url = "http://localhost:8080/capheQR";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static void initDriver() {
        if (DRIVER.get() == null) {
            ChromeOptions options = new ChromeOptions();
            options.setPageLoadStrategy(PageLoadStrategy.EAGER);
            options.addArguments("--disable-search-engine-choice-screen");
            options.addArguments("--remote-allow-origins=*");
            options.addArguments("--window-size=1920,1080");

            String headlessProp = System.getProperty("headless", "true");
            String headlessEnv = System.getenv("HEADLESS");
            if ("true".equalsIgnoreCase(headlessProp) || "true".equalsIgnoreCase(headlessEnv)) {
                options.addArguments("--headless=new");
                options.addArguments("--no-sandbox");
                options.addArguments("--disable-dev-shm-usage");
            }

            WebDriver webDriver = new ChromeDriver(options);
            webDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
            webDriver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
            webDriver.manage().timeouts().scriptTimeout(Duration.ofSeconds(30));
            DRIVER.set(webDriver);
        }
    }

    public static WebDriver getDriver() {
        return DRIVER.get();
    }

    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } catch (Exception ignored) {
            } finally {
                DRIVER.remove();
            }
        }
    }
}
