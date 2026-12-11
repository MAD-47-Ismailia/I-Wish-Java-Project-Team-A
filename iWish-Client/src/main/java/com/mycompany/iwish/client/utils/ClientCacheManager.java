package com.mycompany.iwish.client.utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Local client-side cache for downloaded server media files.
 *
 * Structure:
 * <cacheRoot>/
 *   ├── profile_pictures/
 *   ├── wishlist/
 *   ├── gift_videos/
 *   ├── .meta/
 *   └── .tmp/
 */
public class ClientCacheManager {

    private static final ClientCacheManager DEFAULT_INSTANCE = new ClientCacheManager();

    private final Path cacheRoot;
    private final Path tempRoot;
    private final Path metaRoot;
    private final Map<Path, Integer> activeMediaCounts = new ConcurrentHashMap<>();

    public static final class CacheMetadata {
        public final long size;
        public final long lastModified;

        public CacheMetadata(long size, long lastModified) {
            this.size = size;
            this.lastModified = lastModified;
        }
    }

    public static final class SafeCacheTarget {
        public final MediaCategory category;
        public final String normalizedRelativePath;
        public final Path targetFile;
        public final Path metaFile;

        private SafeCacheTarget(MediaCategory category, String normalizedRelativePath, Path targetFile, Path metaFile) {
            this.category = category;
            this.normalizedRelativePath = normalizedRelativePath;
            this.targetFile = targetFile;
            this.metaFile = metaFile;
        }
    }

    public ClientCacheManager() {
        this(resolveConfiguredCacheRoot());
    }

    public ClientCacheManager(Path cacheRoot) {
        this.cacheRoot = cacheRoot.toAbsolutePath().normalize();
        this.tempRoot = this.cacheRoot.resolve(".tmp").normalize();
        this.metaRoot = this.cacheRoot.resolve(".meta").normalize();
        ensureDirectories();
    }

    public static ClientCacheManager getInstance() {
        return DEFAULT_INSTANCE;
    }

    public Path getCacheRoot() {
        return cacheRoot;
    }

    public static Path resolveConfiguredCacheRoot() {
        String sysProp = System.getProperty("iwish.cache.dir");
        if (sysProp != null && !sysProp.trim().isEmpty()) {
            return Paths.get(sysProp.trim()).toAbsolutePath().normalize();
        }
        String envVar = System.getenv("IWISH_CACHE_DIR");
        if (envVar != null && !envVar.trim().isEmpty()) {
            return Paths.get(envVar.trim()).toAbsolutePath().normalize();
        }
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        Path clientModule = cwd.resolve("iWish-Client");
        if (Files.isDirectory(clientModule) && Files.isRegularFile(clientModule.resolve("pom.xml"))) {
            return clientModule.resolve("cache").toAbsolutePath().normalize();
        }
        return cwd.resolve("cache").toAbsolutePath().normalize();
    }

    public final void ensureDirectories() {
        try {
            Files.createDirectories(cacheRoot);
            for (MediaCategory category : MediaCategory.values()) {
                Files.createDirectories(cacheRoot.resolve(category.getFolderName()));
                Files.createDirectories(metaRoot.resolve(category.getFolderName()));
            }
            Files.createDirectories(tempRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize client cache directory: " + cacheRoot, ex);
        }
    }

    public static boolean isServerRelativePath(String path) {
        return parseSafeRelativePath(path) != null;
    }

    public SafeCacheTarget resolveTarget(String relativePath) {
        String[] parts = parseSafeRelativePath(relativePath);
        if (parts == null) {
            return null;
        }
        MediaCategory category = MediaCategory.fromFolderName(parts[0]);
        if (category == null) {
            return null;
        }
        Path categoryDir = cacheRoot.resolve(category.getFolderName()).normalize();
        Path targetFile = categoryDir.resolve(parts[1]).normalize();
        if (!targetFile.startsWith(categoryDir) || targetFile.equals(categoryDir)) {
            return null;
        }
        Path metaDir = metaRoot.resolve(category.getFolderName()).normalize();
        Path metaFile = metaDir.resolve(parts[1] + ".properties").normalize();
        return new SafeCacheTarget(category, parts[0] + "/" + parts[1], targetFile, metaFile);
    }

    public Path getCachedFileIfValid(String relativePath) {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null) {
            return null;
        }
        Path file = target.targetFile;
        try {
            if (!Files.isRegularFile(file)) {
                return null;
            }
            long actualSize = Files.size(file);
            if (actualSize <= 0) {
                if (!isActivelyPlaying(file)) {
                    Files.deleteIfExists(file);
                }
                return null;
            }
            CacheMetadata meta = readMetadata(target.metaFile);
            if (meta != null && meta.size > 0 && actualSize != meta.size) {
                if (!isActivelyPlaying(file)) {
                    Files.deleteIfExists(file);
                }
                return null;
            }
            return file;
        } catch (IOException ex) {
            return null;
        }
    }

    public CacheMetadata getCachedMetadata(String relativePath) {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null) {
            return null;
        }
        return readMetadata(target.metaFile);
    }

    public Path createTempFile(String prefix, String suffix) throws IOException {
        ensureDirectories();
        return tempRoot.resolve(prefix + "-" + UUID.randomUUID() + suffix);
    }

    public Path commitToCache(String relativePath, Path tempFile, long expectedSize, long serverLastModified) throws IOException {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null) {
            throw new IOException("Invalid cache path: " + relativePath);
        }
        ensureDirectories();
        if (expectedSize > 0 && Files.size(tempFile) != expectedSize) {
            throw new IOException("Downloaded file size mismatch.");
        }
        if (isActivelyPlaying(target.targetFile)) {
            return target.targetFile;
        }
        moveReplacing(tempFile, target.targetFile);
        writeMetadata(target.metaFile, Files.size(target.targetFile), serverLastModified);
        return target.targetFile;
    }

    public void seedFromLocalFile(String relativePath, File sourceFile, long serverLastModified) {
        if (sourceFile == null || !sourceFile.isFile()) {
            return;
        }
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null || isActivelyPlaying(target.targetFile)) {
            return;
        }
        Path tempFile = null;
        try {
            ensureDirectories();
            tempFile = createTempFile("seed", ".tmp");
            Files.copy(sourceFile.toPath(), tempFile, StandardCopyOption.REPLACE_EXISTING);
            moveReplacing(tempFile, target.targetFile);
            writeMetadata(target.metaFile, Files.size(target.targetFile), serverLastModified);
        } catch (IOException ignored) {
            deleteQuietly(tempFile);
        }
    }

    public void invalidate(String relativePath) {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null || isActivelyPlaying(target.targetFile)) {
            return;
        }
        deleteQuietly(target.targetFile);
        deleteQuietly(target.metaFile);
    }

    public void acquireActiveMedia(Path cachedFile) {
        if (cachedFile == null) {
            return;
        }
        Path normalized = cachedFile.toAbsolutePath().normalize();
        activeMediaCounts.merge(normalized, 1, Integer::sum);
    }

    public void releaseActiveMedia(Path cachedFile) {
        if (cachedFile == null) {
            return;
        }
        Path normalized = cachedFile.toAbsolutePath().normalize();
        activeMediaCounts.computeIfPresent(normalized, (k, count) -> count <= 1 ? null : count - 1);
    }

    public boolean isActivelyPlaying(Path cachedFile) {
        if (cachedFile == null) {
            return false;
        }
        Integer count = activeMediaCounts.get(cachedFile.toAbsolutePath().normalize());
        return count != null && count > 0;
    }

    private static String[] parseSafeRelativePath(String path) {
        if (path == null) {
            return null;
        }
        String clean = path.trim().replace('\\', '/');
        if (clean.isEmpty()
                || clean.indexOf('\0') >= 0
                || clean.startsWith("/")
                || clean.contains(":")
                || clean.contains("..")) {
            return null;
        }
        String[] parts = clean.split("/");
        if (parts.length != 2) {
            return null;
        }
        if (MediaCategory.fromFolderName(parts[0]) == null) {
            return null;
        }
        if (parts[1].isEmpty() || ".".equals(parts[1]) || "..".equals(parts[1])) {
            return null;
        }
        return new String[] { parts[0].toLowerCase(java.util.Locale.ROOT), parts[1] };
    }

    private static void moveReplacing(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static CacheMetadata readMetadata(Path metaFile) {
        if (metaFile == null || !Files.isRegularFile(metaFile)) {
            return null;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(metaFile)) {
            props.load(in);
            long size = Long.parseLong(props.getProperty("size", "-1"));
            long lastModified = Long.parseLong(props.getProperty("lastModified", "0"));
            return new CacheMetadata(size, lastModified);
        } catch (IOException | NumberFormatException ex) {
            return null;
        }
    }

    private static void writeMetadata(Path metaFile, long size, long lastModified) {
        if (metaFile == null) {
            return;
        }
        Properties props = new Properties();
        props.setProperty("size", String.valueOf(size));
        props.setProperty("lastModified", String.valueOf(lastModified));
        try {
            Files.createDirectories(metaFile.getParent());
            try (OutputStream out = Files.newOutputStream(metaFile)) {
                props.store(out, null);
            }
        } catch (IOException ignored) {
        }
    }

    private static void deleteQuietly(Path path) {
        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
        }
    }
}
