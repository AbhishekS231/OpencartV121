
package pageObjects;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class HomePage extends BasePage {

    // Constructor
    public HomePage(WebDriver driver) {
        super(driver);
    }

    // My Account parent link
    @FindBy(xpath = "//div[@id='top-links']//a[.//span[normalize-space()='My Account']]")
    WebElement lnkMyaccount;

    // Register link
    @FindBy(xpath = "//a[normalize-space()='Register']")
    WebElement lnkRegister;

    // Login link
    @FindBy(linkText = "Login")
    WebElement linkLogin;

    // Click My Account
    public void clickMyAccount() {
        lnkMyaccount.click();
    }

    // Click Register
    public void clickRegister() {
        lnkRegister.click();
    }

    // Click Login
    public void clickLogin() {
        linkLogin.click();
    }
}
