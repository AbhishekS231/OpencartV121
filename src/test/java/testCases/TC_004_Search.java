package testCases;

import org.testng.Assert;
import org.testng.annotations.Test;

import pageObjects.SearchPage;
import testBase.BaseClass;

public class TC_004_Search extends BaseClass {

    private static final String PRODUCT_TO_SEARCH = "Phone";

    @Test(
            groups = {"Regression", "Master"},
            description = "Verify that a searched product displays the Add to Cart button"
    )
    public void verify_search_product() {
        SearchPage searchPage = new SearchPage(getDriver());

        searchPage.searchProduct(PRODUCT_TO_SEARCH);
        searchPage.scrollToAddToCart();

        Assert.assertTrue(
                searchPage.isAddToCartDisplayed(),
                "Add to Cart button is not displayed for the searched product."
        );
    }
}