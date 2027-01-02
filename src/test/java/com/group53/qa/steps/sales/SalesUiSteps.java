package com.group53.qa.steps.sales;

import com.group53.qa.api.InventoryApi;
import com.group53.qa.config.ConfigReader;
import com.group53.qa.context.TestContext;
import com.group53.qa.pages.common.ConfirmDialog;
import com.group53.qa.pages.sales.SalesInventoryPage;
import com.group53.qa.pages.sales.SalesPage;
import com.group53.qa.pages.sales.SalesPage.SaleRow;
import com.group53.qa.pages.sales.SellPlantPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class SalesUiSteps {
    private final TestContext context;
    private final SalesData data;
    private List<SaleRow> previousRows;
    private long deletedId;

    public SalesUiSteps(TestContext context, SalesData data) {
        this.context = context;
        this.data = data;
    }

    private SalesPage sales() {
        return new SalesPage(context.getDriver());
    }

    private SellPlantPage form() {
        return new SellPlantPage(context.getDriver());
    }

    private SalesInventoryPage inventory() {
        return new SalesInventoryPage(context.getDriver());
    }

    private List<Long> ids(List<SaleRow> rows) {
        return rows.stream().map(SaleRow::id).toList();
    }

    @Then("the admin login form should be visible to the sales guest")
    public void guestRedirect() {
        Assert.assertTrue(sales().loginFormVisible());
        Assert.assertEquals(sales().currentPath().split("\\?")[0], "/admin/login");
    }

    @Then("the sales columns should be {string}")
    public void checkColumns(String columns) {
        Assert.assertEquals(sales().headers(), Arrays.asList(columns.split(", ")));
        Assert.assertTrue(sales().canSell(), "Sell Plant link");
    }

    @Then("the latest {int} sales should match the recorded sales in descending order with local dates and formatted totals")
    public void firstPage(int size) {
        List<SaleRow> rows = sales().rows();
        Assert.assertEquals(rows.size(), size);
        List<Long> newest = new ArrayList<>(data.records);
        Collections.reverse(newest);
        Assert.assertEquals(ids(rows), newest.subList(0, size), "Unexpected sale order");
        var time = DateTimeFormatter.ofPattern("dd MMM uuuu, HH:mm", Locale.ENGLISH)
                .withZone(ZoneId.of("Asia/Colombo"));
        var money = NumberFormat.getNumberInstance(Locale.US);
        money.setMinimumFractionDigits(2);
        money.setMaximumFractionDigits(2);
        List<Map<String, Object>> expected = data.list(1, size).jsonPath().getList("data.content");
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.get(i);
            var record = expected.get(i);
            Assert.assertEquals(row.id(), SalesData.rowId(record));
            Assert.assertEquals(row.plant(), record.get("plantName"));
            Assert.assertEquals(row.quantity(), record.get("quantity").toString());
            Assert.assertEquals(row.date(), time.format(Instant.parse(record.get("soldDate").toString())));
            Assert.assertEquals(row.total(), money.format(new BigDecimal(record.get("totalPrice").toString())));
            Assert.assertEquals(row.customer(), record.get("customer"));
            Assert.assertEquals(row.adminBadge(), record.get("customerType").equals("ADMIN"));
            Assert.assertTrue(row.deleteButton(), "Missing Delete for sale " + row.id());
        }
    }

    @Then("the second sales page should contain the remaining {int} recorded sales")
    public void secondPage(int remaining) {
        sales().nextPage();
        List<Long> expected = new ArrayList<>(data.records.subList(0, remaining));
        Collections.reverse(expected);
        List<Long> actual = ids(sales().rows());
        Assert.assertEquals(actual.subList(0, remaining), expected);
        Assert.assertEquals(actual.size(), Math.min(remaining + data.beforeCount, 10));
    }

    @When("the admin searches sales for {string}")
    public void search(String keyword) {
        sales().search(keyword);
    }

    @Then("the matching sales should show only {string} badges")
    public void adminsOnly(String customer) {
        List<SaleRow> rows = sales().rows();
        Assert.assertTrue(ids(rows).contains(data.records.get(0)));
        for (SaleRow row : rows) {
            Assert.assertTrue(row.adminBadge(), "Admin badge missing for " + row.id());
            Assert.assertEquals(row.customer(), customer);
        }
    }

    @Then("the sales list should show {string} with no records or summary")
    public void empty(String message) {
        Assert.assertTrue(sales().rows().isEmpty());
        Assert.assertEquals(sales().emptyMessage(), message);
        Assert.assertEquals(sales().summary(), "");
    }

    @When("the admin chooses {string} from the customer types {string}")
    public void filterType(String type, String options) {
        Assert.assertEquals(sales().types(), Arrays.asList(options.split(", ")));
        sales().filterByType(type);
    }

    @Then("only client purchases with customer usernames should appear")
    public void clientsOnly() {
        List<SaleRow> rows = sales().rows();
        Assert.assertTrue(ids(rows).contains(data.records.get(1)), "Client purchase missing");
        Map<Long, String> users = data.allSales().stream().filter(r -> "CLIENT".equals(r.get("customerType")))
                .collect(Collectors.toMap(SalesData::rowId, r -> r.get("customer").toString()));
        for (var row : rows) {
            Assert.assertFalse(row.adminBadge());
            Assert.assertFalse(row.customer().isBlank());
            Assert.assertEquals(row.customer(), users.get(row.id()));
        }
        Assert.assertEquals(rows.stream().filter(row -> row.id() == data.records.get(1)).findFirst().orElseThrow().customer(),
                ConfigReader.get("client.username"));
    }

    @When("the admin filters sales from {string} to {string}")
    public void dates(String start, String end) {
        previousRows = sales().rows();
        sales().filterDates(start, end);
    }

    @Then("only the prepared sales within the inclusive local dates should appear")
    public void localDates() {
        var rows = sales().rows();
        Assert.assertEquals(new HashSet<>(ids(rows)), data.localDates.keySet());
        for (var row : rows) {
            Assert.assertEquals(row.date(), data.localDates.get(row.id()), "Incorrect Sri Lanka sale time");
        }
    }

    @Then("the Sold to error should read {string} and preserve the results")
    public void dateError(String message) {
        Assert.assertEquals(sales().dateError(), message);
        Assert.assertEquals(sales().rows(), previousRows);
        Assert.assertEquals(sales().currentPath(), "/admin/sales");
    }

    @When("the admin edits the price of {string} to {string} in the Plants form")
    public void editPrice(String plant, String price) {
        inventory().editPrice(data.id(plant), price);
        Assert.assertEquals(new BigDecimal(context.api().asAdmin().get(InventoryApi.PLANTS + "/" + data.id(plant))
                .jsonPath().getString("data.price")).compareTo(new BigDecimal(price)), 0, "New unit price");
    }

    @Then("the existing sale for {string} should still show a total of {string}")
    public void checkOldPrice(String plant, String total) {
        long id = data.saleFor(plant);
        Assert.assertEquals(sales().rows().stream().filter(r -> r.id() == id).findFirst().orElseThrow().total(), total);
    }

    @Then("the sales plant options should start with {string} and list all available plants alphabetically")
    public void options(String placeholder) {
        List<String> options = form().options();
        Assert.assertEquals(options.get(0), placeholder);
        List<String> expected = new ArrayList<>();
        int page = 1;
        boolean last;
        do {
            var result = context.api().asAdmin().queryParam("page", page++).queryParam("size", 100)
                    .get(InventoryApi.PLANTS).jsonPath();
            List<Map<String, Object>> plants = result.getList("data.content");
            for (var plant : plants) {
                int quantity = ((Number) plant.get("quantity")).intValue();
                if (quantity > 0) expected.add(plant.get("name") + " (Stock: " + quantity + ")");
            }
            last = result.getBoolean("data.last");
        } while (!last);
        expected.sort(String.CASE_INSENSITIVE_ORDER);
        Assert.assertEquals(options.subList(1, options.size()), expected);
    }

    @Then("the sale quantity should start empty")
    public void blankQuantity() {
        Assert.assertEquals(form().quantity(), "");
    }

    @When("the admin selects {string} and enters sale quantity {string}")
    public void enter(String plant, String quantity) {
        form().enter(data.id(plant), quantity);
    }

    @Then("the sale preview should read {string}")
    public void preview(String expected) {
        Assert.assertEquals(form().preview(), expected);
    }

    @When("the admin submits the sale")
    public void submit() {
        form().submit();
    }

    @When("the admin cancels the sale form")
    public void cancel() {
        form().cancel();
    }

    @Then("the newest Admin sale should show {string} with quantity {int} and total {string}")
    public void newestSale(String plant, int quantity, String total) {
        Assert.assertEquals(sales().currentPath(), "/admin/sales");
        SaleRow newest = sales().rows().get(0);
        Assert.assertEquals(newest.plant(), data.name(plant));
        Assert.assertEquals(newest.quantity(), Integer.toString(quantity));
        Assert.assertEquals(newest.total(), total);
        Assert.assertTrue(newest.adminBadge());
    }

    @Then("the sale form should show {string} and {string}")
    public void required(String plant, String quantity) {
        Assert.assertEquals(form().plantError(), plant);
        quantityError(quantity);
    }

    @Then("the sale quantity error should be {string}")
    public void quantityError(String message) {
        Assert.assertEquals(form().quantityError(), message);
    }

    @When("the admin requests deletion of the sale for {string}")
    public void requestDeletion(String plant) {
        deletedId = data.saleFor(plant);
        sales().delete(deletedId);
    }

    @Then("the sale confirmation for {string} should ask {string}")
    public void confirmation(String plant, String message) {
        ConfirmDialog dialog = new ConfirmDialog(context.getDriver()).waitUntilOpen();
        Assert.assertEquals(dialog.message(), message.replace("{plant}", data.name(plant)));
    }

    @Then("the deleted sale should disappear and {string} should show stock {int} on the Plants page")
    public void restored(String plant, int stock) {
        sales().waitForRemoval(deletedId);
        Assert.assertFalse(ids(sales().rows()).contains(deletedId));
        Assert.assertEquals(inventory().quantityOf(data.id(plant), data.name(plant)), String.valueOf(stock));
    }
}
