package com.mycompany.iwish.client.utils;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Loads images from classpath resources, local cache, or the central server
 * without blocking the JavaFX Application Thread.
 */
public final class MediaLoader {

    private static final String IMAGE_PATH_KEY = "iwish.expectedImagePath";

    private MediaLoader() {
    }

    public static void loadImageAsync(String path, ImageView target) {
        loadImageAsync(path, target, null);
    }

    public static void loadImageAsync(String path, ImageView target, Consumer<Image> onLoaded) {
        if (target == null) {
            return;
        }
        target.getProperties().put(IMAGE_PATH_KEY, path);

        if (path == null || path.trim().isEmpty()) {
            target.setImage(null);
            if (onLoaded != null) {
                onLoaded.accept(null);
            }
            return;
        }

        String trimmed = path.trim();

        // 1. Server-relative path (e.g. profile_pictures/<uuid>.png, wishlist/<uuid>.png)
        if (ClientCacheManager.isServerRelativePath(trimmed)) {
            ClientCacheManager cache = ClientCacheManager.getInstance();
            Path cached = cache.getCachedFileIfValid(trimmed);
            if (cached != null) {
                Image img = loadCachedImage(cached);
                if (img != null) {
                    applyIfStillTargeted(target, trimmed, img, onLoaded);
                    return;
                }
                // Corrupted cache entry: remove and re-download
                cache.invalidate(trimmed);
            }

            FileTransferService.getOrDownloadFile(trimmed).whenComplete((downloadedPath, error) -> {
                if (error != null || downloadedPath == null) {
                    Platform.runLater(() -> applyIfStillTargeted(target, trimmed, null, onLoaded));
                    return;
                }
                Image img = loadCachedImage(downloadedPath);
                if (img == null) {
                    cache.invalidate(trimmed);
                    try {
                        Path retryPath = FileTransferService.downloadFileSync(
                                SocketManager.getInstance().getRequestHandler(), cache, trimmed, true);
                        img = loadCachedImage(retryPath);
                    } catch (IOException ignored) {
                    }
                }
                Image finalImage = img;
                Platform.runLater(() -> applyIfStillTargeted(target, trimmed, finalImage, onLoaded));
            });
            return;
        }

        // 2. Classpath resource (e.g. /imgs/Instax Mini 12 Camera.png)
        Image syncImage = loadNonServerImage(trimmed);
        applyIfStillTargeted(target, trimmed, syncImage, onLoaded);
    }

    public static Image loadImmediateIfAvailable(String path) {
        if (path == null || path.trim().isEmpty()) {
            return null;
        }
        String trimmed = path.trim();
        if (ClientCacheManager.isServerRelativePath(trimmed)) {
            Path cached = ClientCacheManager.getInstance().getCachedFileIfValid(trimmed);
            return cached != null ? loadCachedImage(cached) : null;
        }
        return loadNonServerImage(trimmed);
    }

    private static Image loadCachedImage(Path file) {
        if (file == null) {
            return null;
        }
        Image image = new Image(file.toUri().toString(), false);
        return image.isError() ? null : image;
    }

    private static Image loadNonServerImage(String path) {
        if (path.startsWith("file:") || path.startsWith("http://") || path.startsWith("https://")) {
            Image image = new Image(path, false);
            return image.isError() ? null : image;
        }
        File maybeLocal = new File(path);
        if (maybeLocal.isAbsolute() && maybeLocal.isFile()) {
            Image image = new Image(maybeLocal.toURI().toString(), false);
            return image.isError() ? null : image;
        }
        URL resource = MediaLoader.class.getResource(path.startsWith("/") ? path : "/" + path);
        if (resource == null) {
            return null;
        }
        Image image = new Image(resource.toExternalForm(), false);
        return image.isError() ? null : image;
    }

    private static void applyIfStillTargeted(
            ImageView target,
            String expectedPath,
            Image image,
            Consumer<Image> onLoaded
    ) {
        Object current = target.getProperties().get(IMAGE_PATH_KEY);
        if (!Objects.equals(current, expectedPath)) {
            return;
        }
        target.setImage(image);
        if (onLoaded != null) {
            onLoaded.accept(image);
        }
    }
}
