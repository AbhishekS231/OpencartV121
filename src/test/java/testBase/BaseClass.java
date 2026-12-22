package testBase;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Properties;
import java.util.UUID;

import org.apache.commons.lang3.RandomStringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.Platform;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.remote.DesiredCapabilities;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Parameters;

public class BaseClass {

    private static final String CONFIG_RESOURCE = "/config.properties";
    private static final String DEFAULT_GRID_URL = "http://localhost:4444/wd/hub";
    private static final Duration IMPLICIT_WAIT = Duration.ofSeconds(10);
    private static final DateTimeFormatter SCREENSHOT_TIMESTAMP =
            DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss_SSS");
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    protected Logger logger;
    public Properties p;

    /** Returns the WebDriver belonging to the current TestNG worker thread. */
    public static WebDriver getDriver() {
        return DRIVER.get();
    }

    @BeforeClass(groups = {"Sanity", "Regression", "Master", "Datadriven"})
    @Parameters({"os", "browser"})
    public void setup(String os, String browser) throws IOException {
        logger = LogManager.getLogger(getClass());
        p = loadProperties();

        String executionEnv = requiredProperty("execution_env").toLowerCase(Locale.ROOT);
        WebDriver webDriver = null;

        try {
            if ("remote".equals(executionEnv)) {
                webDriver = createRemoteDriver(os, browser);
            } else if ("local".equals(executionEnv)) {
                webDriver = createLocalDriver(browser);
            } else {
                throw new IllegalArgumentException(
                        "Unsupported execution_env '" + executionEnv + "'. Use 'local' or 'remote'.");
            }

            DRIVER.set(webDriver);
            webDriver.manage().window().maximize();
            webDriver.manage().deleteAllCookies();
            webDriver.manage().timeouts().implicitlyWait(IMPLICIT_WAIT);
            webDriver.get(requiredProperty("appURL2"));

            logger.info("Browser launched successfully: {} ({})", browser, executionEnv);
            logger.info("Application URL: {}", requiredProperty("appURL2"));
        } catch (IOException | RuntimeException e) {
            if (webDriver != null) {
                try {
                    webDriver.quit();
                } catch (RuntimeException quitError) {
                    e.addSuppressed(quitError);
                }
            }
            DRIVER.remove();
            throw e;
        }
    }

    private Properties loadProperties() throws IOException {
        Properties properties = new Properties();
        try (InputStream input = getClass().getResourceAsStream(CONFIG_RESOURCE)) {
            if (input == null) {
                throw new IOException("Configuration resource not found: " + CONFIG_RESOURCE);
            }
            properties.load(input);
        }
        return properties;
    }

    private String requiredProperty(String key) {
        String value = p.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Required property '" + key + "' is missing or blank.");
        }
        return value.trim();
    }

    private WebDriver createLocalDriver(String browser) {
        switch (normalize(browser, "browser").toLowerCase(Locale.ROOT)) {
            case "chrome":
                return new ChromeDriver();
            case "edge":
                return new EdgeDriver();
            case "firefox":
                return new FirefoxDriver();
            default:
                throw new IllegalArgumentException("Unsupported browser: " + browser);
        }
    }

    private WebDriver createRemoteDriver(String os, String browser) throws IOException {
        DesiredCapabilities capabilities = new DesiredCapabilities();
        capabilities.setPlatform(getPlatform(os));

        String normalizedBrowser = normalize(browser, "browser").toLowerCase(Locale.ROOT);
        switch (normalizedBrowser) {
            case "chrome":
                capabilities.setBrowserName("chrome");
                break;
            case "edge":
                capabilities.setBrowserName("MicrosoftEdge");
                break;
            case "firefox":
                capabilities.setBrowserName("firefox");
                break;
            default:
                throw new IllegalArgumentException("Unsupported browser: " + browser);
        }

        String gridUrl = p.getProperty("grid_url", DEFAULT_GRID_URL).trim();
        if (gridUrl.isEmpty()) {
            throw new IllegalStateException("Property 'grid_url' must not be blank.");
        }
        return new RemoteWebDriver(new URL(gridUrl), capabilities);
    }

    private Platform getPlatform(String os) {
        switch (normalize(os, "os").toLowerCase(Locale.ROOT)) {
            case "windows":
            case "win":
                return Platform.WIN11;
            case "linux":
                return Platform.LINUX;
            case "mac":
            case "macos":
                return Platform.MAC;
            default:
                throw new IllegalArgumentException("Unsupported operating system: " + os);
        }
    }

    private String normalize(String value, String parameterName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Test parameter '" + parameterName + "' is required.");
        }
        return value.trim();
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        WebDriver webDriver = DRIVER.get();
        try {
            if (webDriver != null) {
                webDriver.quit();
                if (logger != null) {
                    logger.info("Browser closed successfully");
                }
            }
        } finally {
            DRIVER.remove();
        }
    }

    public String randomeString() {
        return RandomStringUtils.randomAlphabetic(5);
    }

    public String randomeNumber() {
        return RandomStringUtils.randomNumeric(10);
    }

    public String randomeAlphaNumberic() {
        return randomAlphaNumeric();
    }

    public String randomString() {
        return RandomStringUtils.randomAlphabetic(5);
    }

    public String randomNumber() {
        return RandomStringUtils.randomNumeric(10);
    }

    public String randomAlphaNumeric() {
        return RandomStringUtils.randomAlphabetic(3)
                + "@"
                + RandomStringUtils.randomNumeric(3);
    }

    public String captureScreen(String testName) throws IOException {
        WebDriver webDriver = getDriver();
        if (webDriver == null) {
            throw new IllegalStateException("Cannot capture a screenshot: no WebDriver is active on this thread.");
        }
        if (!(webDriver instanceof TakesScreenshot)) {
            throw new IllegalStateException("The active WebDriver does not support screenshots.");
        }

        String safeTestName = testName == null || testName.trim().isEmpty()
                ? "screenshot"
                : testName.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        Path screenshotDirectory = Paths.get(System.getProperty("user.dir"), "screenshots");
        Files.createDirectories(screenshotDirectory);

        String fileName = safeTestName + "_"
                + LocalDateTime.now().format(SCREENSHOT_TIMESTAMP)
                + "_" + UUID.randomUUID() + ".png";
        Path screenshotPath = screenshotDirectory.resolve(fileName);
        Path temporaryScreenshot = ((TakesScreenshot) webDriver).getScreenshotAs(OutputType.FILE).toPath();
        Files.copy(temporaryScreenshot, screenshotPath);

        return screenshotPath.toAbsolutePath().toString();
    }
}