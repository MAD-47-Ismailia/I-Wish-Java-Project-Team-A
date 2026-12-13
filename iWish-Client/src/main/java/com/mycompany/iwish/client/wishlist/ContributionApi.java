package com.mycompany.iwish.client.wishlist;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.SocketManager;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Contribution operations over the application's shared, line-framed TCP
 * connection.
 */
public final class ContributionApi {

    private static final ExecutorService REQUESTS = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "iwish-contribution-requests");
        thread.setDaemon(true);
        return thread;
    });

    private ContributionApi() {
    }

    public static CompletableFuture<AddResult> add(int wishId, BigDecimal amount) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("wishId", wishId);
            data.put("amount", amount);
            JsonObject response = request("ADD_CONTRIBUTION", data);
            int id = response.getAsJsonObject("data").get("contributionId").getAsInt();
            try {
                return new AddResult(id, total(wishId), null);
            } catch (IOException | RuntimeException refreshError) {
                return new AddResult(id, null, refreshError);
            }
        });
    }

    public static CompletableFuture<List<Record>> getByWish(int wishId) {
        return async(() -> readRecords(request("GET_CONTRIBUTIONS_BY_WISH", wishData(wishId)).get("data")));
    }

    public static CompletableFuture<List<Record>> getMine() {
        return async(() -> readRecords(request("GET_MY_CONTRIBUTIONS", null).get("data")));
    }

    /** Returns the total amount this user has contributed across all wishes. */
    public static CompletableFuture<BigDecimal> getAllContributions(int userId) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("userId", userId);
            JsonElement responseData = request("GET_ALL_CONTRIBUTIONS", data).get("data");
            return responseData == null || responseData.isJsonNull()
                    ? BigDecimal.ZERO : responseData.getAsBigDecimal();
        });
    }

    public static CompletableFuture<BigDecimal> getTotal(int wishId) {
        return async(() -> total(wishId));
    }

    public static CompletableFuture<Void> update(int contributionId, BigDecimal amount) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("contributionId", contributionId);
            data.put("amount", amount);
            request("UPDATE_CONTRIBUTION", data);
            return null;
        });
    }

    public static CompletableFuture<Void> delete(int contributionId) {
        return async(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("contributionId", contributionId);
            request("DELETE_CONTRIBUTION", data);
            return null;
        });
    }

    private static BigDecimal total(int wishId) throws IOException {
        JsonElement data = request("GET_TOTAL_CONTRIBUTIONS", wishData(wishId)).get("data");
        return data == null || data.isJsonNull() ? BigDecimal.ZERO : data.getAsBigDecimal();
    }

    private static Map<String, Object> wishData(int wishId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("wishId", wishId);
        return data;
    }

    private static JsonObject request(String action, Map<String, Object> data) throws IOException {
        RequestHandler handler = SocketManager.getInstance().getRequestHandler();
        JsonObject root = JsonParser.parseString(handler.sendRequest(action, data)).getAsJsonObject();
        if (!root.has("success") || !root.get("success").getAsBoolean()) {
            String message = root.has("message") && !root.get("message").isJsonNull()
                    ? root.get("message").getAsString() : "The contribution request failed.";
            throw new WishlistApiException(message);
        }
        return root;
    }

    private static List<Record> readRecords(JsonElement data) {
        List<Record> result = new ArrayList<>();
        if (data == null || !data.isJsonArray()) {
            return result;
        }
        JsonArray rows = data.getAsJsonArray();
        for (JsonElement element : rows) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject row = element.getAsJsonObject();
            result.add(new Record(row.get("contributionId").getAsInt(), row.get("contributorId").getAsInt(),
                    row.get("wishId").getAsInt(), row.get("amount").getAsBigDecimal()));
        }
        return result;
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

    public static final class Record {

        public final int contributionId;
        public final int contributorId;
        public final int wishId;
        public final BigDecimal amount;

        Record(int contributionId, int contributorId, int wishId, BigDecimal amount) {
            this.contributionId = contributionId;
            this.contributorId = contributorId;
            this.wishId = wishId;
            this.amount = amount;
        }
    }

    public static final class AddResult {

        public final int contributionId;
        public final BigDecimal total;
        public final Throwable refreshError;

        AddResult(int contributionId, BigDecimal total, Throwable refreshError) {
            this.contributionId = contributionId;
            this.total = total;
            this.refreshError = refreshError;
        }
    }
}
