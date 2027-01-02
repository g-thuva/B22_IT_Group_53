package com.group53.qa.api;

import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

/**
 * Client Public catalog endpoints (no token needed): plant list, plant details
 * and the categories for the catalog filter. Also looks up ids by name, so
 * feature files can use names instead of ids that change on every run.
 * Like ApiClient, this class only sends requests: it never asserts.
 */
public class PublicCatalogApi {

    public static final String PLANTS = "/api/client/public/plants";
    public static final String CATEGORIES = "/api/client/public/categories";

    /** The largest page size the API accepts (SRS 4.8: size 1-100). */
    private static final int MAX_PAGE_SIZE = 100;

    private final ApiClient api;

    public PublicCatalogApi(ApiClient api) {
        this.api = api;
    }

    /** GET /api/client/public/plants as a Guest, with optional query parameters. */
    public Response plants(Map<String, ?> queryParams) {
        return api.guest().queryParams(queryParams).get(PLANTS);
    }

    /** GET /api/client/public/plants with the given Bearer token (valid or not). */
    public Response plantsWithToken(String token) {
        return api.withToken(token).get(PLANTS);
    }

    /** GET /api/client/public/plants/{id} as a Guest. */
    public Response plant(long id) {
        return api.guest().get(PLANTS + "/" + id);
    }

    /** GET /api/client/public/categories as a Guest. */
    public Response categories() {
        return api.guest().get(CATEGORIES);
    }

    /**
     * The id of a category from the catalog filter list, written as
     * "Main" for a main category or "Main > Sub" for a sub-category. Null if not found.
     */
    public Long categoryId(String path) {
        String[] parts = path.split(">");
        String mainName = parts[0].trim();
        String subName = parts.length > 1 ? parts[1].trim() : null;

        List<Map<String, Object>> mains = categories().jsonPath().getList("data");
        if (mains == null) {
            return null;
        }
        for (Map<String, Object> main : mains) {
            if (!mainName.equals(main.get("name"))) {
                continue;
            }
            if (subName == null) {
                return ((Number) main.get("id")).longValue();
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> subs = (List<Map<String, Object>>) main.get("subCategories");
            for (Map<String, Object> sub : subs) {
                if (subName.equals(sub.get("name"))) {
                    return ((Number) sub.get("id")).longValue();
                }
            }
        }
        return null;
    }

    /** The id of the plant with exactly this name, found through the public catalog search. Null if not found. */
    public Long plantId(String name) {
        Response response = plants(Map.of("search", name, "size", MAX_PAGE_SIZE));
        List<Map<String, Object>> plants = response.jsonPath().getList("data.content");
        if (plants == null) {
            return null;
        }
        for (Map<String, Object> plant : plants) {
            if (name.equals(plant.get("name"))) {
                return ((Number) plant.get("id")).longValue();
            }
        }
        return null;
    }
}
