/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.utils;

import java.util.LinkedHashMap;
import java.util.Map;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.LocalDateTime;

/**
 *
 * @author engmg
 */

public class JsonResponseHandler {

    // knows how to write LocalDateTime as text, e.g. "2026-12-09T12:30"
    private static final Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, new TypeAdapter<LocalDateTime>() {
                @Override
                public void write(JsonWriter out, LocalDateTime value) throws IOException {
                    if (value == null) {
                        out.nullValue();
                    } else {
                        out.value(value.toString());
                    }
                }

                @Override
                public LocalDateTime read(JsonReader in) throws IOException {
                    if (in.peek() == JsonToken.NULL) {
                        in.nextNull();
                        return null;
                    }
                    return LocalDateTime.parse(in.nextString());
                }
            })
            .create();

    public static String success(String message, Object data) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.put("message", message);
        response.put("data", data);

        return gson.toJson(response);
    }

    public static String error(String message) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", false);
        response.put("message", message);
        response.put("data", null);

        return gson.toJson(response);
    }
}