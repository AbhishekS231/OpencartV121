
package testCases;

import org.testng.Assert;
import org.testng.annotations.Test;

import pageObjects.SearchPage;
import testBase.BaseClass;

public class TC_004_Search extends BaseClass {

    @Test(groups={"Regression","Master"})
    public void verify_search_product() {

        logger.info("***** Starting TC_004_Search *****");

        try {

            // SearchPage
            SearchPage sp = new SearchPage(driver);

            logger.info("Searching for Phone...");

            sp.searchProduct("Phone");

            logger.info("Scrolling to Add to Cart button...");

            sp.scrollToAddToCart();

            logger.info("Validating Add to Cart button...");

            boolean target = sp.isAddToCartDisplayed();

            Assert.assertTrue(target,
                    "Add to Cart button is not displayed!");

            logger.info("Search test passed successfully.");

        }
        catch (Exception e) {

            logger.error("Test failed: " + e.getMessage());

            Assert.fail("Test failed: " + e.getMessage());

        }
        finally {

            logger.info("***** Finished TC_004_Search *****");
        }
    }
}
