package com.mycompany.iwish.client.utils;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * Reusable client-side service for uploading and downloading files over the
 * unified TCP connection, backed by ClientCacheManager.
 */
public final class FileTransferService {

    private static final Gson GSON = new Gson();
    private static final ExecutorService TRANSFER_EXECUTOR = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "iwish-file-transfer");
        thread.setDaemon(true);
        return thread;
    });
    private static final ConcurrentHashMap<String, Object> DOWNLOAD_LOCKS = new ConcurrentHashMap<>();

    private FileTransferService() {
    }

    public static CompletableFuture<String> uploadFile(MediaCategory category, File localFile) {
        return uploadFile(category, localFile, null);
    }

    public static CompletableFuture<String> uploadFile(MediaCategory category, File localFile, Integer wishId) {
        return async(() -> uploadFileSync(
                SocketManager.getInstance().getRequestHandler(),
                ClientCacheManager.getInstance(),
                category,
                localFile,
                wishId
        ));
    }

    public static String uploadFileSync(
            RequestHandler handler,
            ClientCacheManager cache,
            MediaCategory category,
            File localFile,
            Integer wishId
    ) throws IOException {
        if (category == null) {
            throw new FileTransferException("Unsupported upload category.");
        }
        String validationError = category.validateLocalFile(localFile);
        if (validationError != null) {
            throw new FileTransferException(validationError);
        }

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("category", category.name());
        meta.put("originalFilename", localFile.getName());
        meta.put("contentType", MediaCategory.contentTypeForExtension(
                MediaCategory.extractExtension(localFile.getName())));
        if (wishId != null) {
            meta.put("wishId", wishId);
        }

        String responseJson = handler.uploadFile(GSON.toJson(meta), localFile.toPath());
        JsonObject response = parseResponse(responseJson, "Upload failed.");
        if (!isSuccess(response)) {
            throw new FileTransferException(extractMessage(response, "File upload failed."));
        }

        String serverPath = getString(response, "path");
        if (!ClientCacheManager.isServerRelativePath(serverPath)) {
            throw new FileTransferException("Server returned an invalid file path.");
        }
        long lastModified = getLong(response, "lastModified", System.currentTimeMillis());
        if (cache != null) {
            cache.seedFromLocalFile(serverPath, localFile, lastModified);
        }
        return serverPath;
    }

    public static CompletableFuture<Path> getOrDownloadFile(String serverRelativePath) {
        return async(() -> downloadFileSync(
                SocketManager.getInstance().getRequestHandler(),
                ClientCacheManager.getInstance(),
                serverRelativePath,
                false
        ));
    }

    public static CompletableFuture<Path> refreshFile(String serverRelativePath) {
        return async(() -> downloadFileSync(
                SocketManager.getInstance().getRequestHandler(),
                ClientCacheManager.getInstance(),
                serverRelativePath,
                true
        ));
    }

    public static Path downloadFileSync(
            RequestHandler handler,
            ClientCacheManager cache,
            String serverRelativePath,
            boolean checkIfRemoteChanged
    ) throws IOException {
        if (!ClientCacheManager.isServerRelativePath(serverRelativePath)) {
            throw new FileTransferException("Invalid server file path.");
        }
        String normalizedPath = serverRelativePath.trim().replace('\\', '/');
        Object lock = DOWNLOAD_LOCKS.computeIfAbsent(normalizedPath, k -> new Object());

        synchronized (lock) {
            Path cached = cache.getCachedFileIfValid(normalizedPath);
            if (cached != null && !checkIfRemoteChanged) {
                return cached;
            }

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("path", normalizedPath);
            if (cached != null && checkIfRemoteChanged) {
                ClientCacheManager.CacheMetadata cachedMeta = cache.getCachedMetadata(normalizedPath);
                if (cachedMeta != null) {
                    meta.put("cachedSize", cachedMeta.size);
                    meta.put("cachedLastModified", cachedMeta.lastModified);
                }
            }

            Path tempFile = cache.createTempFile("download", ".tmp");
            boolean committed = false;
            try {
                RequestHandler.FileDownloadFrame frame;
                try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(tempFile), TcpProtocol.BUFFER_SIZE)) {
                    frame = handler.downloadFile(GSON.toJson(meta), out);
                }

                JsonObject response = parseResponse(frame.getMetadataJson(), "Download failed.");
                if (!isSuccess(response)) {
                    throw new FileTransferException(extractMessage(response, "Could not download file."));
                }

                boolean notModified = response.has("notModified")
                        && !response.get("notModified").isJsonNull()
                        && response.get("notModified").getAsBoolean();
                if (notModified && cached != null) {
                    return cached;
                }

                long expectedSize = getLong(response, "size", frame.getPayloadLength());
                if (expectedSize <= 0 || frame.getPayloadLength() != expectedSize) {
                    throw new FileTransferException("Downloaded file transfer was incomplete.");
                }

                long lastModified = getLong(response, "lastModified", System.currentTimeMillis());
                Path finalFile = cache.commitToCache(normalizedPath, tempFile, expectedSize, lastModified);
                committed = true;
                return finalFile;
            } finally {
                if (!committed) {
                    try {
                        Files.deleteIfExists(tempFile);
                    } catch (IOException ignored) {
                    }
                }
            }
        }
    }

    private static JsonObject parseResponse(String json, String fallbackError) throws FileTransferException {
        if (json == null || json.trim().isEmpty()) {
            throw new FileTransferException(fallbackError);
        }
        try {
            JsonElement element = JsonParser.parseString(json);
            if (!element.isJsonObject()) {
                throw new FileTransferException(fallbackError);
            }
            return element.getAsJsonObject();
        } catch (RuntimeException ex) {
            throw new FileTransferException(fallbackError, ex);
        }
    }

    private static boolean isSuccess(JsonObject obj) {
        return obj.has("success") && !obj.get("success").isJsonNull() && obj.get("success").getAsBoolean();
    }

    private static String extractMessage(JsonObject obj, String fallback) {
        if (obj.has("message") && !obj.get("message").isJsonNull()) {
            String msg = obj.get("message").getAsString().trim();
            if (!msg.isEmpty()) {
                return msg;
            }
        }
        return fallback;
    }

    private static String getString(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        return obj.get(key).getAsString();
    }

    private static long getLong(JsonObject obj, String key, long fallback) {
        try {
            return !obj.has(key) || obj.get(key).isJsonNull() ? fallback : obj.get(key).getAsLong();
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private static <T> CompletableFuture<T> async(IoSupplier<T> supplier) {
        return CompletableFuture.supplyAsync((Supplier<T>) () -> {
            try {
                return supplier.get();
            } catch (IOException | RuntimeException ex) {
                throw new CompletionException(ex);
            }
        }, TRANSFER_EXECUTOR);
    }

    @FunctionalInterface
    private interface IoSupplier<T> {
        T get() throws IOException;
    }
}
