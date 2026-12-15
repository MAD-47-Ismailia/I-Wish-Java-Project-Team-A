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
import java.util.UUID;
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
    private static final System.Logger LOG = System.getLogger(FileTransferService.class.getName());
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
                false, false, UUID.randomUUID().toString()
        ));
    }

    /** Downloads/validates a video and pins its cache path before exposing it to JavaFX. */
    public static CompletableFuture<Path> getOrDownloadFileForPlayback(
            String serverRelativePath, String playbackRequestId) {
        return async(() -> downloadFileSync(
                SocketManager.getInstance().getRequestHandler(),
                ClientCacheManager.getInstance(), serverRelativePath, false, true, playbackRequestId));
    }

    public static CompletableFuture<Path> refreshFile(String serverRelativePath) {
        return async(() -> downloadFileSync(
                SocketManager.getInstance().getRequestHandler(),
                ClientCacheManager.getInstance(),
                serverRelativePath,
                true, false, UUID.randomUUID().toString()
        ));
    }

    public static Path downloadFileSync(
            RequestHandler handler,
            ClientCacheManager cache,
            String serverRelativePath,
            boolean checkIfRemoteChanged
    ) throws IOException {
        return downloadFileSync(handler, cache, serverRelativePath, checkIfRemoteChanged,
                false, UUID.randomUUID().toString());
    }

    private static Path downloadFileSync(RequestHandler handler, ClientCacheManager cache,
            String serverRelativePath, boolean checkIfRemoteChanged, boolean pinForPlayback,
            String requestId) throws IOException {
        if (!ClientCacheManager.isServerRelativePath(serverRelativePath)) {
            throw new FileTransferException("Invalid server file path.");
        }
        String normalizedPath = serverRelativePath.trim().replace('\\', '/');
        Object lock = DOWNLOAD_LOCKS.computeIfAbsent(normalizedPath, k -> new Object());

        synchronized (lock) {
            Path cached = cache.getCachedFileIfValid(normalizedPath, pinForPlayback);
            if (cached != null && !checkIfRemoteChanged) {
                ClientCacheManager.CacheMetadata cachedMeta = cache.getCachedMetadata(normalizedPath);
                logGiftVideo(System.Logger.Level.INFO,
                        "Video cache reused: requestId={0}, serverPath={1}, cachePath={2}, bytes={3}, sha256={4}, pinned={5}",
                        requestId, normalizedPath, cached, safeFileSize(cached),
                        cachedMeta == null ? null : cachedMeta.sha256, pinForPlayback);
                return cached;
            }

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("path", normalizedPath);
            if (cached != null && checkIfRemoteChanged) {
                ClientCacheManager.CacheMetadata cachedMeta = cache.getCachedMetadata(normalizedPath);
                if (cachedMeta != null) {
                    meta.put("cachedSize", cachedMeta.size);
                    meta.put("cachedLastModified", cachedMeta.lastModified);
                    meta.put("cachedSha256", cachedMeta.sha256);
                }
            }

            Path tempFile = cache.createTempFile("download", ".tmp");
            boolean committed = false;
            try {
                Path destination = cache.resolveTarget(normalizedPath).targetFile;
                logGiftVideo(System.Logger.Level.INFO,
                        "Starting file download: requestId={0}, serverPath={1}, cacheDestination={2}, tempPath={3}",
                        requestId, normalizedPath, destination, tempFile);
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
                    String serverSha256 = getString(response, "sha256");
                    if (serverSha256 == null || !serverSha256.equalsIgnoreCase(
                            ClientCacheManager.sha256(cached))) {
                        throw new FileTransferException("Cached video failed server integrity validation.");
                    }
                    if (pinForPlayback) cache.acquireActiveMedia(cached);
                    logGiftVideo(System.Logger.Level.INFO,
                            "Server confirmed cached file is current: requestId={0}, serverPath={1}, cachePath={2}, "
                            + "expectedBytes={3}, receivedBytes={4}, sha256={5}, pinned={6}",
                            requestId, normalizedPath, cached, getLong(response, "size", -1L), frame.getPayloadLength(),
                            serverSha256, pinForPlayback);
                    return cached;
                }

                long expectedSize = getLong(response, "size", frame.getPayloadLength());
                long actualSize = Files.size(tempFile);
                String expectedSha256 = getString(response, "sha256");
                String actualSha256 = ClientCacheManager.sha256(tempFile);
                logGiftVideo(System.Logger.Level.INFO,
                        "Download payload received: requestId={0}, serverPath={1}, cacheDestination={2}, "
                        + "expectedBytes={3}, frameBytes={4}, fileBytes={5}, exists={6}, "
                        + "serverSha256={7}, clientSha256={8}",
                        requestId, normalizedPath, destination, expectedSize, frame.getPayloadLength(),
                        actualSize, Files.isRegularFile(tempFile), expectedSha256, actualSha256);
                if (expectedSize <= 0 || frame.getPayloadLength() != expectedSize
                        || actualSize != expectedSize || !Files.isRegularFile(tempFile)
                        || expectedSha256 == null || !expectedSha256.equalsIgnoreCase(actualSha256)) {
                    logGiftVideo(System.Logger.Level.WARNING,
                            "Rejecting incomplete file download: requestId={0}, serverPath={1}, expectedBytes={2}, "
                            + "frameBytes={3}, fileBytes={4}, serverSha256={5}, clientSha256={6}",
                            requestId, normalizedPath, expectedSize, frame.getPayloadLength(), actualSize,
                            expectedSha256, actualSha256);
                    throw new FileTransferException("Downloaded file transfer was incomplete.");
                }

                long lastModified = getLong(response, "lastModified", System.currentTimeMillis());
                Path finalFile = cache.commitToCache(normalizedPath, tempFile, expectedSize,
                        lastModified, expectedSha256, pinForPlayback);
                committed = true;
                logGiftVideo(System.Logger.Level.INFO,
                        "Download verified and cached: requestId={0}, serverPath={1}, cachePath={2}, bytes={3}, sha256={4}",
                        requestId, normalizedPath, finalFile, Files.size(finalFile), expectedSha256);
                return finalFile;
            } catch (IOException | RuntimeException ex) {
                logGiftVideo(System.Logger.Level.WARNING,
                        "File download failed: requestId={0}, serverPath={1}, cacheDestination={2}, tempPath={3}, "
                        + "tempExists={4}, tempBytes={5}, reason={6}",
                        requestId, normalizedPath, cache.resolveTarget(normalizedPath).targetFile, tempFile,
                        Files.exists(tempFile), safeFileSize(tempFile), ex.getMessage());
                throw ex;
            } finally {
                if (!committed) {
                    try {
                        Files.deleteIfExists(tempFile);
                    } catch (IOException ex) {
                        logGiftVideo(System.Logger.Level.WARNING,
                                "Could not remove temporary download {0}: {1}",
                                normalizedPath, ex.getMessage());
                    }
                }
            }
        }
    }

    private static void logGiftVideo(System.Logger.Level level, String message, Object... args) {
        String videoFolder = MediaCategory.GIFT_VIDEO.getFolderName() + "/";
        for (Object arg : args) {
            if (arg instanceof String && ((String) arg).startsWith(videoFolder)) {
                LOG.log(level, message, args);
                return;
            }
        }
    }

    private static long safeFileSize(Path path) {
        try {
            return Files.exists(path) ? Files.size(path) : 0L;
        } catch (IOException ex) {
            return -1L;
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
