package ui.utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Listener TestNG ghi nhận log kiểm thử và chụp màn hình tự động khi có test Selenium FAILED.
 */
public class ExtentTestListener implements ITestListener, ISuiteListener {

    private static final ThreadLocal<ExtentTest> TEST_THREAD = new ThreadLocal<>();
    private final ExtentReports extent = ExtentManager.getInstance();

    @Override
    public void onStart(ISuite suite) {
        System.out.println("=== Bắt đầu chạy TestNG Selenium Suite: " + suite.getName() + " ===");
    }

    @Override
    public void onFinish(ISuite suite) {
        extent.flush();
        System.out.println("=== Đã xuất báo cáo ExtentReport tại: test-output/ExtentReport.html ===");
    }

    @Override
    public void onTestStart(ITestResult result) {
        String desc = result.getMethod().getDescription();
        String title = result.getMethod().getMethodName() + (desc != null && !desc.isEmpty() ? " - " + desc : "");
        ExtentTest test = extent.createTest(title);
        for (String group : result.getMethod().getGroups()) {
            test.assignCategory(group);
        }
        TEST_THREAD.set(test);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest test = TEST_THREAD.get();
        if (test != null) {
            test.pass("PASSED: " + result.getMethod().getMethodName());
        }
        TEST_THREAD.remove();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = TEST_THREAD.get();
        if (test != null) {
            test.fail(result.getThrowable());
            String relPath = captureScreenshot(result.getMethod().getMethodName());
            if (relPath != null) {
                test.fail("Ảnh chụp màn hình tại thời điểm lỗi:",
                        MediaEntityBuilder.createScreenCaptureFromPath(relPath).build());
            }
        }
        TEST_THREAD.remove();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest test = TEST_THREAD.get();
        if (test != null) {
            test.skip("SKIPPED: " + (result.getThrowable() != null ? result.getThrowable().getMessage() : ""));
        }
        TEST_THREAD.remove();
    }

    private String captureScreenshot(String testName) {
        WebDriver driver = WebDriverFactory.getDriver();
        if (driver == null) {
            return null;
        }
        try {
            File dir = new File("test-output/screenshots");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
            String fileName = testName + "_" + ts + ".png";
            File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Path dest = new File(dir, fileName).toPath();
            Files.copy(src.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
            return "screenshots/" + fileName;
        } catch (Exception e) {
            return null;
        }
    }
}
