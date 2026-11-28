
package testBase;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;
import java.util.Properties;

import org.apache.commons.lang3.RandomStringUtils;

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

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class BaseClass {

    // WebDriver instance shared by test classes
    public static WebDriver driver;

    // Log4j logger
    public Logger logger;

    // Properties object to read config.properties
    public Properties p;

    // =========================================================
    // SETUP METHOD
    // Executes before each test class
    // Reads configuration and initializes the browser
    // =========================================================

    @BeforeClass(groups = {"Sanity", "Regression", "Master"})
    @Parameters({"os", "browser"})
    public void setup(String os, String br) throws IOException {

        // -----------------------------------------------------
        // 1. Load config.properties file
        // -----------------------------------------------------

        p = new Properties();

        try (FileReader file = new FileReader("./src/test/resources/config.properties")) {
            p.load(file);
        }

        // -----------------------------------------------------
        // 2. Initialize Log4j logger
        // -----------------------------------------------------

        logger = LogManager.getLogger(this.getClass());

        // -----------------------------------------------------
        // 3. Read execution environment
        // local  = Execute tests on local machine
        // remote = Execute tests using Selenium Grid
        // -----------------------------------------------------

        String executionEnv = p.getProperty("execution_env");

        if (executionEnv == null) {
            throw new IllegalStateException(
                "execution_env is missing in config.properties"
            );
        }

        // -----------------------------------------------------
        // 4. Remote execution using Selenium Grid
        // -----------------------------------------------------

        if (executionEnv.equalsIgnoreCase("remote")) {

            DesiredCapabilities capabilities = new DesiredCapabilities();

            // Operating system configuration
            if (os.equalsIgnoreCase("windows")) {
                capabilities.setPlatform(Platform.WIN11);
            }
            else if (os.equalsIgnoreCase("linux")) {
                capabilities.setPlatform(Platform.LINUX);
            }
            else if (os.equalsIgnoreCase("mac")) {
                capabilities.setPlatform(Platform.MAC);
            }
            else {
                throw new IllegalArgumentException("Invalid OS: " + os);
            }

            // Browser configuration
            switch (br.toLowerCase()) {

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
                    throw new IllegalArgumentException(
                        "Invalid browser name: " + br
                    );
            }

            // Connect to Selenium Grid
            driver = new RemoteWebDriver(
                new URL("http://localhost:4444/wd/hub"),
                capabilities
            );
        }

        // -----------------------------------------------------
        // 5. Local execution using browser drivers
        // -----------------------------------------------------

        else if (executionEnv.equalsIgnoreCase("local")) {

            switch (br.toLowerCase()) {

                case "chrome":
                    driver = new ChromeDriver();
                    break;

                case "edge":
                    driver = new EdgeDriver();
                    break;

                case "firefox":
                    driver = new FirefoxDriver();
                    break;

                default:
                    throw new IllegalArgumentException(
                        "Invalid browser name: " + br
                    );
            }
        }

        else {
            throw new IllegalArgumentException(
                "Invalid execution environment: " + executionEnv
            );
        }

        // -----------------------------------------------------
        // 6. Browser configuration
        // Configure window and timeouts before opening website
        // -----------------------------------------------------

        driver.manage().window().maximize();

        // Delete existing browser cookies
        driver.manage().deleteAllCookies();

        // Set implicit wait
        driver.manage().timeouts().implicitlyWait(
            Duration.ofSeconds(10)
        );

        // -----------------------------------------------------
        // 7. Launch application URL
        // -----------------------------------------------------

        String appURL = p.getProperty("appURL2");

        if (appURL == null || appURL.trim().isEmpty()) {
            throw new IllegalStateException(
                "appURL2 is missing in config.properties"
            );
        }

        driver.get(appURL);

        logger.info("Browser launched successfully");
        logger.info("Application URL: " + appURL);
        logger.info("Execution Environment: " + executionEnv);
        logger.info("Browser: " + br);
    }

    // =========================================================
    // TEARDOWN METHOD
    // Executes after each test class
    // Closes the browser
    // =========================================================

    @AfterClass(groups = {"Sanity", "Regression", "Master"})
    public void tearDown() {
    	
        if (driver != null) {

            driver.quit();
            driver = null;

            logger.info("Browser closed successfully");
        }
    }

    // =========================================================
    // RANDOM STRING GENERATION
    // Generates random alphabetic characters
    // =========================================================

    public String randomeString() {

        String generatedstring =
            RandomStringUtils.randomAlphabetic(5);

        return generatedstring;
    }

    // =========================================================
    // RANDOM NUMBER GENERATION
    // Generates random numeric characters
    // =========================================================

    public String randomeNumber() {

        String generatednumber =
            RandomStringUtils.randomNumeric(10);

        return generatednumber;
    }

    // =========================================================
    // RANDOM ALPHANUMERIC GENERATION
    // Example output: abc@123
    // =========================================================

    public String randomeAlphaNumberic() {

        String generatedstring =
            RandomStringUtils.randomAlphabetic(3);

        String generatednumber =
            RandomStringUtils.randomNumeric(3);

        return generatedstring + "@" + generatednumber;
    }

    // =========================================================
    // SCREENSHOT METHOD
    // Captures screenshot and saves it in screenshots folder
    // =========================================================

    public String captureScreen(String tname) throws IOException {

        // Generate timestamp for unique screenshot filename
        String timeStamp =
            new SimpleDateFormat("yyyyMMddhhmmss").format(new Date());

        // Capture screenshot
        TakesScreenshot takesScreenshot = (TakesScreenshot) driver;

        File sourceFile =
            takesScreenshot.getScreenshotAs(OutputType.FILE);

        // Create screenshot destination path
        String targetFilePath =
            System.getProperty("user.dir")
            + "\\screenshots\\"
            + tname
            + "_"
            + timeStamp
            + ".png";

        File targetFile = new File(targetFilePath);

        // Ensure screenshots directory exists
        targetFile.getParentFile().mkdirs();

        // Copy screenshot to destination
        java.nio.file.Files.copy(
            sourceFile.toPath(),
            targetFile.toPath(),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING
        );

        return targetFilePath;
    }
}
