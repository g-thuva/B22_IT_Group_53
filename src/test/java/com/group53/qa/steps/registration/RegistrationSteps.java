package com.group53.qa.steps.registration;

import com.group53.qa.api.PayloadBuilder;
import com.group53.qa.config.ConfigReader;
import com.group53.qa.context.TestContext;
import com.group53.qa.pages.registration.RegistrationPage;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import java.util.*;
import static org.testng.Assert.*;

public class RegistrationSteps {
    private final TestContext context;
    private RegistrationData data;
    private RegistrationData existing;
    private long createdId;

    public RegistrationSteps(TestContext context) {
        this.context = context;
    }

    private RegistrationPage page() {
        return new RegistrationPage(context.getDriver());
    }

    private Response register(String body) {
        return context.api().guest().redirects().follow(false)
                .body(body).post("/api/client/public/auth/register");
    }

    @Given("a fresh valid registration")
    public void fresh() {
        data = new RegistrationData();
        context.put("registration.account", data);
    }

    @Given("the registration field {string} is {string}")
    public void field(String key, String value) { data.set(key, value); }

    @Given("both registration passwords are {string}")
    public void passwords(String value) {
        data.set("password", value);
        data.set("confirmPassword", value);
    }

    @Given("a separate active registration exists")
    public void createAnother() {
        existing = new RegistrationData();
        Response fixture = register(existing.body());
        assertEquals(fixture.statusCode(), 201, "Fixture registration failed");
        assertEquals(fixture.jsonPath().getString("data.username"), existing.get("username"));
        assertEquals(fixture.jsonPath().getString("data.status"), "ACTIVE");
        createdId = fixture.jsonPath().getLong("data.id");
        assertTrue(createdId > 0, "Missing test account ID");
    }

    @Given("its {string} is reused in uppercase")
    public void duplicate(String key) {
        data.set(key, existing.get(key).toUpperCase(Locale.ROOT));
    }

    @Given("the registration uses the configured Admin username")
    public void admin() { data.set("username", ConfigReader.get("admin.username")); }

    @Given("the administrator deactivates that test account")
    public void deactivate() {
        assertTrue(createdId > 0, "Only deactivate the newly created fixture");
        String token = context.api().adminToken();
        assertTrue(token != null && !token.isBlank(), "Missing Admin token");
        Response result = context.api().withToken(token).redirects().follow(false)
                .pathParam("id", createdId).patch("/api/admin/users/{id}/deactivate");
        assertEquals(result.statusCode(), 200, "Could not deactivate the newly created fixture");
        assertTrue(result.jsonPath().getBoolean("success"), "Deactivation was unsuccessful");
    }

    @Given("the registration uses its inactive username")
    public void reuseInactive() { data.set("username", existing.get("username")); }

    @When("the guest posts the registration")
    public void post() { context.setLastResponse(register(data.body())); }

    @When("the guest posts an empty registration object")
    public void empty() {
        context.setLastResponse(register(PayloadBuilder.build("registration/empty", Map.of())));
    }

    @Then("registration returns {int} and {string}")
    public void verifyResponse(int status, String message) {
        Response response = context.getLastResponse();
        assertEquals(response.statusCode(), status, "Registration HTTP status");
        assertTrue(response.contentType().toLowerCase(Locale.ROOT).contains("application/json"));
        Object success = response.jsonPath().get("success");
        assertEquals(success, Boolean.valueOf(status == 201), "success flag");
        assertEquals(response.jsonPath().getString("message"), message);
        if (status != 201) assertNull(response.jsonPath().get("data"), "Unexpected account on rejection");
    }

    @Then("the returned account matches the submitted details with role {string} and status {string}")
    public void verifyAccount(String role, String status) {
        var json = context.getLastResponse().jsonPath();
        for (String key : List.of("username", "email", "fullName"))
            assertEquals(json.getString("data." + key), data.get(key).trim(), key);
        assertEquals(json.getString("data.role"), role);
        assertEquals(json.getString("data.status"), status);
        assertTrue(json.getLong("data.id") > 0);
        assertNull(json.get("errors"));
    }

    private void errors(Map<String, String> expected) {
        Map<String, String> actual = context.getLastResponse().jsonPath().getMap("errors");
        assertEquals(actual, expected, "Registration API field errors");
    }

    @Then("the registration error map contains exactly")
    public void allApiErrors(DataTable table) { errors(table.asMap(String.class, String.class)); }

    @Then("the only API registration error is {string} with {string}")
    public void apiError(String key, String message) { errors(Map.of(key, message)); }

    @Given("a guest opens registration")
    public void guest() { page().openAsGuest(); }

    @Then("the registration page shows {string} and five mandatory fields")
    public void layout(String title) { page().checkLayout(title); }

    @Then("the registration page offers {string}")
    public void link(String text) { page().checkLoginLink(text); }

    @When("the guest submits the registration form")
    public void submit() {
        RegistrationPage form = page();
        form.fill(data.form());
        form.submit();
    }

    @When("the guest submits the blank registration form")
    public void submitEmpty() { page().submit(); }

    @Then("the guest reaches login with {string}")
    public void success(String message) { page().checkSuccess(message); }

    @Then("the visible registration errors are exactly")
    public void allErrors(DataTable table) { page().checkErrors(table.asMap(String.class, String.class)); }

    @Then("the only visible registration error is {string} with {string}")
    public void visibleError(String key, String message) { page().checkErrors(Map.of(key, message)); }

    @When("the guest fills in the registration form")
    public void fill() { page().fill(data.form()); }

    @Then("registration masks both passwords and shows the other values as text")
    public void masking() { page().checkMasking(data.form()); }

    @Given("the configured existing client is signed in")
    public void signIn() { page().loginExistingClient(); }

    @When("the signed-in client requests registration")
    public void requestPage() { page().goToRegistration(); }

    @Then("the catalog is shown instead of the registration form")
    public void catalog() { page().checkCatalog(); }
}
