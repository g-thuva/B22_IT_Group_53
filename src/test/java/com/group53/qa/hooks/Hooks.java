package com.group53.qa.hooks;

import com.group53.qa.context.TestContext;
import com.group53.qa.driver.DriverFactory;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

/**
 * Opens a browser only for scenarios tagged @ui and always closes it.
 * When a UI scenario fails, a screenshot is attached to the Cucumber report
 * (target/cucumber-report.html) as evidence.
 */
public class Hooks {

    private final TestContext context;

    public Hooks(TestContext context) {
        this.context = context;
    }

    @Before("@ui")
    public void openBrowser() {
        context.setDriver(DriverFactory.create());
    }

    @After("@ui")
    public void closeBrowser(Scenario scenario) {
        if (!context.hasDriver()) {
            return;
        }
        try {
            if (scenario.isFailed()) {
                byte[] png = ((TakesScreenshot) context.getDriver()).getScreenshotAs(OutputType.BYTES);
                scenario.attach(png, "image/png", scenario.getName());
            }
        } finally {
            context.getDriver().quit();
        }
    }
}
