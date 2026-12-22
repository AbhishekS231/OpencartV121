
package utilities;

import java.io.ByteArrayInputStream;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestListener;
import org.testng.ITestResult;

import io.qameta.allure.Allure;
import testBase.BaseClass;

public class AllureReportManager implements ITestListener {

	@Override
	public void onTestFailure(ITestResult result) {

		try {

			// Get WebDriver instance from BaseClass
			WebDriver driver = BaseClass.getDriver();

			if (driver != null) {

				// Capture screenshot
				byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);

				// Attach screenshot to Allure Report
				Allure.addAttachment("Failed Test Screenshot", "image/png", new ByteArrayInputStream(screenshot),
						".png");

				System.out.println("Screenshot attached to Allure Report");

			} else {

				System.out.println("WebDriver instance is NULL");

			}

		} catch (Exception e) {

			System.out.println("Unable to attach screenshot to Allure: " + e.getMessage());

		}
	}
}
