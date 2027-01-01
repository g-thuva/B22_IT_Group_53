package com.group53.qa.pages.common;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * The confirmation pop-up the Admin App shows before a destructive action
 * (for example "Deactivate user"). Shared, because other modules use it too.
 */
public class ConfirmDialog extends BasePage {

    private static final By DIALOG = testId("confirm-dialog");
    private static final By TITLE = By.id("confirm-title");
    private static final By MESSAGE = testId("confirm-message");
    private static final By CANCEL = testId("confirm-cancel");
    private static final By OK = testId("confirm-ok");

    public ConfirmDialog(WebDriver driver) {
        super(driver);
    }

    /** Open means visible and fully shown (Bootstrap adds "show" once the dialog is up). */
    public ConfirmDialog waitUntilOpen() {
        visible(DIALOG);
        wait.until(ExpectedConditions.attributeContains(DIALOG, "class", "show"));
        visible(CANCEL);
        return this;
    }

    public String title() {
        return text(TITLE);
    }

    public String message() {
        return text(MESSAGE);
    }

    public String cancelLabel() {
        return text(CANCEL);
    }

    public String confirmLabel() {
        return text(OK);
    }

    public void confirm() {
        waitUntilOpen();
        click(OK);
        waitUntilClosed();
    }

    public void cancel() {
        waitUntilOpen();
        click(CANCEL);
        waitUntilClosed();
    }

    public void waitUntilClosed() {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(DIALOG));
    }

    public boolean isOpen() {
        return isDisplayed(DIALOG);
    }

    /** Gives the page a short moment to open the dialog, then reports whether it did. */
    public boolean opensWithin(Duration timeout) {
        try {
            new WebDriverWait(driver, timeout).until(ExpectedConditions.visibilityOfElementLocated(DIALOG));
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }
}
