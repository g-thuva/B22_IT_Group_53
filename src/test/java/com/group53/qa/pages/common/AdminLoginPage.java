package com.group53.qa.pages.common;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Admin App login page: /admin/login */
public class AdminLoginPage extends BasePage {

    private static final By USERNAME = testId("login-username");
    private static final By PASSWORD = testId("login-password");
    private static final By SUBMIT = testId("login-submit");
    private static final By ALERT = testId("login-alert");
    private static final By LOGOUT = testId("nav-logout");

    public AdminLoginPage(WebDriver driver) {
        super(driver);
    }

    public AdminLoginPage openPage() {
        open("/admin/login");
        visible(USERNAME);
        return this;
    }

    public void loginAs(String username, String password) {
        type(USERNAME, username);
        type(PASSWORD, password);
        click(SUBMIT);
    }

    /** Logs in and waits until the Admin App has loaded (the Logout button appears). */
    public void loginAndWait(String username, String password) {
        loginAs(username, password);
        visible(LOGOUT);
    }

    public String alertText() {
        return waitForText(ALERT);
    }
}
