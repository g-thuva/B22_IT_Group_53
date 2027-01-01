package com.group53.qa.steps.registration;

import com.group53.qa.api.PayloadBuilder;
import io.restassured.path.json.JsonPath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** One ID per account. Boundary shorthand such as u*12{{id}} expands before sending. */
final class RegistrationData {
    private static final Pattern REPEAT = Pattern.compile("^([a-zA-Z])\\*(\\d+)(.*)$");
    private final String id = UUID.randomUUID().toString().substring(0, 8);
    private final Map<String, String> fields = new HashMap<>();

    RegistrationData() {
        JsonPath defaults = JsonPath.from(PayloadBuilder.build("registration/valid", Map.of("id", id)));
        for (String key : List.of("fullName", "email", "username", "password", "confirmPassword")) {
            fields.put(key, defaults.getString(key));
        }
    }

    String get(String name) {
        if (!fields.containsKey(name)) throw new IllegalArgumentException(name);
        return fields.get(name);
    }

    void set(String name, String value) {
        if (!fields.containsKey(name) && !name.equals("role")) throw new IllegalArgumentException(name);
        var repeated = REPEAT.matcher(value);
        if (repeated.matches()) {
            value = repeated.group(1).repeat(Integer.parseInt(repeated.group(2))) + repeated.group(3);
        }
        fields.put(name, value.replace("{{id}}", id));
    }

    Map<String, String> form() {
        return Map.copyOf(fields);
    }

    String body() {
        String template = fields.containsKey("role") ? "register-with-role" : "register";
        return PayloadBuilder.build("registration/" + template, fields);
    }
}
