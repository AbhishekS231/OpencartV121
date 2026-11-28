
package pageObjects;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.FindBy;

public class SearchPage extends BasePage {

    // Constructor
    public SearchPage(WebDriver driver) {
        super(driver);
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
        txtSearchBox.clear();
        txtSearchBox.sendKeys(productName);
    }

    // Click Search button
    public void clickSearch() {
        btnSearch.click();
    }

    // Search product
    public void searchProduct(String productName) {
        setSearch(productName);
        clickSearch();
    }

    // Scroll to Add to Cart
    public void scrollToAddToCart() {
        ((JavascriptExecutor) driver).executeScript(
            "arguments[0].scrollIntoView({block:'center'});",
            btnAddToCart
        );
    }

    // Validate Add to Cart button
    public boolean isAddToCartDisplayed() {
        return btnAddToCart.isDisplayed();
    }
}

