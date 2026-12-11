package com.mycompany.iwish.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class Request {

    private final String action;
    private final JsonObject data;

    private Request(String action, JsonObject data) {
        this.action = action;
        this.data = data;
    }

    // Parse one JSON line sent by the client
    public static Request parse(String json) {
        JsonElement rootElement = JsonParser.parseString(json);

        if (!rootElement.isJsonObject()) {
            throw new IllegalArgumentException("Invalid request format.");
        }

        JsonObject root = rootElement.getAsJsonObject();

        if (!root.has("action") || root.get("action").isJsonNull()) {
            throw new IllegalArgumentException("Missing action.");
        }
        String action = root.get("action").getAsString().trim();
        if (action.isEmpty()) {
            throw new IllegalArgumentException("Missing action.");
        }

        JsonObject data;
        if (!root.has("data") || root.get("data").isJsonNull()) {
            data = new JsonObject();
        } else if (root.get("data").isJsonObject()) {
            data = root.getAsJsonObject("data");
        } else {
            throw new IllegalArgumentException("Request data must be a JSON object.");
        }

        return new Request(action, data);
    }

    public String getAction() {
        return action;
    }

    // Read a required int field from data
    public int getInt(String key) {
        requireField(key);
        try {
            return data.get(key).getAsInt();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(key + " must be a number.");
        }
    }

    public double getDouble(String key) {
        requireField(key);
        try {
            double value = data.get(key).getAsDouble();
            if (!Double.isFinite(value)) {
                throw new NumberFormatException();
            }
            return value;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(key + " must be a number.");
        }
    }

    // Read a required string field from data
    public String getString(String key) {
        requireField(key);
        return data.get(key).getAsString();
    }

    // Read an optional string field from data (null if missing)
    public String getOptionalString(String key) {
        if (!data.has(key) || data.get(key).isJsonNull()) {
            return null;
        }
        return data.get(key).getAsString();
    }

    // Read an optional int field from data (null if missing)
    public Integer getOptionalInt(String key) {
        if (!data.has(key) || data.get(key).isJsonNull()) {
            return null;
        }
        try {
            return data.get(key).getAsInt();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(key + " must be a number.");
        }
    }

    private void requireField(String key) {
        if (!data.has(key) || data.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing field: " + key);
        }
    }
}
