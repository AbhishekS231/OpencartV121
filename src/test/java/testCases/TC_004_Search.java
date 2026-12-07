package testCases;

import org.testng.Assert;
import org.testng.annotations.Test;

import pageObjects.SearchPage;
import testBase.BaseClass;

public class TC_004_Search extends BaseClass {

    @Test(groups = {"Regression", "Master"})
    public void verify_search_product() {
        SearchPage sp = new SearchPage(driver);

        sp.searchProduct("Phone");
        sp.scrollToAddToCart();

        Assert.assertTrue(sp.isAddToCartDisplayed(),
                "Add to Cart button is not displayed!");
    }
}