package support;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.TestTag;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

import java.io.File;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JUnit Platform TestExecutionListener tự động xuất ExtentReports HTML
 * tại test-output/ExtentReport.html cho mọi lượt chạy Maven Surefire (CI/CD Y5).
 */
public class ExtentJunitListener implements TestExecutionListener {

    private final Map<String, ExtentTest> testMap = new ConcurrentHashMap<>();
    private ExtentReports extent;
    private TestPlan currentPlan;

    @Override
    public synchronized void testPlanExecutionStarted(TestPlan testPlan) {
        this.currentPlan = testPlan;
        this.testMap.clear();
        if (testPlan == null || !testPlan.containsTests()) {
            this.extent = null;
            return;
        }
        File reportDir = new File("test-output");
        if (!reportDir.exists()) {
            reportDir.mkdirs();
        }
        ExtentSparkReporter spark = new ExtentSparkReporter("test-output/ExtentReport.html");
        spark.config().setTheme(Theme.STANDARD);
        spark.config().setDocumentTitle("QRCoffeePoly - CI Automated Test Report (Y5)");
        spark.config().setReportName("capheQR JUnit 5 & Mockito Test Suite");
        spark.config().setEncoding("UTF-8");

        ExtentReports reports = new ExtentReports();
        reports.attachReporter(spark);
        reports.setSystemInfo("Project", "capheQR-main (QRCoffeePoly)");
        reports.setSystemInfo("Suite", "JUnit 5 + Mockito 5");
        reports.setSystemInfo("Java Version", System.getProperty("java.version", "unknown"));
        reports.setSystemInfo("OS", System.getProperty("os.name", "unknown"));
        String groups = System.getProperty("groups", "all");
        reports.setSystemInfo("Groups Filter", (groups == null || groups.isBlank()) ? "all" : groups);
        this.extent = reports;
    }

    @Override
    public void executionStarted(TestIdentifier testIdentifier) {
        if (extent == null || !testIdentifier.isTest()) {
            return;
        }
        getOrCreateTest(testIdentifier);
    }

    @Override
    public void executionSkipped(TestIdentifier testIdentifier, String reason) {
        if (extent == null || !testIdentifier.isTest()) {
            return;
        }
        ExtentTest node = getOrCreateTest(testIdentifier);
        node.skip(reason != null && !reason.isBlank() ? reason : "Test bị bỏ qua");
    }

    @Override
    public void executionFinished(TestIdentifier testIdentifier, TestExecutionResult result) {
        if (extent == null || !testIdentifier.isTest()) {
            return;
        }
        ExtentTest node = getOrCreateTest(testIdentifier);
        switch (result.getStatus()) {
            case SUCCESSFUL -> node.pass("Test passed");
            case ABORTED -> node.skip(result.getThrowable()
                    .map(t -> "Aborted: " + t.getMessage())
                    .orElse("Test aborted"));
            case FAILED -> {
                Optional<Throwable> error = result.getThrowable();
                if (error.isPresent()) {
                    node.fail(error.get());
                } else {
                    node.fail("Test failed");
                }
            }
        }
    }

    @Override
    public synchronized void testPlanExecutionFinished(TestPlan testPlan) {
        if (extent != null) {
            extent.flush();
            testMap.clear();
            extent = null;
        }
    }

    private ExtentTest getOrCreateTest(TestIdentifier id) {
        return testMap.computeIfAbsent(id.getUniqueId(), key -> {
            String title = buildDisplayLabel(id);
            ExtentTest node = createExtentTestSynced(title);
            for (TestTag tag : id.getTags()) {
                node.assignCategory(tag.getName());
            }
            if (currentPlan != null) {
                currentPlan.getParent(id).ifPresent(parent -> {
                    for (TestTag tag : parent.getTags()) {
                        node.assignCategory(tag.getName());
                    }
                });
            }
            return node;
        });
    }

    private synchronized ExtentTest createExtentTestSynced(String title) {
        return extent.createTest(title);
    }

    private String buildDisplayLabel(TestIdentifier id) {
        if (currentPlan == null) {
            return id.getDisplayName();
        }
        Optional<TestIdentifier> parentOpt = currentPlan.getParent(id);
        if (parentOpt.isPresent()) {
            TestIdentifier parent = parentOpt.get();
            if (!parent.getTags().isEmpty() || !parent.getParentId().isEmpty()) {
                String parentName = parent.getDisplayName();
                if (!"JUnit Jupiter".equals(parentName) && !"JUnit Vintage".equals(parentName)) {
                    return parentName + " :: " + id.getDisplayName();
                }
            }
        }
        return id.getDisplayName();
    }
}
