package com.group53.qa.steps.common;

import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.testng.Assert;

/**
 * API steps shared by every module. Reuse these wordings in your feature files
 * instead of writing your own copy (duplicate step definitions break the run).
 */
public class CommonApiSteps {

    private final TestContext context;

    public CommonApiSteps(TestContext context) {
        this.context = context;
    }

    @Given("the admin is authenticated through the API")
    public void theAdminIsAuthenticated() {
        context.put("adminToken", context.api().adminToken());
    }

    @Given("the client {string} with password {string} is authenticated through the API")
    public void theClientIsAuthenticated(String username, String password) {
        context.put("clientToken", context.api().clientToken(username, password));
        context.put("clientUsername", username);
    }

    @When("a guest sends a GET request to {string}")
    public void aGuestSendsAGetRequest(String path) {
        context.setLastResponse(context.api().guest().get(path));
    }

    @When("the admin sends a GET request to {string}")
    public void theAdminSendsAGetRequest(String path) {
        context.setLastResponse(context.api().asAdmin().get(path));
    }

    /**
     * Same request with query parameters from a two-column table, e.g.
     *   | search | KAMALA02@TEST |
     */
    @When("the admin sends a GET request to {string} with the query parameters:")
    public void theAdminSendsAGetRequestWithQueryParameters(String path, DataTable parameters) {
        context.setLastResponse(context.api().asAdmin().queryParams(parameters.asMap()).get(path));
    }

    /** Uses the token from "the client ... is authenticated through the API". */
    @When("the client sends a GET request to {string}")
    public void theClientSendsAGetRequest(String path) {
        String token = context.get("clientToken");
        context.setLastResponse(context.api().withToken(token).get(path));
    }

    @Then("the response status code should be {int}")
    public void theResponseStatusCodeShouldBe(int expected) {
        Response response = context.getLastResponse();
        Assert.assertEquals(response.getStatusCode(), expected,
                "Unexpected status code. Body: " + response.asString());
    }

    @Then("the response message should be {string}")
    public void theResponseMessageShouldBe(String expected) {
        Assert.assertEquals(context.getLastResponse().jsonPath().getString("message"), expected,
                "Unexpected message in the response");
    }

    @Then("the response should have the field error {string} with message {string}")
    public void theResponseShouldHaveTheFieldError(String field, String expected) {
        Response response = context.getLastResponse();
        Assert.assertEquals(response.jsonPath().getString("errors." + field), expected,
                "Unexpected error for field '" + field + "'. Body: " + response.asString());
    }

    @Then("the response should not contain a data field")
    public void theResponseShouldNotContainData() {
        Assert.assertNull(context.getLastResponse().jsonPath().get("data"),
                "The response should not contain a data field");
    }
}
