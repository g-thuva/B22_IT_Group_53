package com.group53.qa.steps.registration;

import com.group53.qa.context.TestContext;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import java.util.Locale;
import static org.testng.Assert.*;

/** REG-API-16 uses the same account and raw responses as the registration steps. */
public class RegistrationLoginRegressionSteps {
    private final TestContext context;
    private Scenario scenario;
    private String submittedUsername;
    private String submittedPassword;
    private boolean reused;

    public RegistrationLoginRegressionSteps(TestContext context) {
        this.context = context;
    }

    @Before("@REG-API-16")
    public void captureScenario(Scenario scenario) {
        this.scenario = scenario;
    }

    @Then("registration creates an active client with HTTP 201")
    public void verifyRegistrationCreatedActiveClient() {
        RegistrationData data = context.get("registration.account");
        submittedUsername = data.get("username");
        submittedPassword = data.get("password");
        Response registerResponse = context.getLastResponse();
        String contentType = String.valueOf(registerResponse.contentType()).toLowerCase(Locale.ROOT);
        boolean isJson = contentType.contains("application/json");
        Object success = isJson ? registerResponse.jsonPath().get("success") : null;
        String message = isJson ? registerResponse.jsonPath().getString("message") : null;
        String role = isJson ? registerResponse.jsonPath().getString("data.role") : null;
        String status = isJson ? registerResponse.jsonPath().getString("data.status") : null;

        scenario.log(String.format(
            "Register summary: POST /api/client/public/auth/register -> HTTP %d, success=%s, message=%s, role=%s, status=%s",
            registerResponse.statusCode(), success, message, role, status));

        assertEquals(registerResponse.statusCode(), 201, "Setup registration HTTP status");
        assertTrue(isJson, "Registration response must be JSON");
        assertEquals(success, Boolean.TRUE, "Registration success flag");
        assertEquals(message, "Registration successful. Please log in.", "Registration message");
        assertEquals(registerResponse.jsonPath().getString("data.username"), submittedUsername, "Registered username");
        assertEquals(role, "CLIENT", "Registered role");
        assertEquals(status, "ACTIVE", "Registered status");
        assertTrue(registerResponse.jsonPath().getLong("data.id") > 0, "Registered client ID");
    }

    @When("that client immediately logs in with the same credentials")
    public void immediatelyLogIn() {
        RegistrationData account = context.get("registration.account");
        String user = account.get("username");
        String password = account.get("password");
        reused = submittedUsername.equals(user) && submittedPassword.equals(password);
        assertTrue(reused, "First login must reuse the registration credentials");
        context.setLastResponse(context.api().loginResponse(false, user, password));
    }

    @Then("the client login returns HTTP 200 with {string} and a non-empty token")
    public void verifyImmediateLogin(String expectedMessage) {
        Response loginResponse = context.getLastResponse();
        String contentType = String.valueOf(loginResponse.contentType()).toLowerCase(Locale.ROOT);
        boolean isJson = contentType.contains("application/json");
        Object success = isJson ? loginResponse.jsonPath().get("success") : null;
        String message = isJson ? loginResponse.jsonPath().getString("message") : null;
        String token = isJson ? loginResponse.jsonPath().getString("data.token") : null;
        boolean tokenPresent = token != null && !token.isBlank();

        scenario.log(String.format(
            "Login summary: POST /api/client/public/auth/login -> HTTP %d, success=%s, message=%s, credentialsReusedExactly=%s, tokenPresent=%s",
            loginResponse.statusCode(), success, message, reused, tokenPresent));

        assertEquals(loginResponse.statusCode(), 200, "Client login HTTP status");
        assertTrue(isJson, "Login response must be JSON");
        assertEquals(success, Boolean.TRUE, "Login success flag");
        assertEquals(message, expectedMessage, "Login response message");
        assertTrue(tokenPresent, "Login response must include a non-empty bearer token");

        String authenticatedUser = loginResponse.jsonPath().getString("data.user.username");
        if (authenticatedUser != null) {
            assertEquals(authenticatedUser, submittedUsername, "Authenticated username");
        }
    }
}
