package testCases;

import org.testng.Assert;
import org.testng.annotations.Test;

import pageObjects.HomePage;
import pageObjects.LoginPage;
import pageObjects.MyAccountPage;
import testBase.BaseClass;

public class TC002_LoginTest extends BaseClass {

	@Test(
			groups = {"Sanity", "Master"},
		description = "Verify that a user can log in successfully"
	)
	public void verify_login() {
		logger.info("****** Starting TC002_LoginTest ******");

		try {
			HomePage homePage = new HomePage(getDriver());
			homePage.clickMyAccount();
			homePage.clickLogin();

			LoginPage loginPage = new LoginPage(getDriver());
			loginPage.setEmail(p.getProperty("email"));
			loginPage.setPassword(p.getProperty("password"));
			loginPage.clickLogin();

			MyAccountPage myAccountPage = new MyAccountPage(getDriver());
			Assert.assertTrue(
					myAccountPage.isMyAccountPageExists(),
					"Login failed: the My Account page was not displayed."
			);
		} finally {
			logger.info("****** Finished TC002_LoginTest ******");
		}
	}

}
