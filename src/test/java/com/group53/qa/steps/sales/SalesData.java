package com.group53.qa.steps.sales;

import com.group53.qa.api.InventoryApi;
import com.group53.qa.api.PayloadBuilder;
import com.group53.qa.config.ConfigReader;
import com.group53.qa.context.TestContext;
import com.group53.qa.steps.dashboard.DashboardApiSteps;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.response.Response;
import org.testng.Assert;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class SalesData {
    static final String SALES = "/api/admin/sales";
    private final TestContext context;
    private final InventoryApi inventory;
    private final DashboardApiSteps setup;
    private final Map<String, String> names = new LinkedHashMap<>();
    final List<Long> records = new ArrayList<>();
    final Map<Long, String> localDates = new HashMap<>();
    int beforeCount;

    public SalesData(TestContext context, DashboardApiSteps setup) {
        this.context = context;
        this.inventory = new InventoryApi(context.api());
        this.setup = setup;
    }

    @Given("the sales inventory contains these plants:")
    public void prepare(DataTable plants) {
        // Reuse the suite's setup and teardown without making another member's plant a cleanup target.
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        List<List<String>> data = new ArrayList<>();
        data.add(plants.row(0));
        for (Map<String, String> row : plants.asMaps()) {
            String name = row.get("name");
            String actual = inventory.findPlant(name) == null ? name : name + " " + suffix;
            names.put(name, actual);
            data.add(List.of(actual, row.get("price"), row.get("quantity")));
        }
        setup.theFollowingPlantsAreAdded("Sub" + suffix, "Main" + suffix, DataTable.create(data, plants.getTableConverter()));
        for (String name : names.keySet()) {
            context.put("plantId:" + name, id(name));
        }
    }

    long id(String plant) {
        return context.get("plantId:" + name(plant));
    }

    String name(String plant) {
        return Objects.requireNonNull(names.get(plant), "Missing sales fixture: " + plant);
    }

    String payload(long id, String quantity) {
        return PayloadBuilder.build("sale", Map.of("plantId", id, "quantity", quantity));
    }

    Response list(int page, int size) {
        Response response = context.api().asAdmin().queryParam("page", page).queryParam("size", size).get(SALES);
        Assert.assertEquals(response.statusCode(), 200, response.asString());
        return response;
    }

    List<Map<String, Object>> allSales() {
        List<Map<String, Object>> rows = new ArrayList<>();
        int page = 1;
        Response result;
        do {
            result = list(page++, 100);
            rows.addAll(result.jsonPath().getList("data.content"));
        } while (!result.jsonPath().getBoolean("data.last"));
        return rows;
    }

    static long rowId(Map<String, Object> row) {
        return ((Number) row.get("id")).longValue();
    }

    long saleFor(String plant) {
        return allSales().stream().filter(s -> ((Number) s.get("plantId")).longValue() == id(plant))
                .mapToLong(SalesData::rowId).findFirst().orElseThrow();
    }

    int stock(String plant) {
        Response result = context.api().asAdmin().get(InventoryApi.PLANTS + "/" + id(plant));
        Assert.assertEquals(result.statusCode(), 200, result.asString());
        return result.jsonPath().getInt("data.quantity");
    }

    @Then("the stock of sales plant {string} should be {int}")
    public void verifyStock(String plant, int expected) {
        Assert.assertEquals(stock(plant), expected, "Stock for " + plant);
    }

    @Given("the sales count is recorded")
    public void noteCount() {
        beforeCount = list(1, 1).jsonPath().getInt("data.totalElements");
    }

    @Then("the sales count should be unchanged")
    public void verifyCount() {
        Assert.assertEquals(list(1, 1).jsonPath().getInt("data.totalElements"), beforeCount);
    }

    private long record(String plant, boolean admin) {
        var request = admin ? context.api().asAdmin()
                : context.api().asClient(ConfigReader.get("client.username"), ConfigReader.get("client.password"));
        Response response = request.body(payload(id(plant), "1"))
                .post(admin ? SALES : "/api/client/purchases");
        Assert.assertEquals(response.statusCode(), 201, response.asString());
        long saleId = response.jsonPath().getLong("data.id");
        records.add(saleId);
        return saleId;
    }

    @Given("an Admin sale and a Client purchase exist for {string}")
    public void mixedSales(String plant) {
        noteCount();
        record(plant, true);
        record(plant, false);
    }

    @Given("{int} alternating Admin and Client sales of {string} exist")
    public void pageOfSales(int count, String plant) {
        noteCount();
        Assert.assertEquals(stock(plant), count, "Pagination fixture stock");
        for (int i = 0; i < count; i++) {
            record(plant, i % 2 == 0);
        }
    }

    @Given("the following sales exist at UTC times for {string}:")
    public void datedSales(String plant, DataTable table) throws IOException, InterruptedException {
        // The public sale operation stamps the current time. Only these new rows need backdating.
        String container = System.getProperty("sales.mysqlContainer", "qa-mysql");
        StringBuilder sql = new StringBuilder("START TRANSACTION;\n");
        DateTimeFormatter utc = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);
        for (Map<String, String> row : table.asMaps()) {
            String date = utc.format(Instant.parse(row.get("instant")));
            long sale = record(plant, true);
            sql.append("UPDATE sales SET sold_at='").append(date).append("' WHERE id=")
                    .append(sale).append(" AND plant_id=").append(id(plant)).append(";\n");
            String shown = row.get("displayed in range");
            if (!shown.equals("excluded")) localDates.put(sale, shown);
        }
        sql.append("COMMIT;\n");
        Process db = new ProcessBuilder("docker", "exec", "-i", container, "sh", "-c",
                "MYSQL_PWD=$MYSQL_PASSWORD mysql -u \"$MYSQL_USER\" \"$MYSQL_DATABASE\"")
                .redirectErrorStream(true).start();
        try (var input = db.getOutputStream()) {
            input.write(sql.toString().getBytes(StandardCharsets.UTF_8));
        }
        String diagnostic = new String(db.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Assert.assertEquals(db.waitFor(), 0, "Prepare SALE-UI-05 in " + container + ": " + diagnostic);
        var saved = new HashSet<>(allSales().stream().filter(row -> records.contains(rowId(row)))
                .map(row -> Instant.parse(row.get("soldDate").toString())).toList());
        Assert.assertEquals(saved, new HashSet<>(table.asMaps().stream()
                .map(row -> Instant.parse(row.get("instant"))).toList()), "UTC fixture timestamps");
    }

    @After("@sales")
    public void cleanUp() {
        // Include UI submissions even when an assertion failed before the new ID could be recorded.
        if (names.isEmpty()) return;
        try {
            Set<Long> owned = new HashSet<>();
            for (String plant : names.keySet()) {
                if (context.has("plantId:" + name(plant))) owned.add(id(plant));
            }
            for (var row : allSales()) {
                if (owned.contains(((Number) row.get("plantId")).longValue())) {
                    Response deleted = context.api().asAdmin().delete(SALES + "/" + rowId(row));
                    Assert.assertEquals(deleted.statusCode(), 200, deleted.asString());
                }
            }
        } finally {
            setup.cleanUp();
        }
    }
}
