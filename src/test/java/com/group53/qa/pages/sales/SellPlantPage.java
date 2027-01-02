package com.group53.qa.pages.sales;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

public class SellPlantPage extends BasePage {
    private static final By PLANTS = testId("sell-plant-select");
    private static final By QUANTITY = testId("sell-quantity");

    public SellPlantPage(WebDriver driver) {
        super(driver);
    }

    public List<String> options() {
        return new Select(visible(PLANTS)).getOptions().stream().map(WebElement::getText).toList();
    }

    public String quantity() {
        return visible(QUANTITY).getDomProperty("value");
    }

    public void enter(long plantId, String quantity) {
        new Select(visible(PLANTS)).selectByValue(String.valueOf(plantId));
        type(QUANTITY, quantity);
    }

    public String preview() {
        return text(testId("sale-summary")).replaceAll("\\s+", " ");
    }

    public void submit() {
        click(testId("sell-submit"));
    }

    public void cancel() {
        click(testId("sell-cancel"));
    }

    public String plantError() {
        return text(testId("sell-plant-error"));
    }

    public String quantityError() {
        return text(testId("sell-quantity-error"));
    }
}
