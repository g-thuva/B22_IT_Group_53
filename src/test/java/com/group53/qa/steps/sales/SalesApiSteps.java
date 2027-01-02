package com.group53.qa.steps.sales;

import com.group53.qa.api.PayloadBuilder;
import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static com.group53.qa.steps.sales.SalesData.SALES;
import static com.group53.qa.steps.sales.SalesData.rowId;

public class SalesApiSteps {
    private final TestContext context;
    private final SalesData data;
    private long deleteId;

    public SalesApiSteps(TestContext context, SalesData data) {
        this.context = context;
        this.data = data;
    }

    @When("the admin records a sale of {string} units of {string}")
    public void sell(String quantity, String plant) {
        post(data.payload(data.id(plant), quantity));
    }

    @When("the admin submits an empty sale request")
    public void emptySale() {
        post(PayloadBuilder.build("sales/empty", Map.of()));
    }

    @When("the admin submits a sale with plant ID {word} and quantity {int}")
    public void invalidPlant(String plantId, int quantity) {
        String template = plantId.matches("[0-9]+") ? "sale" : "sales/text_plant_id";
        post(PayloadBuilder.build(template, Map.of("plantId", plantId, "quantity", quantity)));
    }

    private void post(String body) {
        context.setLastResponse(context.api().asAdmin().body(body).post(SALES));
    }

    @Given("sale ID {long} does not exist in the sales list")
    public void absent(long id) {
        Assert.assertTrue(data.allSales().stream().noneMatch(row -> rowId(row) == id), "Existing sale ID " + id);
        deleteId = id;
    }

    @When("the admin deletes the recorded sale of {string} through the API")
    public void deleteSale(String plant) {
        deleteId = data.saleFor(plant);
        deleteMissing();
    }

    @When("the admin deletes the missing sale through the API")
    public void deleteMissing() {
        context.setLastResponse(context.api().asAdmin().delete(SALES + "/" + deleteId));
    }

    @Then("the sale should be absent from the sales API")
    public void deleted() {
        absent(deleteId);
    }

    @Then("the sales response success flag should be {word}")
    public void success(String expected) {
        Assert.assertEquals(context.getLastResponse().jsonPath().get("success"), Boolean.valueOf(expected), "success");
    }

    @Then("the created sale should contain the following values:")
    public void createdSale(DataTable table) {
        var json = context.getLastResponse().jsonPath();
        var row = table.asMaps().get(0);
        Assert.assertEquals(json.getLong("data.plantId"), data.id(row.get("plant")));
        Assert.assertEquals(json.getString("data.plantName"), data.name(row.get("plant")));
        Assert.assertEquals(json.getInt("data.quantity"), Integer.parseInt(row.get("quantity")));
        for (String field : List.of("unitPrice", "totalPrice")) {
            Assert.assertEquals(new BigDecimal(json.getString("data." + field)).compareTo(new BigDecimal(row.get(field))), 0, field);
        }
        Assert.assertEquals(json.getString("data.customer"), row.get("customer"));
        Assert.assertEquals(json.getString("data.customerType"), row.get("customerType"));
    }

    @Then("the default sales page should be page {int} of size {int} with {int} sales added in newest first order")
    public void defaultList(int page, int size, int count) {
        var json = context.getLastResponse().jsonPath();
        Assert.assertEquals(json.getInt("data.page"), page);
        Assert.assertEquals(json.getInt("data.size"), size);
        Assert.assertEquals(json.getInt("data.totalElements"), data.beforeCount + count);
        List<Long> ids = json.getList("data.content.id", Long.class);
        Assert.assertEquals(ids.size(), Math.min(size, data.beforeCount + count));
        Assert.assertEquals(ids.subList(0, count), List.of(data.records.get(1), data.records.get(0)));
        List<String> dates = json.getList("data.content.soldDate", String.class);
        for (int i = 1; i < dates.size(); i++) {
            Assert.assertFalse(Instant.parse(dates.get(i)).isAfter(Instant.parse(dates.get(i - 1))));
        }
    }

    @Then("the sales page should contain only {string} sales by {string} including the prepared sale")
    public void filteredSales(String type, String customer) {
        List<Map<String, Object>> rows = context.getLastResponse().jsonPath().getList("data.content");
        Assert.assertTrue(rows.stream().anyMatch(row -> rowId(row) == data.records.get(0)), "Admin sale missing");
        for (var row : rows) {
            Assert.assertEquals(row.get("customerType"), type);
            Assert.assertEquals(row.get("customer"), customer);
        }
    }
}
