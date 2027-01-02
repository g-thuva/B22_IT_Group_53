package com.group53.qa.pages;

import com.group53.qa.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Shared helpers for every page object. All waiting is explicit
 * (WebDriverWait for a condition) - never Thread.sleep or fixed waits.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.getInt("explicitWait")));
    }

    /** Locator for the app's data-testid attributes, e.g. testId("login-submit"). */
    protected static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    protected void open(String path) {
        driver.get(ConfigReader.baseUrl() + path);
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement clickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void click(By locator) {
        clickable(locator).click();
    }

    protected void type(By locator, String text) {
        WebElement field = visible(locator);
        field.clear();
        field.sendKeys(text);
    }

    protected String text(By locator) {
        return visible(locator).getText().trim();
    }

    protected boolean isDisplayed(By locator) {
        List<WebElement> found = driver.findElements(locator);
        return !found.isEmpty() && found.get(0).isDisplayed();
    }

    /** Waits until an element's text is not empty and returns it (for alerts filled in by JavaScript). */
    protected String waitForText(By locator) {
        return wait.ignoring(StaleElementReferenceException.class).until(d -> {
            String value = d.findElement(locator).getText().trim();
            return value.isEmpty() ? null : value;
        });
    }

    public void waitForPath(String path) {
        wait.until(ExpectedConditions.urlContains(path));
    }

    public String currentPath() {
        String url = driver.getCurrentUrl();
        String base = ConfigReader.baseUrl();
        return url.startsWith(base) ? url.substring(base.length()) : url;
    }
}
