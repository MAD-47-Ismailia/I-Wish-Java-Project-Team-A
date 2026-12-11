package com.mycompany.iwish.client.wishlist;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.ClientCacheManager;
import com.mycompany.iwish.client.utils.FileTransferService;
import com.mycompany.iwish.client.utils.MediaCategory;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.SocketManager;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

    public static final class GiftRevealData {
        public final int wishId;
        public final String itemName;
        public final String imagePath;
        public final String deliveredBy;
        public final String message;
        public final String videoPath;
        public final List<String> contributors;

        public GiftRevealData(
                int wishId,
                String itemName,
                String imagePath,
                String deliveredBy,
                String message,
                String videoPath,
                List<String> contributors
        ) {
            this.wishId = wishId;
            this.itemName = itemName;
            this.imagePath = imagePath;
            this.deliveredBy = deliveredBy;
            this.message = message;
            this.videoPath = videoPath;
            this.contributors = contributors;
        }
    }

    private GiftApi() {
    }

    public static CompletableFuture<Integer> deliverWithVideoFile(int wishId, String message, File localVideoFile) {
        return async(() -> {
            RequestHandler handler = SocketManager.getInstance().getRequestHandler();
            String serverVideoPath = FileTransferService.uploadFileSync(
                    handler,
                    ClientCacheManager.getInstance(),
                    MediaCategory.GIFT_VIDEO,
                    localVideoFile,
                    wishId
            );
            return sendGiftThis(wishId, message, serverVideoPath);
        });
    }

    public static CompletableFuture<Integer> deliver(int wishId, String message, String videoPath) {
        return async(() -> sendGiftThis(wishId, message, videoPath));
    }

    private static int sendGiftThis(int wishId, String message, String videoPath) throws IOException {
        if (videoPath == null || !ClientCacheManager.isServerRelativePath(videoPath)) {
            throw new WishlistApiException("Please upload the gift video to the server first.");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("wishId", wishId);
        data.put("message", message);
        data.put("videoPath", videoPath);
        JsonObject response = request("GIFT_THIS", data);
        JsonObject responseData = response.getAsJsonObject("data");
        return responseData == null || !responseData.has("deliveryId")
                ? -1 : responseData.get("deliveryId").getAsInt();
    }

    public static CompletableFuture<GiftRevealData> getGiftReveal(int wishId) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("wishId", wishId);
            JsonObject response = request("GET_GIFT_REVEAL", data);
            JsonObject reveal = response.getAsJsonObject("data");
            if (reveal == null) {
                return null;
            }
            List<String> contributors = new ArrayList<>();
            if (reveal.has("contributors") && reveal.get("contributors").isJsonArray()) {
                JsonArray arr = reveal.getAsJsonArray("contributors");
                for (JsonElement el : arr) {
                    if (!el.isJsonNull()) {
                        contributors.add(el.getAsString());
                    }
                }
            }
            return new GiftRevealData(
                    wishId,
                    getString(reveal, "itemName"),
                    getString(reveal, "imagePath"),
                    getString(reveal, "deliveredBy"),
                    getString(reveal, "message"),
                    getString(reveal, "videoPath"),
                    contributors
            );
        });
    }

    public static CompletableFuture<String> getVideoPath(int wishId) {
        return getGiftReveal(wishId).thenApply(reveal -> reveal == null ? null : reveal.videoPath);
    }

    private static String getString(JsonObject obj, String key) {
        return obj != null && obj.has(key) && !obj.get(key).isJsonNull()
                ? obj.get(key).getAsString()
                : null;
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
