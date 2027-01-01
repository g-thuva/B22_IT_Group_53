package com.group53.qa.steps.usermanagement;

import com.group53.qa.api.UsersApi;
import com.group53.qa.config.ConfigReader;
import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.testng.Assert;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Step definitions for the Admin User Management API (UM-API-xx).
 * All data (usernames, emails, statuses) comes from the feature file.
 */
public class UserManagementApiSteps {

    private final TestContext context;
    private final UsersApi users;

    public UserManagementApiSteps(TestContext context) {
        this.context = context;
        this.users = new UsersApi(context.api());
    }

    // ---------- test data ----------

    /**
     * Makes sure each client in the table exists and has the given status.
     * Registers the client if it is missing (409 = already registered is fine),
     * then activates or deactivates it through the Admin API if needed.
     * The database is shared, so tests set up what they need instead of
     * assuming what an earlier test left behind.
     */
    @Given("the following client accounts exist with password {string}:")
    public void theFollowingClientAccountsExist(String password, DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String username = row.get("username");
            Response registered = users.register(row.get("fullName"), row.get("email"), username, password);
            int status = registered.getStatusCode();
            if (status != 201 && status != 409) {
                throw new IllegalStateException("Could not register '" + username + "': HTTP "
                        + status + " " + registered.asString());
            }

            Long id = users.findId(username);
            if (id == null) {
                throw new IllegalStateException("Client '" + username + "' was not found after registering. "
                        + "Is its email already used by another account? " + registered.asString());
            }
            context.put("userId:" + username, id);

            String wanted = row.get("status");
            if (!wanted.equals(users.statusOf(username))) {
                Response changed = "ACTIVE".equals(wanted) ? users.activate(id) : users.deactivate(id);
                if (changed.getStatusCode() != 200) {
                    throw new IllegalStateException("Could not set '" + username + "' to " + wanted
                            + ": HTTP " + changed.getStatusCode() + " " + changed.asString());
                }
            }
        }
    }

    /**
     * Pagination needs more than one page (10 clients per page). Registers
     * extra clients named prefix_01, prefix_02 ... until the total is reached.
     * Clients that already exist are counted, so nothing is added twice.
     */
    @Given("at least {int} client accounts exist, adding clients named {string} with password {string} if needed")
    public void atLeastClientAccountsExist(int wanted, String prefix, String password) {
        int number = 1;
        while (totalClients() < wanted) {
            String username = String.format("%s_%02d", prefix, number++);
            Response registered = users.register("Pager Client", username + "@test.com", username, password);
            if (registered.getStatusCode() != 201 && registered.getStatusCode() != 409) {
                throw new IllegalStateException("Could not register '" + username + "': " + registered.asString());
            }
            if (number > 99) {
                throw new IllegalStateException("Could not reach " + wanted + " client accounts");
            }
        }
    }

    // ---------- actions ----------

    /** Uses the id the Background stored for this client. */
    @When("the admin deactivates the client {string}")
    public void theAdminDeactivatesTheClient(String username) {
        context.setLastResponse(users.deactivate(idOf(username)));
    }

    @When("the admin activates the client {string}")
    public void theAdminActivatesTheClient(String username) {
        context.setLastResponse(users.activate(idOf(username)));
    }

    /** The admin's own id comes from data.user.id in the admin login response. */
    @When("the admin tries to deactivate its own admin account")
    public void theAdminTriesToDeactivateItsOwnAccount() {
        Response login = adminLogin();
        long adminId = login.jsonPath().getLong("data.user.id");
        context.setLastResponse(users.deactivate(adminId));
    }

    /**
     * Logs the client in and proves the token works before the test goes on,
     * so a later 401 can only come from the deactivation.
     */
    @Given("the client {string} with password {string} has logged in and can open {string}")
    public void theClientHasLoggedInAndCanOpen(String username, String password, String path) {
        Response login = context.api().loginResponse(false, username, password);
        Assert.assertEquals(login.getStatusCode(), 200,
                "The client '" + username + "' could not log in: " + login.asString());
        String token = login.jsonPath().getString("data.token");
        context.put("clientToken", token);

        Response opened = context.api().withToken(token).get(path);
        Assert.assertEquals(opened.getStatusCode(), 200,
                "The client's token did not work on " + path + " before deactivation: " + opened.asString());
    }

    // ---------- checks on a single returned user ----------

    @Then("the admin account should still be active and able to use the Admin API")
    public void theAdminAccountShouldStillBeActive() {
        Response login = adminLogin();
        Assert.assertEquals(login.getStatusCode(), 200, "The admin can no longer log in: " + login.asString());
        Assert.assertEquals(login.jsonPath().getString("data.user.status"), "ACTIVE",
                "The admin account is no longer active");
        Response list = users.list(Map.of());
        Assert.assertEquals(list.getStatusCode(), 200,
                "The admin can no longer use the Admin API: " + list.asString());
    }

    @Then("the response should show the client {string} with the status {string}")
    public void theResponseShouldShowTheClient(String username, String status) {
        Response response = context.getLastResponse();
        Assert.assertEquals(response.jsonPath().getString("data.username"), username,
                "Unexpected user in the response");
        Assert.assertEquals(response.jsonPath().getString("data.status"), status,
                "Unexpected status in the response");
        Assert.assertEquals(response.jsonPath().getString("data.role"), "CLIENT",
                "Unexpected role in the response");
    }

    /** Reads the status again from the user list, so the change is proven to be saved. */
    @Then("the client {string} should now have the status {string} in the user list")
    public void theClientShouldNowHaveTheStatus(String username, String status) {
        Assert.assertEquals(users.statusOf(username), status,
                "The status of '" + username + "' in the user list is not what was expected");
    }

    // ---------- checks on the returned page ----------

    @Then("every user in the response should have the role {string}")
    public void everyUserShouldHaveTheRole(String role) {
        List<String> roles = returned("role");
        Assert.assertFalse(roles.isEmpty(), "The response contains no users");
        for (String actual : roles) {
            Assert.assertEquals(actual, role, "A user with another role was returned: " + returned("username"));
        }
    }

    @Then("every user in the response should have the status {string}")
    public void everyUserShouldHaveTheStatus(String status) {
        List<String> statuses = returned("status");
        Assert.assertFalse(statuses.isEmpty(), "The response contains no users");
        for (String actual : statuses) {
            Assert.assertEquals(actual, status, "A user with another status was returned: " + returned("username"));
        }
    }

    @Then("the returned users should include {string}")
    public void theReturnedUsersShouldInclude(String usernames) {
        List<String> actual = returned("username");
        for (String username : split(usernames)) {
            Assert.assertTrue(actual.contains(username), "'" + username + "' is missing from " + actual);
        }
    }

    @Then("the returned users should not include {string}")
    public void theReturnedUsersShouldNotInclude(String usernames) {
        List<String> actual = returned("username");
        for (String username : split(usernames)) {
            Assert.assertFalse(actual.contains(username), "'" + username + "' should not be in " + actual);
        }
    }

    @Then("the returned users should be exactly {string}")
    public void theReturnedUsersShouldBeExactly(String usernames) {
        Assert.assertEquals(returned("username"), split(usernames), "Unexpected users returned");
        Assert.assertEquals(context.getLastResponse().jsonPath().getInt("data.totalElements"),
                split(usernames).size(), "Unexpected totalElements");
    }

    @Then("the returned user {string} should have the email {string}")
    public void theReturnedUserShouldHaveTheEmail(String username, String email) {
        String actual = context.getLastResponse().jsonPath()
                .getString("data.content.find { it.username == '" + username + "' }.email");
        Assert.assertEquals(actual, email, "Unexpected email for '" + username + "'");
    }

    // ---------- checks on the whole list (all pages) ----------

    @Then("the user list across all pages should include {string}")
    public void theFullListShouldInclude(String usernames) {
        List<String> all = users.allUsernames();
        for (String username : split(usernames)) {
            Assert.assertTrue(all.contains(username), "'" + username + "' is missing from the user list " + all);
        }
    }

    @Then("the user list across all pages should not include {string}")
    public void theFullListShouldNotInclude(String usernames) {
        List<String> all = users.allUsernames();
        for (String username : split(usernames)) {
            Assert.assertFalse(all.contains(username), "'" + username + "' should not be in the user list " + all);
        }
    }

    // ---------- helpers ----------

    private int totalClients() {
        return users.list(Map.of("size", 1)).jsonPath().getInt("data.totalElements");
    }

    /** The default admin from config.properties. */
    private Response adminLogin() {
        return context.api().loginResponse(true,
                ConfigReader.get("admin.username"), ConfigReader.get("admin.password"));
    }

    private long idOf(String username) {
        if (!context.has("userId:" + username)) {
            throw new IllegalStateException("'" + username + "' is not in the Background table of this feature.");
        }
        return context.<Long>get("userId:" + username);
    }

    /** One field of every user in the last response, e.g. "username". */
    private List<String> returned(String field) {
        return context.getLastResponse().jsonPath().getList("data.content." + field, String.class);
    }

    /** "nimal_01, kamala_02" -> [nimal_01, kamala_02] */
    private static List<String> split(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}
