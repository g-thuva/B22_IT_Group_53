package com.group53.qa.api;

import com.group53.qa.config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.HashMap;
import java.util.Map;

/**
 * Common API configuration, defined once: base URL, JSON headers and authentication.
 * Steps get a ready request from here and only add what the test case changes.
 *
 * Assertions are NOT done here and NOT with REST Assured's then():
 * steps keep the Response and check it with org.testng.Assert.
 */
public class ApiClient {

    private static final String ADMIN_LOGIN = "/api/admin/auth/login";
    private static final String CLIENT_LOGIN = "/api/client/public/auth/login";

    private final RequestSpecification baseSpec = new RequestSpecBuilder()
            .setBaseUri(ConfigReader.baseUrl())
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .log(LogDetail.URI)
            .build();

    /** Tokens already obtained in this scenario, by "role:username". */
    private final Map<String, String> tokens = new HashMap<>();

    /** A request with no Authorization header (Guest). */
    public RequestSpecification guest() {
        return RestAssured.given().spec(baseSpec);
    }

    /** A request carrying a Bearer token. */
    public RequestSpecification withToken(String token) {
        return guest().header("Authorization", "Bearer " + token);
    }

    /** A request as the default Admin from config.properties. */
    public RequestSpecification asAdmin() {
        return withToken(adminToken());
    }

    /** A request as the given Client. */
    public RequestSpecification asClient(String username, String password) {
        return withToken(clientToken(username, password));
    }

    public String adminToken() {
        return adminToken(ConfigReader.get("admin.username"), ConfigReader.get("admin.password"));
    }

    public String adminToken(String username, String password) {
        return tokens.computeIfAbsent("admin:" + username, k -> login(ADMIN_LOGIN, username, password));
    }

    public String clientToken(String username, String password) {
        return tokens.computeIfAbsent("client:" + username, k -> login(CLIENT_LOGIN, username, password));
    }

    /** Sends a login request and returns the raw response (for tests about login itself). */
    public Response loginResponse(boolean admin, String username, String password) {
        String body = PayloadBuilder.build("login", Map.of("username", username, "password", password));
        return guest().body(body).post(admin ? ADMIN_LOGIN : CLIENT_LOGIN);
    }

    private String login(String path, String username, String password) {
        String body = PayloadBuilder.build("login", Map.of("username", username, "password", password));
        Response response = guest().body(body).post(path);
        if (response.getStatusCode() != 200) {
            throw new IllegalStateException("Login as '" + username + "' failed: HTTP "
                    + response.getStatusCode() + " " + response.asString());
        }
        return response.jsonPath().getString("data.token");
    }
}
