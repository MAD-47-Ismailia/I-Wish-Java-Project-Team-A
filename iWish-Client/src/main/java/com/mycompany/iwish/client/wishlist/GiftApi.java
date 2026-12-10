package com.mycompany.iwish.client.wishlist;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.SocketManager;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gift delivery and reveal requests over the shared TCP connection.
 */
public final class GiftApi {

    private static final ExecutorService REQUESTS = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "iwish-gift-requests");
        thread.setDaemon(true);
        return thread;
    });

    private GiftApi() {
    }

    public static CompletableFuture<Integer> deliver(int wishId, String message, String videoPath) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("wishId", wishId);
            data.put("message", message);
            data.put("videoPath", videoPath);
            JsonObject response = request("GIFT_THIS", data);
            JsonObject responseData = response.getAsJsonObject("data");
            return responseData == null || !responseData.has("deliveryId")
                    ? -1 : responseData.get("deliveryId").getAsInt();
        });
    }

    public static CompletableFuture<String> getVideoPath(int wishId) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("wishId", wishId);
            JsonObject response = request("GET_GIFT_REVEAL", data);
            JsonObject reveal = response.getAsJsonObject("data");
            if (reveal == null || !reveal.has("videoPath") || reveal.get("videoPath").isJsonNull()) {
                return null;
            }
            return reveal.get("videoPath").getAsString();
        });
    }

    private static JsonObject request(String action, Map<String, Object> data) throws IOException {
        RequestHandler handler = SocketManager.getInstance().getRequestHandler();
        JsonObject root = JsonParser.parseString(handler.sendRequest(action, data)).getAsJsonObject();
        if (!root.has("success") || !root.get("success").getAsBoolean()) {
            String message = root.has("message") && !root.get("message").isJsonNull()
                    ? root.get("message").getAsString() : "The gift request failed.";
            throw new WishlistApiException(message);
        }
        return root;
    }

    private static <T> CompletableFuture<T> async(IoSupplier<T> supplier) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return supplier.get();
            } catch (IOException | RuntimeException ex) {
                throw new CompletionException(ex);
            }
        }, REQUESTS);
    }

    @FunctionalInterface
    private interface IoSupplier<T> {

        T get() throws IOException;
    }
}
