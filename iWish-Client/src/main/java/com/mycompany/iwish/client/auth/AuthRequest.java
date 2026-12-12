/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.auth;

/**
 *
 * @author ghadaabdelrahman
 */

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.SocketManager;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javafx.concurrent.Task;

/** Sends LOGIN / REGISTER in the background so the window never freezes. */
final class AuthRequest {

    static final int TIMEOUT_SECONDS = 10;

    /** An error whose message can be shown to the user as it is. */
    private static final class AuthException extends Exception {
        AuthException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private AuthRequest() {
    }

    /** Both callbacks run on the JavaFX thread. */
    static void send(String action, Map<String, Object> data,
            Consumer<JsonObject> onSuccess, Consumer<String> onError) {
        Task<JsonObject> task = new Task<>() {
            @Override
            protected JsonObject call() throws Exception {
                return exchange(action, data);
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> {
            Throwable error = task.getException();
            error.printStackTrace();
            onError.accept(error instanceof AuthException
                    ? error.getMessage()
                    : "Something went wrong. Please try again.");
        });
        Thread worker = new Thread(task, "auth-request");
        worker.setDaemon(true);
        worker.start();
    }

    /** Returns the "data" object of a successful response. */
    private static JsonObject exchange(String action, Map<String, Object> data) throws AuthException {
        SocketManager manager = SocketManager.getInstance();
        try {
            manager.connect();
        } catch (IOException ex) {
            throw new AuthException("Could not connect to the server. Please try again.", ex);
        }

        // If no answer arrives in time, closing the connection stops the waiting.
        AtomicBoolean timedOut = new AtomicBoolean();
        CompletableFuture<Void> timeout = CompletableFuture.runAsync(() -> {
            timedOut.set(true);
            manager.disconnect();
        }, CompletableFuture.delayedExecutor(TIMEOUT_SECONDS, TimeUnit.SECONDS));

        String responseJson;
        try {
            responseJson = manager.getRequestHandler().sendRequest(action, data);
        } catch (IOException | IllegalStateException ex) {
            throw new AuthException(timedOut.get()
                    ? "The server took too long to respond. Please try again."
                    : "The connection to the server was lost. Please try again.", ex);
        } finally {
            timeout.cancel(false);
        }

        try {
            JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();
            if (!response.get("success").getAsBoolean()) {
                JsonElement message = response.get("message");
                throw new AuthException(message == null || message.isJsonNull()
                        ? "The request was rejected. Please try again."
                        : message.getAsString(), null);
            }
            JsonObject userData = response.getAsJsonObject("data");
            // Fail here, not later, if a required field is missing.
            userData.get("userId").getAsInt();
            userData.get("fullName").getAsString();
            userData.get("email").getAsString();
            return userData;
        } catch (RuntimeException ex) {
            throw new AuthException("The server sent an unexpected reply. Please try again.", ex);
        }
    }

    /** Reads an optional text field from the user data. */
    static String text(JsonObject userData, String key, String fallback) {
        JsonElement value = userData.get(key);
        return value == null || value.isJsonNull() ? fallback : value.getAsString();
    }
}