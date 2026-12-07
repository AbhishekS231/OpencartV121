package pageObjects;

import java.time.Duration;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class SearchPage extends BasePage {

    private WebDriverWait wait;

    // Constructor
    public SearchPage(WebDriver driver) {
        super(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    // Search textbox
    @FindBy(xpath = "//input[@placeholder='Search']")
    WebElement txtSearchBox;

    // Search button
    @FindBy(xpath = "//button[@class='btn btn-default btn-lg']")
    WebElement btnSearch;

    // Add to Cart button
    @FindBy(xpath = "//span[normalize-space()='Add to Cart']")
    WebElement btnAddToCart;

    // Enter product name
    public void setSearch(String productName) {
        WebElement searchBox = wait.until(
                ExpectedConditions.visibilityOf(txtSearchBox));
        searchBox.clear();
        searchBox.sendKeys(productName);
    }

    // Click Search button
    public void clickSearch() {
        wait.until(ExpectedConditions.elementToBeClickable(btnSearch)).click();
    }

    // Search product
    public void searchProduct(String productName) {
        setSearch(productName);
        clickSearch();
    }

    // Scroll to Add to Cart
    public void scrollToAddToCart() {
        WebElement addToCartButton = wait.until(
                ExpectedConditions.visibilityOf(btnAddToCart));

        ((JavascriptExecutor) driver).executeScript(
            "arguments[0].scrollIntoView({block:'center'});",
            addToCartButton
        );
    }

    // Validate Add to Cart button
    public boolean isAddToCartDisplayed() {
        try {
            return wait.until(
                    ExpectedConditions.visibilityOf(btnAddToCart)).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }
}