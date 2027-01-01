package com.group53.qa.pages.common;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Client App login page: /client/login */
public class ClientLoginPage extends BasePage {

    private static final By USERNAME = testId("login-username");
    private static final By PASSWORD = testId("login-password");
    private static final By SUBMIT = testId("login-submit");
    private static final By ALERT = testId("login-alert");
    private static final By TITLE = testId("login-title");
    private static final By HEADER_LOGOUT = testId("header-logout");

    public ClientLoginPage(WebDriver driver) {
        super(driver);
    }

    public ClientLoginPage openPage() {
        open("/client/login");
        visible(USERNAME);
        return this;
    }

    public void loginAs(String username, String password) {
        type(USERNAME, username);
        type(PASSWORD, password);
        click(SUBMIT);
    }

    /** Logs in and waits until the Client App shows the signed-in header (Logout link). */
    public void loginAndWait(String username, String password) {
        loginAs(username, password);
        visible(HEADER_LOGOUT);
    }

    /**
     * Logs in and waits for the outcome: returns "" when the Client App shows the
     * signed-in header, or the login alert text when the login was refused.
     */
    public String loginAndGetError(String username, String password) {
        loginAs(username, password);
        wait.until(d -> isDisplayed(HEADER_LOGOUT)
                || !d.findElements(ALERT).isEmpty() && !d.findElement(ALERT).getText().isBlank());
        return isDisplayed(HEADER_LOGOUT) ? "" : text(ALERT);
    }

    public boolean isShown() {
        return isDisplayed(TITLE) && isDisplayed(USERNAME);
    }

    public String alertText() {
        return waitForText(ALERT);
    }
}
