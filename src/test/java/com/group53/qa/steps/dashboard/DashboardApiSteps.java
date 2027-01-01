package com.group53.qa.steps.dashboard;

import com.group53.qa.api.InventoryApi;
import com.group53.qa.api.UsersApi;
import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Step definitions for the Admin Dashboard summary API (DB-API-xx).
 *
 * The database is shared by the whole group, so these steps do not expect
 * fixed totals. They either compare the dashboard with the list APIs, or
 * note the counts first and check how much they changed.
 */
public class DashboardApiSteps {

    private static final String SUMMARY = "/api/admin/dashboard/summary";

    private final TestContext context;
    private final UsersApi users;
    private final InventoryApi inventory;

    /** What this scenario created, removed again after it (see cleanUp). */
    private final List<Long> createdPlants = new ArrayList<>();
    private final List<Long> createdCategories = new ArrayList<>();

    public DashboardApiSteps(TestContext context) {
        this.context = context;
        this.users = new UsersApi(context.api());
        this.inventory = new InventoryApi(context.api());
    }

    // ---------- test data ----------

    @Given("the current dashboard summary has been noted")
    public void theCurrentDashboardSummaryHasBeenNoted() {
        Response response = context.api().asAdmin().get(SUMMARY);
        Assert.assertEquals(response.getStatusCode(), 200, "Could not read the dashboard: " + response.asString());
        context.put("dashboardBefore", response.jsonPath());
    }

    /**
     * Creates the main category and sub-category if they do not exist yet,
     * then adds each plant in the table to the sub-category.
     */
    @Given("the following plants are added to the sub-category {string} under the main category {string}:")
    public void theFollowingPlantsAreAdded(String subCategory, String mainCategory, DataTable table) {
        long mainId = mainCategoryId(mainCategory);
        long subId = subCategoryId(subCategory, mainId);

        for (Map<String, String> row : table.asMaps()) {
            String name = row.get("name");
            // A plant left behind by an interrupted earlier run would block the name.
            Long leftOver = inventory.findPlant(name);
            if (leftOver != null) {
                inventory.deletePlant(leftOver);
            }
            Response created = inventory.createPlant(name, subId, row.get("price"), Integer.parseInt(row.get("quantity")));
            if (created.getStatusCode() != 201) {
                throw new IllegalStateException("Could not add the plant '" + name + "': HTTP "
                        + created.getStatusCode() + " " + created.asString());
            }
            createdPlants.add(created.jsonPath().getLong("data.id"));
        }
    }

    // ---------- checks ----------

    /** e.g. field "users.active" compared with GET /api/admin/users?status=ACTIVE */
    @Then("the dashboard {string} should equal the number of users in the user list with the status {string}")
    public void theDashboardCountShouldEqualTheUserList(String field, String status) {
        int onDashboard = summaryCount(field);
        Response list = users.list(Map.of("status", status, "size", 1));
        int inList = list.jsonPath().getInt("data.totalElements");
        Assert.assertEquals(onDashboard, inList,
                "Dashboard " + field + " does not match the user list with status " + status);
    }

    @Then("the dashboard {string} should equal {string} plus {string}")
    public void theDashboardCountShouldBeTheSum(String total, String first, String second) {
        Assert.assertEquals(summaryCount(total), summaryCount(first) + summaryCount(second),
                total + " should be " + first + " + " + second);
    }

    @Then("the dashboard {string} should have increased by {int}")
    public void theDashboardCountShouldHaveIncreasedBy(String field, int expected) {
        JsonPath before = context.get("dashboardBefore");
        int increase = summaryCount(field) - before.getInt("data." + field);
        Assert.assertEquals(increase, expected, "Unexpected change in dashboard " + field);
    }

    // ---------- cleanup ----------

    /** Removes the plants and categories this scenario created, even if it failed. */
    @After("@dashboard")
    public void cleanUp() {
        for (Long id : createdPlants) {
            inventory.deletePlant(id);
        }
        // Sub-categories were added after their main category, so delete in reverse.
        for (int i = createdCategories.size() - 1; i >= 0; i--) {
            inventory.deleteCategory(createdCategories.get(i));
        }
    }

    // ---------- helpers ----------

    /** A count from the dashboard response of this scenario, e.g. "plants.lowStock". */
    private int summaryCount(String field) {
        Integer value = context.getLastResponse().jsonPath().get("data." + field);
        Assert.assertNotNull(value, "The dashboard response has no field data." + field);
        return value;
    }

    private long mainCategoryId(String name) {
        Long id = inventory.findMainCategory(name);
        if (id == null) {
            id = created(inventory.createCategory(name, null), name);
        }
        return id;
    }

    private long subCategoryId(String name, long mainId) {
        Long id = inventory.findSubCategory(name);
        if (id == null) {
            id = created(inventory.createCategory(name, mainId), name);
        }
        return id;
    }

    private long created(Response response, String name) {
        if (response.getStatusCode() != 201) {
            throw new IllegalStateException("Could not create the category '" + name + "': HTTP "
                    + response.getStatusCode() + " " + response.asString());
        }
        long id = response.jsonPath().getLong("data.id");
        createdCategories.add(id);
        return id;
    }
}
