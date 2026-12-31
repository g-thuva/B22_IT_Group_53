package com.group53.qa.steps.common;

import com.group53.qa.config.ConfigReader;
import com.group53.qa.context.TestContext;
import com.group53.qa.pages.common.AdminLoginPage;
import com.group53.qa.pages.common.AppShell;
import com.group53.qa.pages.common.ClientLoginPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

import java.time.Duration;

/**
 * UI steps shared by every module. Reuse these wordings in your feature files
 * instead of writing your own copy (duplicate step definitions break the run).
 */
public class CommonUiSteps {

    private final TestContext context;

    public CommonUiSteps(TestContext context) {
        this.context = context;
    }

    @Given("the admin is logged in to the Admin App")
    public void theAdminIsLoggedIn() {
        new AdminLoginPage(context.getDriver()).openPage()
                .loginAndWait(ConfigReader.get("admin.username"), ConfigReader.get("admin.password"));
    }

    @Given("the client {string} with password {string} is logged in to the Client App")
    public void theClientIsLoggedIn(String username, String password) {
        new ClientLoginPage(context.getDriver()).openPage().loginAndWait(username, password);
    }

    @When("the browser opens {string}")
    public void theBrowserOpens(String path) {
        new AppShell(context.getDriver()).openPath(path);
    }

    @Then("the page alert should show {string}")
    public void thePageAlertShouldShow(String expected) {
        Assert.assertEquals(new AppShell(context.getDriver()).alertText(), expected, "Unexpected page alert");
    }

    @Then("no page alert should be shown")
    public void noPageAlertShouldBeShown() {
        AppShell shell = new AppShell(context.getDriver());
        Assert.assertFalse(shell.alertAppearsWithin(Duration.ofSeconds(2)),
                "No alert was expected, but the page showed: " + shell.alertTextNow());
    }

    @Then("{string} should be highlighted in the Admin navigation menu")
    public void shouldBeHighlightedInTheNavigationMenu(String item) {
        Assert.assertEquals(new AppShell(context.getDriver()).activeNavItem(), item,
                "Unexpected highlighted menu item");
    }

    @Then("the browser should be on {string}")
    public void theBrowserShouldBeOn(String path) {
        AppShell shell = new AppShell(context.getDriver());
        shell.waitForPath(path);
        Assert.assertTrue(shell.currentPath().startsWith(path), "Unexpected page: " + shell.currentPath());
    }
}
