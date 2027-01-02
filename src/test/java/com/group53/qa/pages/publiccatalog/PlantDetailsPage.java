package com.group53.qa.pages.publiccatalog;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Client App > Plant Details (/client/plants/{id}): name, category path, price,
 * stock badge and Buy button, the Back to Catalog link, or "Plant not found".
 */
public class PlantDetailsPage extends BasePage {

    private static final By NAME = testId("plant-name");
    private static final By CATEGORY = testId("plant-category");
    private static final By PRICE = testId("plant-price");
    private static final By BADGE = testId("stock-badge");
    private static final By BUY = testId("buy-button");
    private static final By BACK = testId("back-to-catalog");
    private static final By NOT_FOUND = testId("plant-not-found");
    private static final By NOT_FOUND_MESSAGE = testId("not-found-message");

    public PlantDetailsPage(WebDriver driver) {
        super(driver);
    }

    public PlantDetailsPage openPage(long plantId) {
        open("/client/plants/" + plantId);
        return waitUntilLoaded();
    }

    /** The page loads the plant after it opens: wait until the plant or "Plant not found" is shown. */
    public PlantDetailsPage waitUntilLoaded() {
        wait.until(d -> isDisplayed(NOT_FOUND) || !d.findElement(NAME).getText().isBlank());
        return this;
    }

    public String name() {
        return text(NAME);
    }

    public String category() {
        return text(CATEGORY);
    }

    public String price() {
        return text(PRICE);
    }

    public WebElement badge() {
        return visible(BADGE);
    }

    public boolean isBuyShown() {
        return isDisplayed(BUY);
    }

    public boolean isBuyEnabled() {
        WebElement buy = visible(BUY);
        return buy.isEnabled() && !String.valueOf(buy.getDomAttribute("class")).contains("disabled");
    }

    /** "Plant not found" when the plant does not exist, otherwise "". */
    public String notFoundMessage() {
        return isDisplayed(NOT_FOUND) ? text(NOT_FOUND_MESSAGE) : "";
    }

    public void backToCatalog() {
        click(BACK);
    }

    public boolean isBackShown() {
        return isDisplayed(BACK);
    }

    /** True when the visible page text contains this text. */
    public boolean showsText(String text) {
        return driver.findElement(By.tagName("body")).getText().contains(text);
    }

    /** The browser tab title, after waiting briefly for the page script to set it. */
    public String tabTitle(String expected) {
        try {
            wait.until(d -> expected.equals(d.getTitle()));
        } catch (org.openqa.selenium.TimeoutException e) {
            // the step's assertion reports the actual title
        }
        return driver.getTitle();
    }
}
