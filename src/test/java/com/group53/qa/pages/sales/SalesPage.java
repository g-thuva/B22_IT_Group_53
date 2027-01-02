package com.group53.qa.pages.sales;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

public class SalesPage extends BasePage {
    private static final By TABLE = testId("sales-table");
    private static final By ROWS = By.cssSelector("#sales-table tbody tr[data-id]");
    private static final By EMPTY = testId("sales-empty");
    private static final By SUMMARY = testId("list-summary");
    private static final By TYPE = testId("sale-customer-type");
    private static final By SEARCH = testId("sale-search-button");

    public SalesPage(WebDriver driver) {
        super(driver);
    }

    public record SaleRow(long id, String plant, String quantity, String total, String date,
                          String customer, boolean adminBadge, boolean deleteButton) { }

    public List<SaleRow> rows() {
        wait.until(d -> !d.findElements(ROWS).isEmpty() || isDisplayed(EMPTY));
        return driver.findElements(ROWS).stream().map(row -> new SaleRow(
                Long.parseLong(row.getDomAttribute("data-id")),
                row.findElement(By.className("sale-plant")).getText(),
                row.findElement(By.className("sale-quantity")).getText(),
                row.findElement(By.className("sale-total")).getText(),
                row.findElement(By.className("sale-date")).getText(),
                row.findElement(By.className("sale-customer")).getText(),
                !row.findElements(By.cssSelector(".customer-admin.badge.text-bg-secondary")).isEmpty(),
                row.findElement(By.className("btn-delete")).isDisplayed())).toList();
    }

    public List<String> headers() {
        return visible(TABLE).findElements(By.tagName("th")).stream().map(WebElement::getText).toList();
    }

    public boolean loginFormVisible() {
        return visible(testId("login-username")).isDisplayed() && visible(testId("login-submit")).isDisplayed();
    }

    public boolean canSell() {
        return clickable(testId("sell-plant")).isDisplayed();
    }

    public void search(String keyword) {
        WebElement row = visible(ROWS);
        type(testId("sale-search"), keyword);
        click(SEARCH);
        wait.until(ExpectedConditions.stalenessOf(row));
    }

    public List<String> types() {
        return new Select(visible(TYPE)).getOptions().stream().map(WebElement::getText).toList();
    }

    public void filterByType(String type) {
        WebElement row = visible(ROWS);
        new Select(visible(TYPE)).selectByVisibleText(type);
        wait.until(ExpectedConditions.stalenessOf(row));
    }

    public void nextPage() {
        WebElement row = visible(ROWS);
        click(By.cssSelector("[data-testid='pagination'] [aria-label='Next page']"));
        wait.until(ExpectedConditions.stalenessOf(row));
    }

    public void filterDates(String start, String end) {
        WebElement row = visible(ROWS);
        // Native date inputs use different keyboard formats across browsers. Use the ISO value.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1]; arguments[2].value = arguments[3];",
                visible(testId("sale-sold-from")), start, visible(testId("sale-sold-to")), end);
        click(SEARCH);
        wait.until(d -> isDisplayed(testId("sale-sold-to-error")) || ExpectedConditions.stalenessOf(row).apply(d));
    }

    public String dateError() {
        return text(testId("sale-sold-to-error"));
    }

    public String emptyMessage() {
        return text(EMPTY);
    }

    public String summary() {
        // The summary has zero height when there are no results.
        return driver.findElement(SUMMARY).getText();
    }

    public void delete(long saleId) {
        click(By.cssSelector("#sales-table tr[data-id='" + saleId + "'] .btn-delete"));
    }

    public void waitForRemoval(long saleId) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.cssSelector("#sales-table tr[data-id='" + saleId + "']")));
    }
}
