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
        return async(() -> readWishes(request("GET_MY_WISHLIST", null), false, true));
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
                String profilePicture = string(friend, "profilePicture", null);
                friends.add(new FriendModel(id, name, count, profilePicture));
            }
            return friends;
        });
    }

    public static CompletableFuture<List<WishlistItemModel>> getCatalogItems() {
        return async(() -> readCatalogItems(request("GET_CATALOG_ITEMS", null)));
    }

    public static CompletableFuture<WishlistItemModel> getCatalogItem(int itemId) {
        return async(() -> readCatalogItem(request("GET_CATALOG_ITEM",
                java.util.Collections.singletonMap("itemId", itemId))));
    }

    public static CompletableFuture<List<WishlistItemModel>> searchCatalog(String keyword) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("keyword", keyword == null ? "" : keyword);
            return readCatalogItems(request("SEARCH_CATALOG_ITEMS", data));
        });
    }

    public static CompletableFuture<List<WishlistItemModel>> getFriendWishlist(FriendModel friend) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("friendId", friend.getUserId());
            return readWishes(request("GET_FRIEND_WISHLIST", data), true, false);
        });
    }

    public static CompletableFuture<FriendWishReference> getFriendWishReference(int wishId) {
        return async(() -> {
            JsonObject root = request("GET_FRIEND_WISH_REFERENCE",
                    java.util.Collections.singletonMap("wishId", wishId));
            JsonElement data = root.get("data");
            if (data == null || !data.isJsonObject()) {
                return null;
            }
            JsonObject reference = data.getAsJsonObject();
            int userId = integer(reference, "userId", 0);
            JsonElement wishData = reference.get("wish");
            if (userId <= 0 || wishData == null || !wishData.isJsonObject()) {
                return null;
            }
            JsonArray wishArray = new JsonArray();
            wishArray.add(wishData);
            JsonObject wishesResponse = new JsonObject();
            wishesResponse.add("data", wishArray);
            List<WishlistItemModel> wishes = readWishes(wishesResponse, true, false);
            if (wishes.isEmpty() || wishes.get(0).getBackendWishId() != wishId) {
                return null;
            }
            WishlistItemModel wish = wishes.get(0);
            return new FriendWishReference(
                    userId,
                    string(reference, "fullName", "Friend"),
                    string(reference, "profilePicture", null),
                    wish.title,
                    wish);
        });
    }

    public static CompletableFuture<List<WishlistItemModel>> searchMyWishlist(String keyword) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("keyword", keyword == null ? "" : keyword);
            return readWishes(request("SEARCH_MY_WISHLIST", data), false, true);
        });
    }

    public static CompletableFuture<Void> addWish(WishlistItemModel item) {
        return async(() -> {
            if (item.getCatalogItemId() > 0) {
                request("ADD_CATALOG_WISH",
                        java.util.Collections.singletonMap("itemId", item.getCatalogItemId()));
                return null;
            }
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
        String description = item.description == null ? null : item.description.trim();
        data.put("description", description == null || description.isEmpty() ? null : description);
        data.put("price", item.getNumericPrice());
        String imgPath = item.getImagePath();
        if (imgPath != null && (imgPath.startsWith("file:") || imgPath.contains(":\\"))) {
            throw new IllegalArgumentException("Local client image paths cannot be saved directly.");
        }
        data.put("imagePath", imgPath);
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

    private static List<WishlistItemModel> readWishes(
            JsonObject root, boolean includeTotals, boolean includeGiftVideo) {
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
                    .setCatalogItem(bool(wish, "catalogItem", false))
                    .setHasContributions(bool(wish, "hasContributions", false))
                    .setDeliveryId(nullableInteger(wish, "deliveryId"))
                    .setGiftVideoPath(includeGiftVideo ? string(wish, "videoPath", null) : null)
                    .setDelivered(bool(wish, "hasGiftDelivery", false));
            item.link = string(wish, "productUrl", "");
            if (includeTotals && wish.has("totalContributions")
                    && !wish.get("totalContributions").isJsonNull()) {
                item.setTotalContributions(decimal(wish, "totalContributions", 0));
            }
            items.add(item);
        }
        return items;
    }

    private static List<WishlistItemModel> readCatalogItems(JsonObject root) {
        JsonElement data = root.get("data");
        List<WishlistItemModel> items = new ArrayList<>();
        if (data == null || !data.isJsonArray()) {
            return items;
        }
        for (JsonElement element : data.getAsJsonArray()) {
            if (element.isJsonObject()) {
                items.add(mapCatalogItem(element.getAsJsonObject()));
            }
        }
        return items;
    }

    private static WishlistItemModel readCatalogItem(JsonObject root) {
        JsonElement data = root.get("data");
        return data == null || !data.isJsonObject() ? null : mapCatalogItem(data.getAsJsonObject());
    }

    private static WishlistItemModel mapCatalogItem(JsonObject item) {
        WishlistItemModel model = new WishlistItemModel(
                string(item, "imagePath", null), string(item, "name", ""),
                string(item, "description", ""), decimal(item, "price", 0))
                .setCatalogItemId(integer(item, "itemId", 0));
        model.link = string(item, "productUrl", "");
        return model;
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

    private static Integer nullableInteger(JsonObject object, String key) {
        try {
            return !object.has(key) || object.get(key).isJsonNull() ? null : object.get(key).getAsInt();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static boolean bool(JsonObject object, String key, boolean fallback) {
        try {
            return !object.has(key) || object.get(key).isJsonNull() ? fallback : object.get(key).getAsBoolean();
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

    public static final class FriendWishReference {
        public final int userId;
        public final String fullName;
        public final String profilePicture;
        public final String wishName;
        public final WishlistItemModel wish;

        private FriendWishReference(int userId, String fullName, String profilePicture,
                String wishName, WishlistItemModel wish) {
            this.userId = userId;
            this.fullName = fullName;
            this.profilePicture = profilePicture;
            this.wishName = wishName;
            this.wish = wish;
        }
    }

    @FunctionalInterface
    private interface IoSupplier<T> {

        T get() throws IOException;
    }
}
