package com.group53.qa.pages.publiccatalog;

import com.group53.qa.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.Map;

/**
 * The header on every Client App page (SRS 7.1): a Guest sees Login and Register,
 * a logged-in Client sees their username, My Purchases and Logout.
 */
public class ClientHeader extends BasePage {

    /** Header links by the text the user sees. */
    private static final Map<String, By> LINKS = Map.of(
            "Plants", testId("header-plants"),
            "Login", testId("header-login"),
            "Register", testId("header-register"),
            "My Purchases", testId("header-my-purchases"),
            "Logout", testId("header-logout"));
    private static final By USERNAME = testId("header-username");
    private static final By LOGO = testId("brand-logo");
    private static final By BRAND = By.cssSelector("header .navbar-brand");

    public ClientHeader(WebDriver driver) {
        super(driver);
    }

    public boolean showsLink(String label) {
        return isDisplayed(link(label));
    }

    /** Waits for a link that should be there (the header is filled in by the page script). */
    public boolean waitForLink(String label) {
        try {
            visible(link(label));
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public String username() {
        return text(USERNAME);
    }

    /** True when the header shows the logo and the text "QA Training App". */
    public boolean showsBrand(String name) {
        return isDisplayed(LOGO) && text(BRAND).equals(name);
    }

    /** The link of the current page is marked active (SRS 7.1). */
    public boolean isHighlighted(String label) {
        return String.valueOf(visible(link(label)).getDomAttribute("class")).contains("active");
    }

    public void click(String label) {
        click(link(label));
    }

    private static By link(String label) {
        By link = LINKS.get(label);
        if (link == null) {
            throw new IllegalArgumentException("Unknown header link '" + label + "'. Known: " + LINKS.keySet());
        }
        return link;
    }
}
