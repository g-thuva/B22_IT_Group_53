package com.group53.qa.pages.registration;

import com.group53.qa.config.ConfigReader;
import com.group53.qa.pages.BasePage;
import com.group53.qa.pages.common.ClientLoginPage;
import java.net.URI;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.Color;
import org.openqa.selenium.support.ui.ExpectedConditions;
import static org.testng.Assert.*;

public final class RegistrationPage extends BasePage {
    private static final List<String> FIELDS = List.of("fullName", "email", "username", "password", "confirmPassword");

    public RegistrationPage(WebDriver driver) {
        super(driver);
    }

    private WebElement byTestId(String id) {
        return visible(testId(id));
    }

    private void awaitPath(String path) {
        wait.withMessage("Expected driver path " + path)
            .until(d -> path.equals(URI.create(d.getCurrentUrl()).getPath()));
    }

    public void goToRegistration() {
        if (!ConfigReader.getBoolean("headless")) driver.manage().window().maximize();
        open("/client/register");
    }

    public void openAsGuest() {
        goToRegistration();
        visible(By.id("register-form"));
        byTestId("header-login");
    }

    public void checkLayout(String title) {
        byTestId("register-logo");
        assertEquals(byTestId("brand-name").getText(), "QA Training App");
        assertEquals(byTestId("register-title").getText(), title);
        assertEquals(driver.findElements(By.cssSelector("#register-form input")).size(), 5);
        List<String> names = List.of("Full Name", "Email", "Username", "Password", "Confirm Password");
        for (int n = 0; n < FIELDS.size(); n++) {
            String field = FIELDS.get(n);
            visible(By.id(field));
            assertEquals(visible(By.cssSelector("label[for='" + field + "']")).getText(), names.get(n) + " *");
        }
        assertEquals(visible(By.cssSelector("#username ~ .form-text")).getText(),
            "4 to 20 characters: letters, numbers and underscores.");
        assertEquals(visible(By.cssSelector("#password ~ .form-text")).getText(),
            "8 to 20 characters, with an uppercase letter, a lowercase letter and a number.");
        assertEquals(visible(By.id("register-submit")).getText(), "Register");
    }

    public void checkLoginLink(String text) {
        WebElement link = visible(By.id("login-link"));
        assertEquals(link.findElement(By.xpath("..")).getText().replaceAll("\\s+", " "), text);
        assertEquals(URI.create(link.getDomProperty("href")).getPath(), "/client/login");
    }

    public void fill(Map<String, String> data) {
        for (String key : FIELDS) {
            WebElement input = visible(By.id(key));
            input.clear();
            if (!data.get(key).isEmpty()) input.sendKeys(data.get(key));
        }
    }

    public void submit() {
        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(By.id("register-submit")));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", button);
        wait.until(ExpectedConditions.elementToBeClickable(button)).click();
    }

    public void checkMasking(Map<String, String> data) {
        for (String field : FIELDS) {
            WebElement input = visible(By.id(field));
            boolean password = field.toLowerCase(Locale.ROOT).contains("password");
            assertEquals(input.getDomProperty("type"), password ? "password" : "text", field);
            assertTrue(data.get(field).equals(input.getDomProperty("value")), "Input mismatch for " + field);
        }
    }

    public void checkErrors(Map<String, String> expected) {
        wait.until(d -> d.findElements(By.cssSelector("#register-form .invalid-feedback"))
            .stream().anyMatch(WebElement::isDisplayed));
        Map<String, String> actual = new LinkedHashMap<>();
        for (String key : FIELDS) {
            WebElement error = driver.findElement(By.id(key + "-error"));
            if (!error.isDisplayed()) continue;
            WebElement input = driver.findElement(By.id(key));
            actual.put(key, error.getText());
            assertEquals(input.getDomAttribute("aria-invalid"), "true", key);
            assertTrue(error.getRect().getY() >= input.getRect().getY() + input.getRect().getHeight() - 1,
                key + " error must appear below the field");
            var color = java.awt.Color.decode(Color.fromString(error.getCssValue("color")).asHex());
            assertTrue(color.getRed() > color.getGreen() && color.getRed() > color.getBlue(),
                key + " validation message should be red");
        }
        assertEquals(actual, expected, "Visible registration errors");
        assertEquals(URI.create(driver.getCurrentUrl()).getPath(), "/client/register");
    }

    public void checkSuccess(String message) {
        awaitPath("/client/login");
        assertEquals(visible(By.cssSelector("#page-alert .alert-text")).getText(), message);
        visible(By.id("login-form"));
        byTestId("header-login");
        assertTrue(driver.findElements(By.cssSelector("[data-testid='header-logout']")).isEmpty());
    }

    public void loginExistingClient() {
        new ClientLoginPage(driver).openPage()
            .loginAndWait(ConfigReader.get("client.username"), ConfigReader.get("client.password"));
        checkCatalog();
    }

    public void checkCatalog() {
        awaitPath("/client/plants");
        assertEquals(byTestId("header-username").getText(), ConfigReader.get("client.username"));
        assertTrue(driver.findElements(By.id("register-form")).isEmpty());
    }

}
