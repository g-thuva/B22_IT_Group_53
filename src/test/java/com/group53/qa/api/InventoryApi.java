package com.group53.qa.api;

import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

/**
 * Admin category and plant endpoints, used to set up test data
 * (for example the plants behind the Dashboard low-stock count).
 * Like ApiClient, this class only sends requests: it never asserts.
 */
public class InventoryApi {

    public static final String CATEGORIES = "/api/admin/categories";
    public static final String MAIN_CATEGORIES = "/api/admin/categories/main";
    public static final String SUB_CATEGORIES = "/api/admin/categories/sub";
    public static final String PLANTS = "/api/admin/plants";

    private final ApiClient api;

    public InventoryApi(ApiClient api) {
        this.api = api;
    }

    /** POST /api/admin/categories. parentId null = main category. */
    public Response createCategory(String name, Long parentId) {
        String body = PayloadBuilder.build("create_category", Map.of(
                "name", name,
                "parentId", parentId == null ? "null" : parentId));
        return api.asAdmin().body(body).post(CATEGORIES);
    }

    /** The id of the main category with this name, or null. */
    public Long findMainCategory(String name) {
        return findByName(api.asAdmin().get(MAIN_CATEGORIES).jsonPath().getList("data"), name);
    }

    /** The id of the sub-category with this name, or null. */
    public Long findSubCategory(String name) {
        return findByName(api.asAdmin().get(SUB_CATEGORIES).jsonPath().getList("data"), name);
    }

    public Response deleteCategory(long id) {
        return api.asAdmin().delete(CATEGORIES + "/" + id);
    }

    /** POST /api/admin/plants. */
    public Response createPlant(String name, long categoryId, String price, int quantity) {
        String body = PayloadBuilder.build("create_plant", Map.of(
                "name", name,
                "categoryId", categoryId,
                "price", price,
                "quantity", quantity));
        return api.asAdmin().body(body).post(PLANTS);
    }

    /** The id of the plant with exactly this name, or null. */
    public Long findPlant(String name) {
        Response response = api.asAdmin().queryParams(Map.of("search", name, "size", 100)).get(PLANTS);
        return findByName(response.jsonPath().getList("data.content"), name);
    }

    public Response deletePlant(long id) {
        return api.asAdmin().delete(PLANTS + "/" + id);
    }

    private static Long findByName(List<Map<String, Object>> items, String name) {
        if (items == null) {
            return null;
        }
        for (Map<String, Object> item : items) {
            if (name.equals(item.get("name"))) {
                return ((Number) item.get("id")).longValue();
            }
        }
        return null;
    }
}
