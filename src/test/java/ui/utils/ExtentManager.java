package ui.utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;

import java.io.File;

/**
 * Khởi tạo Singleton ExtentReports xuất báo cáo HTML cho TestNG + Selenium (Y4 & Y5).
 */
public class ExtentManager {

    private static ExtentReports extent;

    public static synchronized ExtentReports getInstance() {
        if (extent == null) {
            File reportDir = new File("test-output");
            if (!reportDir.exists()) {
                reportDir.mkdirs();
            }
            ExtentSparkReporter spark = new ExtentSparkReporter("test-output/ExtentReport.html");
            spark.config().setTheme(Theme.STANDARD);
            spark.config().setDocumentTitle("QRCoffeePoly - Selenium Test Report (Y4)");
            spark.config().setReportName("capheQR Automated UI Test Suite");
            spark.config().setEncoding("UTF-8");

            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Project", "capheQR-main (QRCoffeePoly)");
            extent.setSystemInfo("Author", "Le Minh Nhan - TS02658");
            extent.setSystemInfo("Base URL", WebDriverFactory.getBaseUrl());
        }
        return extent;
    }
}
