package com.group53.qa.steps.publiccatalog;

import com.group53.qa.api.PublicCatalogApi;
import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.Assert;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Step definitions for the Client Public catalog API (CAT-API-xx):
 * GET /api/client/public/plants, /plants/{id} and /categories.
 * The response is kept in TestContext and checked with org.testng.Assert.
 */
public class PublicCatalogApiSteps {

    private final TestContext context;
    private final PublicCatalogApi catalog;

    public PublicCatalogApiSteps(TestContext context) {
        this.context = context;
        this.catalog = new PublicCatalogApi(context.api());
    }

    // ---------- requests ----------

    /**
     * Query parameters from a two-column table. "category" takes a category
     * name ("PC Indoor" or "PC Indoor > Ferns") and is sent as its categoryId;
     * every other row is sent as written, e.g. | page | 2 |.
     */
    @When("a guest requests the plant catalog with:")
    public void aGuestRequestsThePlantCatalogWith(DataTable table) {
        Map<String, Object> query = new LinkedHashMap<>();
        for (Map.Entry<String, String> row : table.asMap().entrySet()) {
            if ("category".equals(row.getKey())) {
                Long categoryId = catalog.categoryId(row.getValue());
                Assert.assertNotNull(categoryId, "The category '" + row.getValue() + "' is not in the catalog filter");
                query.put("categoryId", categoryId);
            } else {
                query.put(row.getKey(), row.getValue());
            }
        }
        context.setLastResponse(catalog.plants(query));
    }

    @When("a request with the token {string} asks for the plant catalog")
    public void aRequestWithTheTokenAsksForThePlantCatalog(String token) {
        context.setLastResponse(catalog.plantsWithToken(token));
    }

    @When("a guest requests the details of the plant {string}")
    public void aGuestRequestsTheDetailsOfThePlant(String name) {
        Long id = catalog.plantId(name);
        Assert.assertNotNull(id, "The plant '" + name + "' is not in the catalog");
        context.setLastResponse(catalog.plant(id));
    }

    // ---------- checks: paging and order ----------

    @Then("the catalog response should be page {int} with a page size of {int}")
    public void theCatalogResponseShouldBePageWithAPageSizeOf(int page, int size) {
        JsonPath json = json();
        Assert.assertEquals(json.getInt("data.page"), page, "Unexpected page number");
        Assert.assertEquals(json.getInt("data.size"), size, "Unexpected page size");
    }

    @Then("the catalog response should be page {int} of {int} with a page size of {int} and {int} plants in total")
    public void theCatalogResponseShouldBePageOf(int page, int totalPages, int size, int total) {
        JsonPath json = json();
        Assert.assertEquals(json.getInt("data.page"), page, "Unexpected page number");
        Assert.assertEquals(json.getInt("data.totalPages"), totalPages, "Unexpected number of pages");
        Assert.assertEquals(json.getInt("data.size"), size, "Unexpected page size");
        Assert.assertEquals(json.getInt("data.totalElements"), total, "Unexpected number of plants in total");
    }

    @Then("the catalog response should be neither the first nor the last page")
    public void theCatalogResponseShouldBeNeitherTheFirstNorTheLastPage() {
        Assert.assertFalse(json().getBoolean("data.first"), "data.first should be false");
        Assert.assertFalse(json().getBoolean("data.last"), "data.last should be false");
    }

    @Then("the catalog response should list at most {int} plants sorted by name from A to Z")
    public void theCatalogResponseShouldListAtMostPlantsSortedByName(int max) {
        List<String> names = plantNames();
        Assert.assertFalse(names.isEmpty(), "The catalog response has no plants");
        Assert.assertTrue(names.size() <= max, "Expected at most " + max + " plants, got " + names.size());
        assertSortedAToZ(names, "Plant names");
    }

    @Then("the catalog response should list the plants {string} in this order")
    public void theCatalogResponseShouldListThePlants(String expected) {
        Assert.assertEquals(plantNames(), list(expected), "Unexpected plants in the catalog response");
    }

    @Then("the catalog response should not include the plant {string}")
    public void theCatalogResponseShouldNotIncludeThePlant(String name) {
        Assert.assertFalse(plantNames().contains(name), name + " should not be in the response: " + plantNames());
    }

    @Then("the catalog response should have the same number of plants as the catalog for a guest")
    public void theCatalogResponseShouldHaveTheSameNumberOfPlantsAsForAGuest() {
        int asGuest = catalog.plants(Map.of()).jsonPath().getInt("data.totalElements");
        Assert.assertEquals(json().getInt("data.totalElements"), asGuest,
                "The request with the token should see the same catalog as a guest");
    }

    // ---------- checks: categories and prices of the listed plants ----------

    @Then("every plant in the catalog response should have a category path starting with {string}")
    public void everyPlantShouldHaveACategoryPathStartingWith(String prefix) {
        List<String> paths = json().getList("data.content.categoryPath", String.class);
        Assert.assertFalse(paths.isEmpty(), "The catalog response has no plants");
        for (String path : paths) {
            Assert.assertTrue(path.startsWith(prefix), "Category path '" + path + "' should start with '" + prefix + "'");
        }
    }

    @Then("every plant in the catalog response should have the category path {string}")
    public void everyPlantShouldHaveTheCategoryPath(String expected) {
        List<String> paths = json().getList("data.content.categoryPath", String.class);
        Assert.assertFalse(paths.isEmpty(), "The catalog response has no plants");
        for (String path : paths) {
            Assert.assertEquals(path, expected, "Unexpected category path");
        }
    }

    @Then("the catalog response should list the prices {string} in this order")
    public void theCatalogResponseShouldListThePrices(String expected) {
        List<Object> prices = json().getList("data.content.price");
        List<String> expectedPrices = list(expected);
        Assert.assertEquals(prices.size(), expectedPrices.size(), "Unexpected number of prices: " + prices);
        for (int i = 0; i < expectedPrices.size(); i++) {
            assertSameAmount(prices.get(i), expectedPrices.get(i), "Price of plant " + (i + 1));
        }
    }

    /** Checks the raw JSON text, because a parsed number loses trailing zeros (12.50 -> 12.5). */
    @Then("every price in the catalog response should have two decimal places")
    public void everyPriceShouldHaveTwoDecimalPlaces() {
        Matcher price = Pattern.compile("\"price\"\\s*:\\s*([0-9.]+)").matcher(context.getLastResponse().asString());
        int found = 0;
        while (price.find()) {
            found++;
            Assert.assertTrue(price.group(1).matches("\\d+\\.\\d{2}"),
                    "Price " + price.group(1) + " is not written with two decimal places");
        }
        Assert.assertTrue(found > 0, "The response has no prices");
    }

    // ---------- checks: one plant ----------

    @Then("the plant {string} should have the stock status {string}, label {string}, available quantity {string} and can buy {string}")
    public void thePlantShouldHaveTheStockStatus(String name, String status, String label, String available, String canBuy) {
        Map<String, Object> plant = plantInResponse(name);
        Assert.assertEquals(String.valueOf(plant.get("stockStatus")), status, name + ": stockStatus");
        Assert.assertEquals(String.valueOf(plant.get("stockLabel")), label, name + ": stockLabel");
        Assert.assertEquals(String.valueOf(plant.get("availableQuantity")), available, name + ": availableQuantity");
        Assert.assertEquals(String.valueOf(plant.get("canBuy")), canBuy, name + ": canBuy");
    }

    /** Two-column table of field and expected value; price is compared as an amount. */
    @Then("the plant details should be:")
    public void thePlantDetailsShouldBe(DataTable table) {
        JsonPath json = json();
        for (Map.Entry<String, String> field : table.asMap().entrySet()) {
            Object actual = json.get("data." + field.getKey());
            if ("price".equals(field.getKey())) {
                assertSameAmount(actual, field.getValue(), "price");
            } else {
                Assert.assertEquals(String.valueOf(actual), field.getValue(), "Unexpected " + field.getKey());
            }
        }
    }

    // ---------- checks: errors ----------

    @Then("the response should report a failure with the message {string}")
    public void theResponseShouldReportAFailureWithTheMessage(String message) {
        JsonPath json = json();
        Assert.assertFalse(json.getBoolean("success"), "success should be false");
        Assert.assertEquals(json.getString("message"), message, "Unexpected message in the response");
    }

    // ---------- checks: catalog filter categories ----------

    @Then("the catalog categories should be sorted by name from A to Z")
    public void theCatalogCategoriesShouldBeSortedByName() {
        List<String> names = json().getList("data.name", String.class);
        Assert.assertFalse(names.isEmpty(), "The response has no categories");
        assertSortedAToZ(names, "Main categories");
    }

    @Then("the main category {string} should have the sub-categories {string}")
    public void theMainCategoryShouldHaveTheSubCategories(String main, String expected) {
        Assert.assertEquals(subCategoriesOf(main), list(expected), "Unexpected sub-categories of " + main);
    }

    @Then("the main category {string} should not have the sub-categories {string}")
    public void theMainCategoryShouldNotHaveTheSubCategories(String main, String unexpected) {
        List<String> subs = subCategoriesOf(main);
        for (String name : list(unexpected)) {
            Assert.assertFalse(subs.contains(name), name + " should not be listed under " + main + ": " + subs);
        }
    }

    // ---------- helpers ----------

    private JsonPath json() {
        return context.getLastResponse().jsonPath();
    }

    private List<String> plantNames() {
        List<String> names = json().getList("data.content.name", String.class);
        Assert.assertNotNull(names, "The response has no plant list: " + context.getLastResponse().asString());
        return names;
    }

    private Map<String, Object> plantInResponse(String name) {
        List<Map<String, Object>> plants = json().getList("data.content");
        Assert.assertNotNull(plants, "The response has no plant list: " + context.getLastResponse().asString());
        for (Map<String, Object> plant : plants) {
            if (name.equals(plant.get("name"))) {
                return plant;
            }
        }
        throw new AssertionError("The plant '" + name + "' is not in the response");
    }

    private List<String> subCategoriesOf(String main) {
        List<Map<String, Object>> mains = json().getList("data");
        for (Map<String, Object> category : mains) {
            if (main.equals(category.get("name"))) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> subs = (List<Map<String, Object>>) category.get("subCategories");
                List<String> names = new ArrayList<>();
                for (Map<String, Object> sub : subs) {
                    names.add(String.valueOf(sub.get("name")));
                }
                return names;
            }
        }
        throw new AssertionError("The main category '" + main + "' is not in the response");
    }

    private static void assertSameAmount(Object actual, String expected, String what) {
        Assert.assertNotNull(actual, what + " is missing");
        Assert.assertEquals(new BigDecimal(String.valueOf(actual)).compareTo(new BigDecimal(expected)), 0,
                what + ": expected " + expected + " but was " + actual);
    }

    private static void assertSortedAToZ(List<String> names, String what) {
        for (int i = 1; i < names.size(); i++) {
            Assert.assertTrue(String.CASE_INSENSITIVE_ORDER.compare(names.get(i - 1), names.get(i)) <= 0,
                    what + " are not sorted from A to Z: '" + names.get(i - 1) + "' comes before '" + names.get(i) + "'");
        }
    }

    /** "A, B, C" -> [A, B, C] */
    private static List<String> list(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
