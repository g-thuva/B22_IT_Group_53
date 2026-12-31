package com.group53.qa.pages.common;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.time.Duration;
import java.util.List;

/**
 * Parts that every Admin and Client page shares: the page alert (success and
 * error messages), the page title and the Admin navigation menu.
 */
public class AppShell extends BasePage {

    private static final By PAGE_ALERT = testId("page-alert");
    private static final By PAGE_TITLE = testId("page-title");
    private static final By ACTIVE_NAV_ITEM = By.cssSelector("a.nav-link.active");

    public AppShell(WebDriver driver) {
        super(driver);
    }

    /** Waits for the page alert to be filled and returns its text. */
    public String alertText() {
        return waitForText(PAGE_ALERT);
    }

    /** Text currently in the page alert, without waiting (empty when no alert is shown). */
    public String alertTextNow() {
        List<WebElement> alerts = driver.findElements(PAGE_ALERT);
        return alerts.isEmpty() ? "" : alerts.get(0).getText().trim();
    }

    /** Gives a page a short moment to show an alert, then reports whether one appeared. */
    public boolean alertAppearsWithin(Duration timeout) {
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, timeout)
                    .until(d -> !alertTextNow().isEmpty());
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public String pageTitle() {
        return text(PAGE_TITLE);
    }

    public String activeNavItem() {
        return text(ACTIVE_NAV_ITEM);
    }

    public void openPath(String path) {
        open(path);
    }
}
