package com.mycompany.iwish.client.wishlist;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.SocketManager;
import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class WishlistApi {

    private static final ExecutorService REQUESTS = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "iwish-wishlist-requests");
        thread.setDaemon(true);
        return thread;
    });

    private WishlistApi() {
    }

    public static CompletableFuture<List<WishlistItemModel>> getMyWishlist() {
        return async(() -> readWishes(request("GET_MY_WISHLIST", null), false));
    }

    public static CompletableFuture<List<FriendModel>> getFriends() {
        return async(() -> {
            JsonObject data = request("GET_FRIENDS", null).getAsJsonObject("data");
            List<FriendModel> friends = new ArrayList<>();
            if (data == null || !data.has("friends") || !data.get("friends").isJsonArray()) {
                return friends;
            }
            for (JsonElement element : data.getAsJsonArray("friends")) {
                JsonObject friend = element.getAsJsonObject();
                String id = string(friend, "userId", "");
                String name = string(friend, "fullName", "Friend");
                int count = integer(friend, "wishesCount", 0);
                friends.add(new FriendModel(id, name, count, null));
            }
            return friends;
        });
    }

    public static CompletableFuture<List<WishlistItemModel>> getFriendWishlist(FriendModel friend) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("friendId", friend.getUserId());
            return readWishes(request("GET_FRIEND_WISHLIST", data), true);
        });
    }

    public static CompletableFuture<List<WishlistItemModel>> searchMyWishlist(String keyword) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("keyword", keyword == null ? "" : keyword);
            return readWishes(request("SEARCH_MY_WISHLIST", data), false);
        });
    }

    public static CompletableFuture<Void> addWish(WishlistItemModel item) {
        return async(() -> {
            request("ADD_WISH", wishData(item, false));
            return null;
        });
    }

    public static CompletableFuture<Void> updateWish(WishlistItemModel item) {
        return async(() -> {
            Map<String, Object> data = wishData(item, true);
            request("UPDATE_WISH", data);
            return null;
        });
    }

    public static CompletableFuture<Void> deleteWish(WishlistItemModel item) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("wishId", item.getBackendWishId());
            request("DELETE_WISH", data);
            return null;
        });
    }

    private static Map<String, Object> wishData(WishlistItemModel item, boolean includeId) {
        Map<String, Object> data = new LinkedHashMap<>();
        if (includeId) {
            data.put("wishId", item.getBackendWishId());
        }
        data.put("name", item.title);
        data.put("description", item.description);
        data.put("price", item.getNumericPrice());
        data.put("imagePath", item.getImagePath());
        data.put("productUrl", item.link);
        return data;
    }

    private static JsonObject request(String action, Map<String, Object> data) throws IOException {
        RequestHandler handler = SocketManager.getInstance().getRequestHandler();
        String responseJson = handler.sendRequest(action, data);
        JsonObject root = JsonParser.parseString(responseJson).getAsJsonObject();
        if (!root.has("success") || !root.get("success").getAsBoolean()) {
            String message = root.has("message") && !root.get("message").isJsonNull()
                    ? root.get("message").getAsString() : "The wishlist request failed.";
            throw new WishlistApiException(message);
        }
        return root;
    }

    private static List<WishlistItemModel> readWishes(JsonObject root, boolean includeTotals) {
        JsonElement data = root.get("data");
        List<WishlistItemModel> items = new ArrayList<>();
        if (data == null || data.isJsonNull() || !data.isJsonArray()) {
            return items;
        }
        JsonArray array = data.getAsJsonArray();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject wish = element.getAsJsonObject();
            WishlistItemModel item = new WishlistItemModel(
                    string(wish, "imagePath", null),
                    string(wish, "name", ""),
                    string(wish, "description", ""),
                    decimal(wish, "price", 0))
                    .setBackendWishId(integer(wish, "wishId", 0))
                    .setDelivered("DELIVERED".equalsIgnoreCase(string(wish, "status", "")));
            item.link = string(wish, "productUrl", "");
            if (includeTotals && wish.has("totalContributions")
                    && !wish.get("totalContributions").isJsonNull()) {
                item.setTotalContributions(decimal(wish, "totalContributions", 0));
            }
            items.add(item);
        }
        return items;
    }

    private static String string(JsonObject object, String key, String fallback) {
        return !object.has(key) || object.get(key).isJsonNull()
                ? fallback : object.get(key).getAsString();
    }

    private static int integer(JsonObject object, String key, int fallback) {
        try {
            return !object.has(key) || object.get(key).isJsonNull()
                    ? fallback : object.get(key).getAsInt();
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private static double decimal(JsonObject object, String key, double fallback) {
        try {
            double value = !object.has(key) || object.get(key).isJsonNull()
                    ? fallback : object.get(key).getAsDouble();
            return Double.isFinite(value) ? value : fallback;
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private static <T> CompletableFuture<T> async(IoSupplier<T> request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return request.get();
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
