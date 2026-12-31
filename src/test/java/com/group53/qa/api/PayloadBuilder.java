package com.group53.qa.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Builds request bodies from JSON templates in src/test/resources/payloads.
 * A template marks each value with {{name}}, for example:
 *   { "name": "{{categoryName}}", "parentId": {{parentId}} }
 * so the same file serves every test case and no body is hard-coded in Java.
 */
public final class PayloadBuilder {

    private PayloadBuilder() {
    }

    public static String build(String templateName, Map<String, ?> values) {
        String json = load(templateName);
        for (Map.Entry<String, ?> entry : values.entrySet()) {
            String value = entry.getValue() == null ? "null" : escape(String.valueOf(entry.getValue()));
            json = json.replace("{{" + entry.getKey() + "}}", value);
        }
        if (json.contains("{{")) {
            throw new IllegalArgumentException("Template '" + templateName + "' still has an unfilled placeholder: " + json);
        }
        return json;
    }

    private static String load(String templateName) {
        String path = "payloads/" + templateName + (templateName.endsWith(".json") ? "" : ".json");
        try (InputStream in = PayloadBuilder.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("Payload template not found: src/test/resources/" + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }

    /** Keeps the JSON valid when a value contains quotes or backslashes. */
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
