package com.group53.qa.steps.plants;

import com.group53.qa.api.InventoryApi;
import com.group53.qa.api.PayloadBuilder;
import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.restassured.response.Response;
import org.testng.Assert;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-scenario fixture setup and automatic cleanup for Admin Plant Management (@plant-management).
 * Resolves all category, plant, and sale IDs dynamically via the Admin API and cleans up in
 * dependency order (sales -> plants -> sub-categories -> main categories) after each scenario.
 */
public class PlantData {

    public static final String SALES_PATH = "/api/admin/sales";

    private final TestContext context;
    private final InventoryApi inventory;

    private final Map<String, Long> mainCategories = new LinkedHashMap<>();
    private final Map<String, Long> subCategories = new LinkedHashMap<>();
    private final Map<String, Long> plants = new LinkedHashMap<>();

    private final List<Long> createdMainCategoryIds = new ArrayList<>();
    private final List<Long> createdSubCategoryIds = new ArrayList<>();
    private final Set<Long> createdPlantIds = new LinkedHashSet<>();
    private final Set<String> trackedPlantNames = new LinkedHashSet<>();
    private final Set<Long> createdSaleIds = new LinkedHashSet<>();

    public PlantData(TestContext context) {
        this.context = context;
        this.inventory = new InventoryApi(context.api());
    }

    public InventoryApi inventory() {
        return inventory;
    }

    // ---------- Shared Given preconditions ----------

    @Given("the main plant category {string} exists")
    public void ensureMainCategoryStep(String mainCategoryName) {
        ensureMainCategory(mainCategoryName);
    }

    @Given("the plant category {string} has the sub-category {string}")
    public void ensureSubCategoryStep(String mainCategoryName, String subCategoryName) {
        ensureSubCategory(subCategoryName, mainCategoryName);
    }

    @Given("no plant named {string} exists in the inventory")
    public void ensureNoPlantNamed(String plantName) {
        removePlantIfPresent(plantName);
        trackPlantName(plantName);
    }

    @Given("category ID {long} does not exist")
    public void verifyCategoryIdDoesNotExist(long categoryId) {
        List<Map<String, Object>> mains = context.api().asAdmin().get(InventoryApi.MAIN_CATEGORIES).jsonPath().getList("data");
        List<Map<String, Object>> subs = context.api().asAdmin().get(InventoryApi.SUB_CATEGORIES).jsonPath().getList("data");
        boolean existsInMain = mains != null && mains.stream().anyMatch(c -> ((Number) c.get("id")).longValue() == categoryId);
        boolean existsInSub = subs != null && subs.stream().anyMatch(c -> ((Number) c.get("id")).longValue() == categoryId);
        Assert.assertFalse(existsInMain || existsInSub, "Expected category ID " + categoryId + " not to exist");
    }

    @Given("the following plants exist under sub-category {string} of {string}:")
    public void createPlantsUnderSubCategory(String subCategoryName, String mainCategoryName, DataTable table) {
        long subId = ensureSubCategory(subCategoryName, mainCategoryName);
        for (Map<String, String> row : table.asMaps()) {
            String name = row.get("name").trim();
            String price = row.get("price").trim();
            int quantity = Integer.parseInt(row.get("quantity").trim());
            createSeededPlant(name, subId, price, quantity);
        }
    }

    @Given("an admin sale of {int} unit of plant {string} has been recorded")
    public void recordAdminSaleForPlant(int quantity, String plantName) {
        long plantId = plantIdOf(plantName);
        String body = PayloadBuilder.build("sale", Map.of("plantId", plantId, "quantity", quantity));
        Response response = context.api().asAdmin().body(body).post(SALES_PATH);
        Assert.assertEquals(response.getStatusCode(), 201,
                "Failed to record prerequisite sale for '" + plantName + "': " + response.asString());
        long saleId = response.jsonPath().getLong("data.id");
        createdSaleIds.add(saleId);
    }

    // ---------- Programmatic helpers ----------

    public long ensureMainCategory(String mainName) {
        String key = mainName.trim();
        if (mainCategories.containsKey(key)) {
            return mainCategories.get(key);
        }
        Response listResp = context.api().asAdmin().get(InventoryApi.MAIN_CATEGORIES);
        Assert.assertEquals(listResp.getStatusCode(), 200, "Could not list main categories: " + listResp.asString());
        List<Map<String, Object>> existing = listResp.jsonPath().getList("data");
        if (existing != null) {
            for (Map<String, Object> item : existing) {
                if (key.equalsIgnoreCase(String.valueOf(item.get("name")))) {
                    long id = ((Number) item.get("id")).longValue();
                    mainCategories.put(key, id);
                    context.put("mainCategoryId:" + key, id);
                    return id;
                }
            }
        }
        Response created = inventory.createCategory(key, null);
        Assert.assertEquals(created.getStatusCode(), 201,
                "Could not create main category '" + key + "': " + created.asString());
        long id = created.jsonPath().getLong("data.id");
        createdMainCategoryIds.add(id);
        mainCategories.put(key, id);
        context.put("mainCategoryId:" + key, id);
        return id;
    }

    public long ensureSubCategory(String subName, String mainName) {
        long mainId = ensureMainCategory(mainName);
        String key = subName.trim();
        Response listResp = context.api().asAdmin().get(InventoryApi.SUB_CATEGORIES);
        Assert.assertEquals(listResp.getStatusCode(), 200, "Could not list sub-categories: " + listResp.asString());
        List<Map<String, Object>> existing = listResp.jsonPath().getList("data");
        if (existing != null) {
            for (Map<String, Object> item : existing) {
                long parentId = ((Number) item.get("parentId")).longValue();
                if (parentId == mainId && key.equalsIgnoreCase(String.valueOf(item.get("name")))) {
                    long id = ((Number) item.get("id")).longValue();
                    subCategories.put(key, id);
                    context.put("subCategoryId:" + key, id);
                    return id;
                }
            }
        }
        Response created = inventory.createCategory(key, mainId);
        Assert.assertEquals(created.getStatusCode(), 201,
                "Could not create sub-category '" + key + "' under '" + mainName + "': " + created.asString());
        long id = created.jsonPath().getLong("data.id");
        createdSubCategoryIds.add(id);
        subCategories.put(key, id);
        context.put("subCategoryId:" + key, id);
        return id;
    }

    public long createSeededPlant(String name, long subCategoryId, String price, int quantity) {
        removePlantIfPresent(name);
        Response created = inventory.createPlant(name, subCategoryId, price, quantity);
        Assert.assertEquals(created.getStatusCode(), 201,
                "Could not create prerequisite plant '" + name + "': " + created.asString());
        long id = created.jsonPath().getLong("data.id");
        registerCreatedPlant(name, id);
        return id;
    }

    public void registerCreatedPlant(String name, long id) {
        String trimmed = name.trim();
        plants.put(trimmed, id);
        createdPlantIds.add(id);
        trackedPlantNames.add(trimmed);
        context.put("plantId:" + trimmed, id);
    }

    public void trackPlantName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            trackedPlantNames.add(name.trim());
        }
    }

    public long mainCategoryIdOf(String mainName) {
        Long id = mainCategories.get(mainName.trim());
        if (id == null) {
            throw new IllegalStateException("Main category '" + mainName + "' was not set up in this scenario.");
        }
        return id;
    }

    public long subCategoryIdOf(String subName) {
        Long id = subCategories.get(subName.trim());
        if (id == null) {
            throw new IllegalStateException("Sub-category '" + subName + "' was not set up in this scenario.");
        }
        return id;
    }

    public long plantIdOf(String plantName) {
        Long id = plants.get(plantName.trim());
        if (id == null) {
            throw new IllegalStateException("Plant '" + plantName + "' was not set up in this scenario.");
        }
        return id;
    }

    public int totalPlantsInDatabase() {
        Response resp = context.api().asAdmin().queryParam("page", 1).queryParam("size", 1).get(InventoryApi.PLANTS);
        Assert.assertEquals(resp.getStatusCode(), 200, "Could not query total plants: " + resp.asString());
        return resp.jsonPath().getInt("data.totalElements");
    }

    public Long findPlantIdCaseInsensitive(String targetName) {
        String trimmed = targetName.trim();
        int page = 1;
        while (true) {
            Response resp = context.api().asAdmin()
                    .queryParam("search", trimmed)
                    .queryParam("page", page)
                    .queryParam("size", 100)
                    .get(InventoryApi.PLANTS);
            if (resp.getStatusCode() != 200) {
                return null;
            }
            List<Map<String, Object>> items = resp.jsonPath().getList("data.content");
            if (items != null) {
                for (Map<String, Object> item : items) {
                    if (trimmed.equalsIgnoreCase(String.valueOf(item.get("name")))) {
                        return ((Number) item.get("id")).longValue();
                    }
                }
            }
            Boolean last = resp.jsonPath().get("data.last");
            if (last == null || last) {
                return null;
            }
            page++;
        }
    }

    public void removePlantIfPresent(String plantName) {
        Long existingId = findPlantIdCaseInsensitive(plantName);
        if (existingId != null) {
            deleteSalesForPlants(Set.of(existingId));
            inventory.deletePlant(existingId);
        }
    }

    private void deleteSalesForPlants(Set<Long> plantIds) {
        if (plantIds.isEmpty()) {
            return;
        }
        List<Long> saleIdsToRemove = new ArrayList<>();
        int page = 1;
        while (true) {
            Response resp = context.api().asAdmin()
                    .queryParam("page", page)
                    .queryParam("size", 100)
                    .get(SALES_PATH);
            if (resp.getStatusCode() != 200) {
                break;
            }
            List<Map<String, Object>> content = resp.jsonPath().getList("data.content");
            if (content != null) {
                for (Map<String, Object> sale : content) {
                    long salePlantId = ((Number) sale.get("plantId")).longValue();
                    if (plantIds.contains(salePlantId)) {
                        saleIdsToRemove.add(((Number) sale.get("id")).longValue());
                    }
                }
            }
            Boolean last = resp.jsonPath().get("data.last");
            if (last == null || last) {
                break;
            }
            page++;
        }
        for (Long saleId : saleIdsToRemove) {
            context.api().asAdmin().delete(SALES_PATH + "/" + saleId);
        }
    }

    @After("@plant-management")
    public void cleanUp() {
        Set<Long> plantsToDelete = new LinkedHashSet<>(createdPlantIds);
        for (String name : trackedPlantNames) {
            Long foundId = findPlantIdCaseInsensitive(name);
            if (foundId != null) {
                plantsToDelete.add(foundId);
            }
        }

        for (Long saleId : createdSaleIds) {
            context.api().asAdmin().delete(SALES_PATH + "/" + saleId);
        }
        deleteSalesForPlants(plantsToDelete);

        for (Long plantId : plantsToDelete) {
            inventory.deletePlant(plantId);
        }

        for (int i = createdSubCategoryIds.size() - 1; i >= 0; i--) {
            inventory.deleteCategory(createdSubCategoryIds.get(i));
        }
        for (int i = createdMainCategoryIds.size() - 1; i >= 0; i--) {
            inventory.deleteCategory(createdMainCategoryIds.get(i));
        }
    }
}
