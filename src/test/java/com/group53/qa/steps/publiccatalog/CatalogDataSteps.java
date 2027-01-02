package com.group53.qa.steps.publiccatalog;

import com.group53.qa.api.InventoryApi;
import com.group53.qa.api.PayloadBuilder;
import com.group53.qa.context.TestContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Test data for the Public Catalog module (CAT-API-xx and CAT-UI-xx), used by
 * both the API and the UI feature.
 *
 * The database is shared by the whole group, so the module uses its own
 * categories and plants (created through the Admin API) and removes them
 * again after every scenario, even when the scenario failed.
 */
public class CatalogDataSteps {

    private final TestContext context;
    private final InventoryApi inventory;

    /** What this scenario created, removed again after it (see cleanUp). */
    private final List<Long> createdPlants = new ArrayList<>();
    private final List<Long> createdCategories = new ArrayList<>();

    public CatalogDataSteps(TestContext context) {
        this.context = context;
        this.inventory = new InventoryApi(context.api());
    }

    /**
     * Creates each plant in its category, written as "Main > Sub".
     * The main category and the sub-category are created first if they do not exist yet.
     *   | name         | category               | price | quantity |
     *   | PC Aloe Vera | PC Indoor > Succulents | 12.50 | 10       |
     */
    @Given("the following catalog plants exist:")
    public void theFollowingCatalogPlantsExist(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String[] category = row.get("category").split(">");
            if (category.length != 2) {
                throw new IllegalArgumentException("Write the category as \"Main > Sub\", not '" + row.get("category") + "'");
            }
            long mainId = mainCategoryId(category[0].trim());
            long subId = subCategoryId(category[1].trim(), mainId);
            addPlant(row.get("name"), subId, row.get("price"), Integer.parseInt(row.get("quantity")));
        }
    }

    /** Removes the plants and categories this scenario created, even if it failed. */
    @After("@public-catalog")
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

    private long mainCategoryId(String name) {
        Long existing = inventory.findMainCategory(name);
        if (existing != null) {
            return existing;
        }
        return createCategory(name, null);
    }

    /** The sub-category with this name under this main category (names are only unique within a parent). */
    private long subCategoryId(String name, long mainId) {
        List<Map<String, Object>> subs = context.api().asAdmin().get(InventoryApi.SUB_CATEGORIES)
                .jsonPath().getList("data");
        if (subs != null) {
            for (Map<String, Object> sub : subs) {
                Object parentId = sub.get("parentId");
                if (name.equals(sub.get("name")) && parentId != null && ((Number) parentId).longValue() == mainId) {
                    return ((Number) sub.get("id")).longValue();
                }
            }
        }
        return createCategory(name, mainId);
    }

    private long createCategory(String name, Long parentId) {
        Response created = inventory.createCategory(name, parentId);
        if (created.getStatusCode() != 201) {
            throw new IllegalStateException("Could not add the category '" + name + "': HTTP "
                    + created.getStatusCode() + " " + created.asString());
        }
        long id = created.jsonPath().getLong("data.id");
        createdCategories.add(id);
        return id;
    }

    private void addPlant(String name, long categoryId, String price, int quantity) {
        // A plant left behind by an interrupted earlier run would block the name.
        Long leftOver = inventory.findPlant(name);
        if (leftOver != null && inventory.deletePlant(leftOver).getStatusCode() != 200) {
            // It cannot be deleted (it has sales records): reset it to the values of this test instead.
            String body = PayloadBuilder.build("create_plant", Map.of(
                    "name", name, "categoryId", categoryId, "price", price, "quantity", quantity));
            Response updated = context.api().asAdmin().body(body).put(InventoryApi.PLANTS + "/" + leftOver);
            if (updated.getStatusCode() != 200) {
                throw new IllegalStateException("Could not reset the plant '" + name + "': HTTP "
                        + updated.getStatusCode() + " " + updated.asString());
            }
            return;
        }
        Response created = inventory.createPlant(name, categoryId, price, quantity);
        if (created.getStatusCode() != 201) {
            throw new IllegalStateException("Could not add the plant '" + name + "': HTTP "
                    + created.getStatusCode() + " " + created.asString());
        }
        createdPlants.add(created.jsonPath().getLong("data.id"));
    }
}
