package com.group53.qa.driver;

import com.group53.qa.config.ConfigReader;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import java.time.Duration;

/**
 * The only place that decides which browser opens.
 * Switch browser without touching any test:  mvnw.cmd test -Dbrowser=firefox
 * Selenium Manager downloads the matching driver (chromedriver / geckodriver) automatically.
 */
public final class DriverFactory {

    /**
     * Keeps the browser working normally when its window is hidden behind
     * another window, and turns off fade animations (the pages use Bootstrap,
     * which skips animations when the browser asks for reduced motion).
     * Without this, a dialog can stay "invisible" to Selenium mid-fade.
     */
    private static final String[] CHROMIUM_STABILITY_ARGS = {
            "--force-prefers-reduced-motion",
            "--disable-backgrounding-occluded-windows",
            "--disable-renderer-backgrounding",
            "--disable-background-timer-throttling"
    };

    private DriverFactory() {
    }

    public static WebDriver create() {
        String browser = ConfigReader.get("browser").toLowerCase();
        boolean headless = ConfigReader.getBoolean("headless");

        WebDriver driver = switch (browser) {
            case "chrome" -> {
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--window-size=1366,900");
                options.addArguments(CHROMIUM_STABILITY_ARGS);
                if (headless) {
                    options.addArguments("--headless=new");
                }
                yield new ChromeDriver(options);
            }
            case "firefox" -> {
                FirefoxOptions options = new FirefoxOptions();
                options.addArguments("--width=1366", "--height=900");
                options.addPreference("ui.prefersReducedMotion", 1);
                if (headless) {
                    options.addArguments("-headless");
                }
                yield new FirefoxDriver(options);
            }
            case "edge" -> {
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--window-size=1366,900");
                options.addArguments(CHROMIUM_STABILITY_ARGS);
                if (headless) {
                    options.addArguments("--headless=new");
                }
                yield new EdgeDriver(options);
            }
            default -> throw new IllegalArgumentException(
                    "Unsupported browser '" + browser + "'. Use chrome, firefox or edge.");
        };

        // No implicit wait: pages use explicit waits (see BasePage), which the lecturer prefers
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(ConfigReader.getInt("pageLoadTimeout")));
        return driver;
    }
}
