package com.group53.qa.pages.admin;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin App > Dashboard (/admin/dashboard): the four summary cards
 * (Categories, Plants, Sales, Client Users) and their "View ..." links.
 * A value is named by its data-testid without the "dashboard-" prefix,
 * e.g. "total-users" or "total-revenue".
 */
public class DashboardPage extends BasePage {

    private static final String PATH = "/admin/dashboard";
    private static final By CARD_TITLES = By.cssSelector(".dashboard-card .card-title");
    /** Filled in last by the page script, so once it has a number all values are loaded. */
    private static final By LAST_VALUE = testId("dashboard-inactive-users");
    private static final String LOADING = "\u2026";   // the "..." placeholder before loading

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public DashboardPage openPage() {
        open(PATH);
        waitForValues();
        return this;
    }

    public List<String> cardTitles() {
        List<String> titles = new ArrayList<>();
        for (WebElement title : driver.findElements(CARD_TITLES)) {
            titles.add(title.getText().trim());
        }
        return titles;
    }

    /** The text shown for a value, e.g. value("total-revenue") -> "1,749.50". */
    public String value(String name) {
        return text(testId("dashboard-" + name));
    }

    /** A count as a number ("1,234" -> 1234). */
    public int count(String name) {
        return Integer.parseInt(value(name).replace(",", ""));
    }

    public String linkLabel(String card) {
        return text(testId("dashboard-link-" + card));
    }

    /** Clicks a card's "View ..." link and returns the path of the page it opened. */
    public String followLink(String card) {
        click(testId("dashboard-link-" + card));
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains(PATH)));
        return currentPath();
    }

    private void waitForValues() {
        wait.until(d -> {
            String shown = d.findElement(LAST_VALUE).getText().trim();
            return !shown.isEmpty() && !shown.equals(LOADING);
        });
    }
}
