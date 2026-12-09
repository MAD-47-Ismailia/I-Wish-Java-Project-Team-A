/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.wishlist.utils;

import java.util.LinkedHashMap;
import java.util.Map;
import com.google.gson.Gson;

/**
 *
 * @author engmg
 */

public class JsonResponse {

    private static final Gson gson = new Gson();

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