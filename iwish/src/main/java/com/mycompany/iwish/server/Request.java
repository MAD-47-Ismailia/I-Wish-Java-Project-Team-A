package com.mycompany.iwish.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class Request {

    private final String action;
    private final int userId;
    private final JsonObject data;

    private Request(String action, int userId, JsonObject data) {
        this.action = action;
        this.userId = userId;
        this.data = data;
    }

    // Parse one JSON line sent by the client
    public static Request parse(String json) {
        JsonElement rootElement = JsonParser.parseString(json);

        if (!rootElement.isJsonObject()) {
            throw new IllegalArgumentException("Invalid request format.");
        }

        JsonObject root = rootElement.getAsJsonObject();

        // action is required
        if (!root.has("action") || root.get("action").isJsonNull()) {
            throw new IllegalArgumentException("Missing action.");
        }
        String action = root.get("action").getAsString().trim();
        if (action.isEmpty()) {
            throw new IllegalArgumentException("Missing action.");
        }

        // data is optional, and it is always a JSON object
        JsonObject data = (root.has("data") && root.get("data").isJsonObject())
                ? root.getAsJsonObject("data")
                : new JsonObject();

        // userId can be at the top level or inside data (RequestHandler puts it in data)
        int userId = readUserId(root, data);

        return new Request(action, userId, data);
    }

    // Look for userId at the top level first, then inside data
    private static int readUserId(JsonObject root, JsonObject data) {
        JsonElement value = null;

        if (root.has("userId") && !root.get("userId").isJsonNull()) {
            value = root.get("userId");
        } else if (data.has("userId") && !data.get("userId").isJsonNull()) {
            value = data.get("userId");
        }

        if (value == null) {
            throw new IllegalArgumentException("userId is required.");
        }

        int userId;
        try {
            userId = value.getAsInt();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("userId must be a number.");
        }

        if (userId <= 0) {
            throw new IllegalArgumentException("userId is required.");
        }
        return userId;
    }

    public String getAction() {
        return action;
    }

    public int getUserId() {
        return userId;
    }

    // Read an int field from data
    public int getInt(String key) {
        requireField(key);
        try {
            return data.get(key).getAsInt();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(key + " must be a number.");
        }
    }

    // Read a string field from data
    public String getString(String key) {
        requireField(key);
        return data.get(key).getAsString();
    }

    private void requireField(String key) {
        if (!data.has(key) || data.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing field: " + key);
        }
    }
}