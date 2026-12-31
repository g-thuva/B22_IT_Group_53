package com.group53.qa.context;

import com.group53.qa.api.ApiClient;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.util.HashMap;
import java.util.Map;

/**
 * One instance per scenario, shared by every step class through constructor
 * injection (cucumber-picocontainer). Use this to pass values between steps
 * instead of static fields, which break when scenarios run in parallel.
 */
public class TestContext {

    private final ApiClient api = new ApiClient();
    private final Map<String, Object> values = new HashMap<>();
    private WebDriver driver;
    private Response lastResponse;

    public ApiClient api() {
        return api;
    }

    // ---------- browser ----------

    public WebDriver getDriver() {
        if (driver == null) {
            throw new IllegalStateException("No browser is open. Tag the scenario or feature with @ui.");
        }
        return driver;
    }

    public void setDriver(WebDriver driver) {
        this.driver = driver;
    }

    public boolean hasDriver() {
        return driver != null;
    }

    // ---------- API responses ----------

    public Response getLastResponse() {
        if (lastResponse == null) {
            throw new IllegalStateException("No API request has been sent in this scenario yet.");
        }
        return lastResponse;
    }

    public void setLastResponse(Response response) {
        this.lastResponse = response;
    }

    // ---------- values shared between steps ----------

    public void put(String key, Object value) {
        values.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        if (!values.containsKey(key)) {
            throw new IllegalStateException("No value named '" + key + "' was stored earlier in this scenario.");
        }
        return (T) values.get(key);
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }
}
