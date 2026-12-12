package com.mycompany.iwish.client.utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.DirectoryStream;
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
    private static final System.Logger LOG = System.getLogger(ClientCacheManager.class.getName());

    private final Path cacheRoot;
    private final Path tempRoot;
    private final Path metaRoot;
    private final Map<Path, Integer> activeMediaCounts = new ConcurrentHashMap<>();

    public static final class CacheMetadata {
        public final long size;
        public final long lastModified;
        public final String sha256;

        public CacheMetadata(long size, long lastModified, String sha256) {
            this.size = size;
            this.lastModified = lastModified;
            this.sha256 = sha256;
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
        cleanStaleTempFiles();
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
        return getCachedFileIfValid(relativePath, false);
    }

    public Path getCachedFileIfValid(String relativePath, boolean acquireForPlayback) {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null) {
            return null;
        }
        Path file = target.targetFile;
        synchronized (lockFor(file)) {
        try {
            if (!Files.isRegularFile(file)) {
                return null;
            }
            long actualSize = Files.size(file);
            if (actualSize <= 0) {
                LOG.log(System.Logger.Level.WARNING,
                        "Rejecting empty cached media file: {0}", file);
                if (!isActivelyPlaying(file)) {
                    deleteQuietly(file);
                }
                return null;
            }
            CacheMetadata meta = readMetadata(target.metaFile);
            String actualSha256 = sha256(file);
            if (meta == null || meta.size <= 0 || actualSize != meta.size
                    || meta.sha256 == null || !meta.sha256.equalsIgnoreCase(actualSha256)) {
                LOG.log(System.Logger.Level.WARNING,
                        "Rejecting cached media with missing or mismatched integrity metadata: file={0}, "
                        + "actualBytes={1}, expectedBytes={2}, actualSha256={3}, expectedSha256={4}",
                        file, actualSize, meta == null ? "missing" : meta.size, actualSha256,
                        meta == null ? "missing" : meta.sha256);
                if (!isActivelyPlaying(file)) {
                    deleteQuietly(file);
                    deleteQuietly(target.metaFile);
                }
                return null;
            }
            if (acquireForPlayback) activeMediaCounts.merge(file.toAbsolutePath().normalize(), 1, Integer::sum);
            return file;
        } catch (IOException ex) {
            LOG.log(System.Logger.Level.WARNING,
                    "Could not validate cached media {0}: {1}", file, ex.getMessage());
            return null;
        }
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
        return commitToCache(relativePath, tempFile, expectedSize, serverLastModified, sha256(tempFile));
    }

    public Path commitToCache(String relativePath, Path tempFile, long expectedSize,
            long serverLastModified, String expectedSha256) throws IOException {
        return commitToCache(relativePath, tempFile, expectedSize, serverLastModified, expectedSha256, false);
    }

    public Path commitToCache(String relativePath, Path tempFile, long expectedSize,
            long serverLastModified, String expectedSha256, boolean acquireForPlayback) throws IOException {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null) {
            throw new IOException("Invalid cache path: " + relativePath);
        }
        ensureDirectories();
        synchronized (lockFor(target.targetFile)) {
            String actualSha256 = sha256(tempFile);
            if (expectedSize <= 0 || Files.size(tempFile) != expectedSize
                    || expectedSha256 == null || !expectedSha256.equalsIgnoreCase(actualSha256)) {
                throw new IOException("Downloaded file integrity check failed.");
            }
            if (isActivelyPlaying(target.targetFile)) {
                throw new IOException("The cached video is currently in use and cannot be replaced.");
            }
            moveReplacing(tempFile, target.targetFile);
            writeMetadata(target.metaFile, Files.size(target.targetFile), serverLastModified, actualSha256);
            if (acquireForPlayback) {
                activeMediaCounts.merge(target.targetFile.toAbsolutePath().normalize(), 1, Integer::sum);
            }
        }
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
        synchronized (lockFor(target.targetFile)) {
        if (isActivelyPlaying(target.targetFile)) {
            return;
        }
        try {
            ensureDirectories();
            tempFile = createTempFile("seed", ".tmp");
            Files.copy(sourceFile.toPath(), tempFile, StandardCopyOption.REPLACE_EXISTING);
            moveReplacing(tempFile, target.targetFile);
            writeMetadata(target.metaFile, Files.size(target.targetFile), serverLastModified,
                    sha256(target.targetFile));
        } catch (IOException ex) {
            LOG.log(System.Logger.Level.WARNING,
                    "Could not cache uploaded media at {0}: {1}", target.targetFile, ex.getMessage());
            deleteQuietly(tempFile);
        }
        }
    }

    public void invalidate(String relativePath) {
        SafeCacheTarget target = resolveTarget(relativePath);
        if (target == null) {
            return;
        }
        synchronized (lockFor(target.targetFile)) {
        if (isActivelyPlaying(target.targetFile)) return;
        deleteQuietly(target.targetFile);
        deleteQuietly(target.metaFile);
        }
    }

    public void acquireActiveMedia(Path cachedFile) {
        if (cachedFile == null) {
            return;
        }
        Path normalized = cachedFile.toAbsolutePath().normalize();
        synchronized (lockFor(normalized)) {
            activeMediaCounts.merge(normalized, 1, Integer::sum);
        }
    }

    public void releaseActiveMedia(Path cachedFile) {
        if (cachedFile == null) {
            return;
        }
        Path normalized = cachedFile.toAbsolutePath().normalize();
        synchronized (lockFor(normalized)) {
            activeMediaCounts.computeIfPresent(normalized, (k, count) -> count <= 1 ? null : count - 1);
        }
    }

    public boolean isActivelyPlaying(Path cachedFile) {
        if (cachedFile == null) {
            return false;
        }
        Path normalized = cachedFile.toAbsolutePath().normalize();
        synchronized (lockFor(normalized)) {
            Integer count = activeMediaCounts.get(normalized);
            return count != null && count > 0;
        }
    }

    public boolean hasActiveMedia() {
        return !activeMediaCounts.isEmpty();
    }

    private final Map<Path, Object> mediaLocks = new ConcurrentHashMap<>();

    private Object lockFor(Path path) {
        return mediaLocks.computeIfAbsent(path.toAbsolutePath().normalize(), ignored -> new Object());
    }

    public static String sha256(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
            StringBuilder result = new StringBuilder(64);
            for (byte value : digest.digest()) {
                result.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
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
            return new CacheMetadata(size, lastModified, props.getProperty("sha256"));
        } catch (IOException | NumberFormatException ex) {
            LOG.log(System.Logger.Level.WARNING,
                    "Could not read cache metadata {0}: {1}", metaFile, ex.getMessage());
            return null;
        }
    }

    private void cleanStaleTempFiles() {
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(tempRoot)) {
            for (Path entry : entries) {
                if (Files.isRegularFile(entry)) {
                    deleteQuietly(entry);
                }
            }
        } catch (IOException ex) {
            LOG.log(System.Logger.Level.WARNING,
                    "Could not clean stale cache temporary files: {0}", ex.getMessage());
        }
    }

    private static void writeMetadata(Path metaFile, long size, long lastModified, String sha256) throws IOException {
        if (metaFile == null) {
            throw new IOException("Cache metadata destination is missing.");
        }
        Properties props = new Properties();
        props.setProperty("size", String.valueOf(size));
        props.setProperty("lastModified", String.valueOf(lastModified));
        props.setProperty("sha256", sha256);
        Path tempMetadata = metaFile.resolveSibling(metaFile.getFileName()
                + ".tmp-" + UUID.randomUUID());
        try {
            Files.createDirectories(metaFile.getParent());
            try (OutputStream out = Files.newOutputStream(tempMetadata)) {
                props.store(out, null);
            }
            moveReplacing(tempMetadata, metaFile);
        } finally {
            deleteQuietly(tempMetadata);
        }
    }

    private static void deleteQuietly(Path path) {
        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ex) {
                LOG.log(System.Logger.Level.WARNING,
                        "Could not remove incomplete cache file {0}: {1}", path, ex.getMessage());
            }
        }
    }
}
