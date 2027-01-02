package com.group53.qa.steps.plants;

import com.group53.qa.api.InventoryApi;
import com.group53.qa.api.PayloadBuilder;
import com.group53.qa.context.TestContext;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.path.json.JsonPath;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.response.Response;
import org.testng.Assert;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Step definitions for Admin Plant Management API scenarios (@PLANT-API-01 .. @PLANT-API-15).
 * All assertions use org.testng.Assert against the Response stored in TestContext.
 */
public class PlantApiSteps {

    private final TestContext context;
    private final PlantData data;

    public PlantApiSteps(TestContext context, PlantData data) {
        this.context = context;
        this.data = data;
    }

    // ---------- Actions (When) ----------

    @When("the admin creates a plant named {string} under sub-category {string} with price {string} and quantity {string}")
    public void createPlantUnderSubCategory(String name, String subCategoryName, String price, String quantity) {
        long subId = data.subCategoryIdOf(subCategoryName);
        data.trackPlantName(name);
        sendCreatePlant(name, subId, price, quantity);
    }

    @When("the admin creates a plant named {string} using main category {string} with price {string} and quantity {string}")
    public void createPlantUsingMainCategory(String name, String mainCategoryName, String price, String quantity) {
        long mainId = data.mainCategoryIdOf(mainCategoryName);
        data.trackPlantName(name);
        sendCreatePlant(name, mainId, price, quantity);
    }

    @When("the admin creates a plant named {string} with raw category ID {long}, price {string} and quantity {string}")
    public void createPlantWithRawCategoryId(String name, long categoryId, String price, String quantity) {
        data.trackPlantName(name);
        sendCreatePlant(name, categoryId, price, quantity);
    }

    @When("the admin sends an empty JSON body to create a plant")
    public void createPlantWithEmptyBody() {
        String body = PayloadBuilder.build("plants/empty", Map.of());
        context.setLastResponse(context.api().asAdmin().body(body).post(InventoryApi.PLANTS));
    }

    @When("the admin requests the plant list filtered by main category {string} with page {int}, size {int}, sortBy {string} and sortDir {string}")
    public void listPlantsFilteredByMainCategory(String mainCategoryName, int page, int size, String sortBy, String sortDir) {
        long mainId = data.mainCategoryIdOf(mainCategoryName);
        Response response = context.api().asAdmin()
                .queryParam("categoryId", mainId)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sortBy", sortBy)
                .queryParam("sortDir", sortDir)
                .get(InventoryApi.PLANTS);
        context.setLastResponse(response);
    }

    @When("the admin updates plant {string} to name {string} under sub-category {string} with price {string} and quantity {string}")
    public void updateExistingPlant(String originalName, String newName, String subCategoryName, String price, String quantity) {
        long plantId = data.plantIdOf(originalName);
        long subId = data.subCategoryIdOf(subCategoryName);
        data.removePlantIfPresent(newName);
        data.trackPlantName(newName);
        context.put("updatedTargetPlantId", plantId);

        String body = PayloadBuilder.build("plants/update_plant", Map.of(
                "name", newName,
                "categoryId", subId,
                "price", price,
                "quantity", quantity));
        Response response = context.api().asAdmin().body(body).put(InventoryApi.PLANTS + "/" + plantId);
        context.setLastResponse(response);
    }

    @When("the admin sends a DELETE request for plant {string}")
    public void deleteExistingPlant(String plantName) {
        long plantId = data.plantIdOf(plantName);
        context.put("deleteTargetPlantId", plantId);
        context.setLastResponse(context.api().asAdmin().delete(InventoryApi.PLANTS + "/" + plantId));
    }

    // ---------- Validations (Then) ----------

    @Then("the plant API response success flag should be {word}")
    public void verifySuccessFlag(String expectedBoolean) {
        Response response = context.getLastResponse();
        Boolean actual = response.jsonPath().get("success");
        Assert.assertEquals(actual, Boolean.valueOf(expectedBoolean),
                "Unexpected 'success' flag in response: " + response.asString());
    }

    @Then("the plant response data should match name {string} under sub-category {string} with two-decimal price {string}, quantity {int} and lowStock {word}")
    public void verifyCreatedPlantData(String expectedName, String expectedSubCategory, String expectedTwoDecimalPrice,
                                       int expectedQuantity, String expectedLowStock) {
        Response response = context.getLastResponse();
        String rawBody = response.asString();
        JsonPath decimalJson = JsonPath.from(rawBody)
                .using(new JsonPathConfig(JsonPathConfig.NumberReturnType.BIG_DECIMAL));

        long expectedCategoryId = data.subCategoryIdOf(expectedSubCategory);
        Assert.assertTrue(decimalJson.getLong("data.id") > 0, "Expected positive plant ID in response");
        Assert.assertEquals(decimalJson.getString("data.name"), expectedName, "Unexpected plant name");
        Assert.assertEquals(decimalJson.getLong("data.categoryId"), expectedCategoryId, "Unexpected categoryId");
        Assert.assertEquals(decimalJson.getString("data.categoryName"), expectedSubCategory, "Unexpected categoryName");

        BigDecimal actualPrice = decimalJson.getObject("data.price", BigDecimal.class);
        Assert.assertNotNull(actualPrice, "data.price was null");
        Assert.assertEquals(actualPrice.compareTo(new BigDecimal(expectedTwoDecimalPrice)), 0, "Unexpected price numeric value");
        Assert.assertEquals(actualPrice.toPlainString(), expectedTwoDecimalPrice,
                "Expected data.price formatted to 2 decimal places in JSON: " + rawBody);
        Pattern wirePricePattern = Pattern.compile("\"price\"\\s*:\\s*" + Pattern.quote(expectedTwoDecimalPrice) + "(?![0-9])");
        Assert.assertTrue(wirePricePattern.matcher(rawBody).find(),
                "Raw JSON did not format data.price with two decimals (" + expectedTwoDecimalPrice + "): " + rawBody);

        Assert.assertEquals(decimalJson.getInt("data.quantity"), expectedQuantity, "Unexpected quantity");
        Assert.assertEquals(decimalJson.getBoolean("data.lowStock"), Boolean.parseBoolean(expectedLowStock), "Unexpected lowStock flag");
    }

    @Then("the plant error map should contain only {int} error for field {string} with message {string}")
    public void verifySingleFieldErrorOnly(int expectedErrorCount, String field, String expectedMessage) {
        Response response = context.getLastResponse();
        Map<String, Object> errors = response.jsonPath().getMap("errors");
        Assert.assertNotNull(errors, "Expected 'errors' map in response: " + response.asString());
        Assert.assertEquals(errors.size(), expectedErrorCount,
                "Unexpected number of field errors in response: " + response.asString());
        Assert.assertEquals(errors.get(field), expectedMessage,
                "Unexpected error message for field '" + field + "': " + response.asString());
    }

    @Then("the filtered plant list should contain {string} with price {string} before {string} with price {string} and exclude {string}")
    public void verifyFilteredPlantListOrderAndExclusion(String firstPlant, String firstPrice,
                                                         String secondPlant, String secondPrice,
                                                         String excludedPlant) {
        Response response = context.getLastResponse();
        JsonPath json = JsonPath.from(response.asString())
                .using(new JsonPathConfig(JsonPathConfig.NumberReturnType.BIG_DECIMAL));
        List<Map<String, Object>> content = json.getList("data.content");
        Assert.assertNotNull(content, "data.content should not be null");
        Assert.assertFalse(content.isEmpty(), "data.content should not be empty");

        List<String> names = new ArrayList<>();
        Map<String, BigDecimal> pricesByName = new java.util.HashMap<>();
        for (Map<String, Object> item : content) {
            String name = String.valueOf(item.get("name"));
            names.add(name);
            pricesByName.put(name, new BigDecimal(String.valueOf(item.get("price"))));
        }

        Assert.assertTrue(names.contains(firstPlant), "Expected '" + firstPlant + "' in filtered results: " + names);
        Assert.assertTrue(names.contains(secondPlant), "Expected '" + secondPlant + "' in filtered results: " + names);
        Assert.assertFalse(names.contains(excludedPlant), "Expected '" + excludedPlant + "' to be excluded: " + names);

        int firstIdx = names.indexOf(firstPlant);
        int secondIdx = names.indexOf(secondPlant);
        Assert.assertTrue(firstIdx < secondIdx,
                "Expected '" + firstPlant + "' before '" + secondPlant + "' when sorted by price desc, but order was: " + names);
        Assert.assertEquals(pricesByName.get(firstPlant).compareTo(new BigDecimal(firstPrice)), 0,
                "Unexpected price for " + firstPlant);
        Assert.assertEquals(pricesByName.get(secondPlant).compareTo(new BigDecimal(secondPrice)), 0,
                "Unexpected price for " + secondPlant);
    }

    @Then("the in-stock plant options should include {string} and {string} in ascending alphabetical order and exclude {string}")
    public void verifyInStockPlantsDropdownResponse(String firstLabel, String secondLabel, String excludedPlantName) {
        Response response = context.getLastResponse();
        List<Map<String, Object>> options = response.jsonPath().getList("data");
        Assert.assertNotNull(options, "data list should not be null");
        Assert.assertFalse(options.isEmpty(), "Expected in-stock plant options in data");

        List<String> names = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (Map<String, Object> opt : options) {
            String name = String.valueOf(opt.get("name"));
            String label = String.valueOf(opt.get("label"));
            int qty = ((Number) opt.get("quantity")).intValue();
            Assert.assertTrue(qty > 0, "Zero-stock plant appeared in /in-stock: " + opt);
            names.add(name);
            labels.add(label);
        }

        List<String> sortedNames = new ArrayList<>(names);
        sortedNames.sort(String.CASE_INSENSITIVE_ORDER);
        Assert.assertEquals(names, sortedNames, "In-stock plants are not sorted in ascending alphabetical order by name");

        Assert.assertTrue(labels.contains(firstLabel), "Missing expected option '" + firstLabel + "' in " + labels);
        Assert.assertTrue(labels.contains(secondLabel), "Missing expected option '" + secondLabel + "' in " + labels);
        Assert.assertTrue(labels.indexOf(firstLabel) < labels.indexOf(secondLabel),
                "Expected '" + firstLabel + "' before '" + secondLabel + "' in " + labels);
        Assert.assertFalse(names.contains(excludedPlantName),
                "Zero-stock plant '" + excludedPlantName + "' should be excluded from in-stock options: " + labels);
    }

    @Then("the updated plant response should keep the same plant ID and have name {string}, sub-category {string}, price {string}, quantity {int} and lowStock {word}")
    public void verifyUpdatedPlantResponse(String expectedName, String expectedSubCategory,
                                           String expectedPrice, int expectedQuantity, String expectedLowStock) {
        Response response = context.getLastResponse();
        JsonPath json = JsonPath.from(response.asString())
                .using(new JsonPathConfig(JsonPathConfig.NumberReturnType.BIG_DECIMAL));

        long expectedId = context.get("updatedTargetPlantId");
        long expectedSubId = data.subCategoryIdOf(expectedSubCategory);

        Assert.assertEquals(json.getLong("data.id"), expectedId, "Plant ID changed on update");
        Assert.assertEquals(json.getString("data.name"), expectedName, "Unexpected updated plant name");
        Assert.assertEquals(json.getLong("data.categoryId"), expectedSubId, "Unexpected updated categoryId");
        BigDecimal actualPrice = json.getObject("data.price", BigDecimal.class);
        Assert.assertEquals(actualPrice.compareTo(new BigDecimal(expectedPrice)), 0, "Unexpected updated price");
        Assert.assertEquals(json.getInt("data.quantity"), expectedQuantity, "Unexpected updated quantity");
        Assert.assertEquals(json.getBoolean("data.lowStock"), Boolean.parseBoolean(expectedLowStock), "Unexpected lowStock value");
    }

    @Then("the plant {string} should still exist when fetched through the API")
    public void verifyPlantStillExists(String expectedName) {
        long plantId = context.get("deleteTargetPlantId");
        Response getResp = context.api().asAdmin().get(InventoryApi.PLANTS + "/" + plantId);
        Assert.assertEquals(getResp.getStatusCode(), 200,
                "Expected plant ID " + plantId + " to still exist after rejected delete: " + getResp.asString());
        Assert.assertEquals(getResp.jsonPath().getString("data.name"), expectedName,
                "Fetched plant name mismatch after rejected delete");
    }

    private void sendCreatePlant(String name, long categoryId, String price, String quantity) {
        String body = PayloadBuilder.build("create_plant", Map.of(
                "name", name,
                "categoryId", categoryId,
                "price", price,
                "quantity", quantity));
        Response response = context.api().asAdmin().body(body).post(InventoryApi.PLANTS);
        context.setLastResponse(response);
        if (response.getStatusCode() == 201) {
            Long id = response.jsonPath().getLong("data.id");
            data.registerCreatedPlant(name, id);
        }
    }
}
