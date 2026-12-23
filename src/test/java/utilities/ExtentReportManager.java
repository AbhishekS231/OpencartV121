package utilities;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;

import testBase.BaseClass;

public class ExtentReportManager implements ITestListener, ISuiteListener {

    private static final Logger LOGGER = LogManager.getLogger(ExtentReportManager.class);
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss_SSS");

    private ExtentReports extent;
    private Path reportPath;

    @Override
    public synchronized void onStart(ISuite suite) {
        initializeReport();
        LOGGER.info("Starting Extent report for suite: {}", suite.getName());
    }

    @Override
    public void onStart(ITestContext context) {
        initializeReport();
    }

    private synchronized void initializeReport() {
        if (extent != null) {
            return;
        }

        try {
            Path reportsDirectory = Paths.get(System.getProperty("user.dir"), "reports");
            Files.createDirectories(reportsDirectory);
            String reportName = "Test-Report-"
                    + LocalDateTime.now().format(TIMESTAMP_FORMAT)
                    + "-" + UUID.randomUUID() + ".html";
            reportPath = reportsDirectory.resolve(reportName).toAbsolutePath();

            ExtentSparkReporter sparkReporter = new ExtentSparkReporter(reportPath.toString());
            sparkReporter.config().setDocumentTitle("OpenCart Automation Report");
            sparkReporter.config().setReportName("OpenCart Functional Testing");
            sparkReporter.config().setTheme(Theme.DARK);

            extent = new ExtentReports();
            extent.attachReporter(sparkReporter);
            extent.setSystemInfo("Application", "OpenCart");
            extent.setSystemInfo("User", System.getProperty("user.name", "unknown"));
            extent.setSystemInfo("Operating System", System.getProperty("os.name", "unknown"));
            extent.setSystemInfo("Java Version", System.getProperty("java.version", "unknown"));
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create the reports directory.", e);
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest test = createTest(result);
        addExecutionContext(test, result.getTestContext());
        long durationMillis = result.getEndMillis() - result.getStartMillis();
        test.log(Status.PASS, "Test passed in " + durationMillis + " ms.");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = createTest(result);
        addExecutionContext(test, result.getTestContext());
        test.log(Status.FAIL, "Test failed.");

        Throwable failure = result.getThrowable();
        if (failure != null) {
            test.log(Status.INFO, failure.toString());
        }

        Object testInstance = result.getInstance();
        if (testInstance instanceof BaseClass) {
            try {
                String screenshotPath = ((BaseClass) testInstance).captureScreen(result.getName());
                test.addScreenCaptureFromPath(screenshotPath, "Failure screenshot");
            } catch (IOException | RuntimeException e) {
                test.log(Status.WARNING, "Could not capture failure screenshot: " + e.getMessage());
                LOGGER.warn("Could not capture screenshot for test {}", result.getName(), e);
            }
        } else {
            test.log(Status.WARNING, "Screenshot unavailable: test instance does not extend BaseClass.");
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest test = createTest(result);
        addExecutionContext(test, result.getTestContext());
        test.log(Status.SKIP, "Test skipped.");

        Throwable reason = result.getThrowable();
        if (reason != null) {
            test.log(Status.INFO, reason.toString());
        }
    }

    private ExtentTest createTest(ITestResult result) {
        initializeReport();
        ExtentTest test = extent.createTest(
                result.getTestClass().getName() + "." + result.getName());
        test.assignCategory(result.getMethod().getGroups());
        return test;
    }

    private void addExecutionContext(ExtentTest test, ITestContext context) {
        String browser = context.getCurrentXmlTest().getParameter("browser");
        String os = context.getCurrentXmlTest().getParameter("os");
        if (browser != null && !browser.trim().isEmpty()) {
            test.info("Browser: " + browser);
        }
        if (os != null && !os.trim().isEmpty()) {
            test.info("Operating system: " + os);
        }
    }

    @Override
    public synchronized void onFinish(ISuite suite) {
        if (extent != null) {
            extent.flush();
            LOGGER.info("Extent report saved to: {}", reportPath);
        }
    }
}