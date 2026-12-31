package com.group53.qa.api;

import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Admin User Management endpoints in one place, so step definitions
 * never repeat a path. Used both by the test steps and by test-data setup.
 * Like ApiClient, this class only sends requests: it never asserts.
 */
public class UsersApi {

    public static final String USERS = "/api/admin/users";
    public static final String REGISTER = "/api/client/public/auth/register";

    /** The largest page size the API accepts (SRS: size 1-100). */
    private static final int MAX_PAGE_SIZE = 100;

    private final ApiClient api;

    public UsersApi(ApiClient api) {
        this.api = api;
    }

    /** GET /api/admin/users as the Admin, with optional query parameters. */
    public Response list(Map<String, ?> queryParams) {
        return api.asAdmin().queryParams(queryParams).get(USERS);
    }

    /** Usernames of every client across all pages (not only the first page). */
    public List<String> allUsernames() {
        List<String> usernames = new ArrayList<>();
        int page = 1;
        int totalPages;
        do {
            Response response = list(Map.of("page", page, "size", MAX_PAGE_SIZE));
            if (response.getStatusCode() != 200) {
                throw new IllegalStateException("Could not list users: HTTP "
                        + response.getStatusCode() + " " + response.asString());
            }
            usernames.addAll(response.jsonPath().getList("data.content.username", String.class));
            totalPages = response.jsonPath().getInt("data.totalPages");
            page++;
        } while (page <= totalPages);
        return usernames;
    }

    /** The id of the client with exactly this username, or null if there is none. */
    public Long findId(String username) {
        Response response = list(Map.of("search", username, "size", MAX_PAGE_SIZE));
        List<Map<String, Object>> users = response.jsonPath().getList("data.content");
        for (Map<String, Object> user : users) {
            if (username.equals(user.get("username"))) {
                return ((Number) user.get("id")).longValue();
            }
        }
        return null;
    }

    /** The status (ACTIVE / INACTIVE) of the client with this username. */
    public String statusOf(String username) {
        Response response = list(Map.of("search", username, "size", MAX_PAGE_SIZE));
        List<Map<String, Object>> users = response.jsonPath().getList("data.content");
        for (Map<String, Object> user : users) {
            if (username.equals(user.get("username"))) {
                return (String) user.get("status");
            }
        }
        throw new IllegalStateException("No client with username '" + username + "' exists.");
    }

    /** POST /api/client/public/auth/register as a Guest. */
    public Response register(String fullName, String email, String username, String password) {
        String body = PayloadBuilder.build("register_client", Map.of(
                "fullName", fullName,
                "email", email,
                "username", username,
                "password", password,
                "confirmPassword", password));
        return api.guest().body(body).post(REGISTER);
    }

    /** PATCH /api/admin/users/{id}/deactivate as the Admin. */
    public Response deactivate(long id) {
        return api.asAdmin().patch(USERS + "/" + id + "/deactivate");
    }

    /** PATCH /api/admin/users/{id}/activate as the Admin. */
    public Response activate(long id) {
        return api.asAdmin().patch(USERS + "/" + id + "/activate");
    }
}
