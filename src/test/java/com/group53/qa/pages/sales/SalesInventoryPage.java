package com.group53.qa.pages.sales;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** The two Admin Plants interactions required by the sale history and stock cases. */
public class SalesInventoryPage extends BasePage {
    public SalesInventoryPage(WebDriver driver) {
        super(driver);
    }

    public void editPrice(long plantId, String price) {
        open("/admin/plants/edit/" + plantId);
        type(testId("plant-price"), price);
        click(testId("plant-save"));
        wait.until(ExpectedConditions.urlMatches(".*/admin/plants(\\?.*)?$"));
    }

    public String quantityOf(long plantId, String name) {
        open("/admin/plants");
        var initialRow = visible(By.cssSelector("#plants-table tbody tr[data-id]"));
        type(testId("plant-search"), name);
        click(testId("plant-search-button"));
        wait.until(ExpectedConditions.stalenessOf(initialRow));
        return text(By.cssSelector("#plants-table tr[data-id='" + plantId + "'] .quantity-value"));
    }
}
