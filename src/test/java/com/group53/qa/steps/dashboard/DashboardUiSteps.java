package com.group53.qa.steps.dashboard;

import com.group53.qa.api.UsersApi;
import com.group53.qa.context.TestContext;
import com.group53.qa.pages.admin.DashboardPage;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.Assert;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Step definitions for the Admin App Dashboard (DB-UI-xx).
 * Card values are named by their data-testid without "dashboard-",
 * e.g. "total-users". Expected values come from the feature file or
 * from the dashboard summary API, never from fixed numbers in Java.
 */
public class DashboardUiSteps {

    private static final String SUMMARY = "/api/admin/dashboard/summary";

    private final TestContext context;

    public DashboardUiSteps(TestContext context) {
        this.context = context;
    }

    private DashboardPage dashboard() {
        return new DashboardPage(context.getDriver());
    }

    @Given("the admin opens the Dashboard")
    public void theAdminOpensTheDashboard() {
        dashboard().openPage();
    }

    // ---------- cards and values ----------

    @Then("the dashboard should show the cards {string}")
    public void theDashboardShouldShowTheCards(String titles) {
        Assert.assertEquals(dashboard().cardTitles(), split(titles), "Unexpected dashboard cards");
    }

    /** Each row: | value | summary field |, e.g. | total-users | users.total | */
    @Then("each dashboard value should match the dashboard summary API:")
    public void eachDashboardValueShouldMatchTheApi(DataTable table) {
        JsonPath summary = summaryNow();
        DashboardPage page = dashboard();
        for (Map<String, String> row : table.asMaps()) {
            int expected = summary.getInt("data." + row.get("summary field"));
            Assert.assertEquals(page.count(row.get("value")), expected,
                    "Dashboard value '" + row.get("value") + "' does not match " + row.get("summary field"));
        }
    }

    /** Revenue is shown with a thousands separator and two decimals, e.g. 1,749.50 */
    @Then("the dashboard total revenue should match the API with two decimals and a thousands separator")
    public void theRevenueShouldMatchTheApi() {
        BigDecimal revenue = new BigDecimal(summaryNow().getString("data.sales.revenue"));
        Assert.assertEquals(dashboard().value("total-revenue"), money(revenue), "Unexpected total revenue");
    }

    /** Each row: | card | label | page |. Checks every link, then reports all that were wrong. */
    @Then("each dashboard link should open its list page:")
    public void eachDashboardLinkShouldOpenItsListPage(DataTable table) {
        List<String> problems = new ArrayList<>();
        for (Map<String, String> row : table.asMaps()) {
            DashboardPage page = dashboard().openPage();
            String label = page.linkLabel(row.get("card"));
            if (!label.equals(row.get("label"))) {
                problems.add("the " + row.get("card") + " link says '" + label + "' instead of '" + row.get("label") + "'");
                continue;
            }
            String opened = page.followLink(row.get("card"));
            if (!opened.startsWith(row.get("page"))) {
                problems.add("'" + label + "' opened " + opened + " instead of " + row.get("page"));
            }
        }
        Assert.assertTrue(problems.isEmpty(), "Dashboard links: " + String.join("; ", problems));
    }

    // ---------- changes since a noted point ----------

    /** Uses "the current dashboard summary has been noted" (the API step) as the starting point. */
    @Then("the dashboard {string} should show the noted {string} plus {int}")
    public void theDashboardValueShouldShowTheNotedPlus(String value, String summaryField, int added) {
        JsonPath before = context.get("dashboardBefore");
        Assert.assertEquals(dashboard().count(value), before.getInt("data." + summaryField) + added,
                "Unexpected dashboard value '" + value + "'");
    }

    @Then("the dashboard total revenue should show the noted revenue plus {string}")
    public void theRevenueShouldShowTheNotedRevenuePlus(String added) {
        JsonPath before = context.get("dashboardBefore");
        BigDecimal expected = new BigDecimal(before.getString("data.sales.revenue")).add(new BigDecimal(added));
        Assert.assertEquals(dashboard().value("total-revenue"), money(expected), "Unexpected total revenue");
    }

    /** Notes the Client Users counts as shown on the page, e.g. before a deactivation. */
    @Given("the Client Users counts on the dashboard have been noted")
    public void theClientUsersCountsHaveBeenNoted() {
        DashboardPage page = dashboard();
        for (String value : List.of("total-users", "active-users", "inactive-users")) {
            context.put("shown:" + value, page.count(value));
        }
    }

    @Then("the dashboard {string} should have changed by {int}")
    public void theDashboardValueShouldHaveChangedBy(String value, int change) {
        int before = context.get("shown:" + value);
        Assert.assertEquals(dashboard().count(value), before + change,
                "Unexpected change in dashboard value '" + value + "'");
    }

    @Then("the dashboard {string} should equal the number of clients with the status {string}")
    public void theDashboardValueShouldEqualTheClients(String value, String status) {
        Response list = new UsersApi(context.api()).list(Map.of("status", status, "size", 1));
        Assert.assertEquals(dashboard().count(value), list.jsonPath().getInt("data.totalElements"),
                "Dashboard value '" + value + "' does not match the clients with status " + status);
    }

    // ---------- helpers ----------

    private JsonPath summaryNow() {
        Response response = context.api().asAdmin().get(SUMMARY);
        Assert.assertEquals(response.getStatusCode(), 200, "Could not read the dashboard summary: " + response.asString());
        return response.jsonPath();
    }

    /** 1749.5 -> "1,749.50" */
    private static String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f", amount);
    }

    private static List<String> split(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}
