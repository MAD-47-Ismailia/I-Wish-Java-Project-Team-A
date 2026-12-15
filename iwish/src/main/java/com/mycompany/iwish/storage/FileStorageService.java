package com.mycompany.iwish.storage;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mycompany.iwish.server.TcpProtocol;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized server-side file storage, validation, and safe path resolution.
 *
 * Files are stored outside Java source and resource directories under:
 * <uploadsRoot>/
 *   ├── profile_pictures/
 *   ├── wishlist/
 *   ├── gift_videos/
 *   └── .tmp/
 */
public class FileStorageService {

    private static final long MAX_DRAIN_BYTES = 256L * 1024 * 1024;
    private static final String CONFIG_FILE = "server-storage.properties";
    private static final Gson GSON = new Gson();
    private static final FileStorageService DEFAULT_INSTANCE = new FileStorageService();

    private final Path uploadsRoot;
    private final Path tempRoot;
    private final FileAuthorizationDAO authorizationDAO;
    private final Map<String, Integer> recentUploadsByPath = new ConcurrentHashMap<>();

    public FileStorageService() {
        this(resolveConfiguredUploadsRoot(), new FileAuthorizationDAO());
    }

    public FileStorageService(Path uploadsRoot, FileAuthorizationDAO authorizationDAO) {
        this.uploadsRoot = uploadsRoot.toAbsolutePath().normalize();
        this.tempRoot = this.uploadsRoot.resolve(".tmp").normalize();
        this.authorizationDAO = authorizationDAO;
        ensureDirectories();
    }

    public static FileStorageService getInstance() {
        return DEFAULT_INSTANCE;
    }

    public Path getUploadsRoot() {
        return uploadsRoot;
    }

    /**
     * Stores an image selected by the server-side Admin UI using the same
     * validation, unique naming, and server-managed image directory as Client
     * wishlist image uploads. The returned path is safe to persist in Items.
     */
    public String storeCatalogImage(Path sourceFile) throws IOException {
        ensureDirectories();
        if (sourceFile == null || Files.isSymbolicLink(sourceFile)
                || !Files.isRegularFile(sourceFile, LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(sourceFile)) {
            throw new IOException("Please choose a readable image file.");
        }

        FileCategory category = FileCategory.WISHLIST;
        String extension = extractAndValidateExtension(sourceFile.getFileName().toString(), category);
        if (extension == null) {
            throw new IOException("Unsupported image type. Choose a PNG, JPG, JPEG, or GIF image.");
        }
        long sourceSize = Files.size(sourceFile);
        if (sourceSize <= 0) {
            throw new IOException("The selected image is empty.");
        }
        if (sourceSize > category.getMaxBytes()) {
            throw new IOException("The selected image exceeds the "
                    + formatSizeLimit(category.getMaxBytes()) + " limit.");
        }

        Path tempFile = tempRoot.resolve("catalog-" + UUID.randomUUID() + ".tmp");
        boolean moved = false;
        try {
            Files.copy(sourceFile, tempFile);
            long actualSize = Files.size(tempFile);
            if (actualSize <= 0 || actualSize != sourceSize) {
                throw new IOException("The selected image could not be copied completely.");
            }
            if (actualSize > category.getMaxBytes()) {
                throw new IOException("The selected image exceeds the "
                        + formatSizeLimit(category.getMaxBytes()) + " limit.");
            }
            if (!validateMagicBytes(tempFile, extension, category)) {
                throw new IOException("The selected file contents do not match a supported image format.");
            }

            String filename = UUID.randomUUID().toString() + "." + extension;
            Path target = resolveDestinationPath(category, filename);
            moveTempToTarget(tempFile, target);
            moved = true;
            return category.getFolderName() + "/" + filename;
        } finally {
            if (!moved) {
                deleteQuietly(tempFile);
            }
        }
    }

    public final void ensureDirectories() {
        try {
            Files.createDirectories(uploadsRoot);
            for (FileCategory category : FileCategory.values()) {
                Files.createDirectories(uploadsRoot.resolve(category.getFolderName()));
            }
            Files.createDirectories(tempRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize server uploads directory: " + uploadsRoot, ex);
        }
    }

    public static Path resolveConfiguredUploadsRoot() {
        String sysProp = System.getProperty("iwish.uploads.dir");
        if (sysProp != null && !sysProp.trim().isEmpty()) {
            return Paths.get(sysProp.trim()).toAbsolutePath().normalize();
        }
        String envVar = System.getenv("IWISH_UPLOADS_DIR");
        if (envVar != null && !envVar.trim().isEmpty()) {
            return Paths.get(envVar.trim()).toAbsolutePath().normalize();
        }
        Path propsPath = Paths.get(CONFIG_FILE);
        if (!Files.isRegularFile(propsPath)) {
            Path moduleProps = Paths.get("iwish", CONFIG_FILE);
            if (Files.isRegularFile(moduleProps)) {
                propsPath = moduleProps;
            }
        }
        if (Files.isRegularFile(propsPath)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(propsPath)) {
                props.load(in);
                String configured = props.getProperty("uploads.dir");
                if (configured != null && !configured.trim().isEmpty()) {
                    return Paths.get(configured.trim()).toAbsolutePath().normalize();
                }
            } catch (IOException ignored) {
            }
        }
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        Path serverModule = cwd.resolve("iwish");
        if (Files.isDirectory(serverModule) && Files.isRegularFile(serverModule.resolve("pom.xml"))) {
            return serverModule.resolve("uploads").toAbsolutePath().normalize();
        }
        return cwd.resolve("uploads").toAbsolutePath().normalize();
    }

    /**
     * Receives and validates an uploaded binary file stream using a temporary file
     * and atomic move to the final server-controlled destination.
     */
    public UploadOutcome handleUpload(
            Integer sessionUserId,
            String metadataJson,
            long payloadLength,
            DataInputStream in
    ) throws IOException {
        ensureDirectories();

        String rejectionReason = null;
        FileCategory category = null;
        String extension = null;
        Integer wishId = null;

        if (sessionUserId == null) {
            rejectionReason = "Please log in before uploading files.";
        } else {
            JsonObject meta;
            try {
                meta = parseObject(metadataJson);
            } catch (IllegalArgumentException ex) {
                rejectionReason = ex.getMessage();
                meta = null;
            }

            if (meta != null) {
                category = FileCategory.parse(getString(meta, "category"));
                if (category == null) {
                    rejectionReason = "Unsupported upload category.";
                } else {
                    String originalFilename = getString(meta, "originalFilename");
                    extension = extractAndValidateExtension(originalFilename, category);
                    if (extension == null) {
                        rejectionReason = "Unsupported file type for " + category.getFolderName() + ".";
                    } else if (payloadLength <= 0) {
                        rejectionReason = "Uploaded file is empty.";
                    } else if (payloadLength > category.getMaxBytes()) {
                        rejectionReason = "File exceeds the maximum allowed size ("
                                + formatSizeLimit(category.getMaxBytes()) + ").";
                    } else if (category == FileCategory.GIFT_VIDEO && meta.has("wishId") && !meta.get("wishId").isJsonNull()) {
                        try {
                            wishId = meta.get("wishId").getAsInt();
                        } catch (RuntimeException ex) {
                            rejectionReason = "Invalid wishId for gift video upload.";
                        }
                    }
                }
            }
        }

        if (rejectionReason == null && wishId != null && category == FileCategory.GIFT_VIDEO) {
            try {
                if (!authorizationDAO.isAuthorizedToUploadGiftVideo(sessionUserId, wishId)) {
                    rejectionReason = "You are not allowed to upload a gift video for this wish.";
                }
            } catch (SQLException ex) {
                rejectionReason = "Could not verify gift delivery permission.";
            }
        }

        if (rejectionReason != null) {
            if (payloadLength > MAX_DRAIN_BYTES) {
                throw new IOException("Upload rejected and payload too large to drain: " + payloadLength);
            }
            if (payloadLength > 0) {
                TcpProtocol.drainExact(in, payloadLength);
            }
            return UploadOutcome.error(rejectionReason);
        }

        Path tempFile = tempRoot.resolve("upload-" + UUID.randomUUID() + ".tmp");
        boolean moved = false;
        try {
            try (OutputStream fileOut = new BufferedOutputStream(Files.newOutputStream(tempFile), TcpProtocol.BUFFER_SIZE)) {
                TcpProtocol.copyExact(in, fileOut, payloadLength);
            }

            long actualSize = Files.size(tempFile);
            if (actualSize != payloadLength) {
                return UploadOutcome.error("File upload was incomplete.");
            }

            if (!validateMagicBytes(tempFile, extension, category)) {
                return UploadOutcome.error("File content does not match an allowed "
                        + category.getFolderName() + " format.");
            }

            String uniqueFilename = UUID.randomUUID().toString() + "." + extension;
            String relativePath = category.getFolderName() + "/" + uniqueFilename;
            Path targetFile = resolveDestinationPath(category, uniqueFilename);

            moveTempToTarget(tempFile, targetFile);
            moved = true;

            recentUploadsByPath.put(relativePath, sessionUserId);
            long lastModified = Files.getLastModifiedTime(targetFile).toMillis();
            String contentType = FileCategory.contentTypeForExtension(extension);

            return UploadOutcome.success(
                    "File uploaded successfully.",
                    relativePath,
                    category.name(),
                    uniqueFilename,
                    actualSize,
                    contentType,
                    lastModified
            );
        } finally {
            if (!moved) {
                deleteQuietly(tempFile);
            }
        }
    }

    /**
     * Validates authentication, safe relative path, authorization, and file existence
     * before streaming a download response.
     */
    public DownloadOutcome prepareDownload(Integer sessionUserId, String metadataJson) {
        if (sessionUserId == null) {
            return DownloadOutcome.error("Please log in before downloading files.");
        }

        JsonObject meta;
        try {
            meta = parseObject(metadataJson);
        } catch (IllegalArgumentException ex) {
            return DownloadOutcome.error(ex.getMessage());
        }

        String requestedPath = getString(meta, "path");
        SafePathResolution resolution = resolveSafeExistingPath(requestedPath);
        if (resolution == null) {
            return DownloadOutcome.error("Invalid file path.");
        }

        String relativePath = resolution.relativePath;
        Path filePath = resolution.absolutePath;
        FileCategory category = resolution.category;

        if (!Files.exists(filePath) || Files.isSymbolicLink(filePath) || !Files.isRegularFile(filePath)) {
            return DownloadOutcome.error("Requested file was not found.");
        }

        if (!isAuthorizedToDownload(sessionUserId, category, relativePath)) {
            return DownloadOutcome.error("You are not authorized to access this file.");
        }

        FileChannel downloadChannel = null;
        try {
            downloadChannel = FileChannel.open(filePath, StandardOpenOption.READ);
            long size = downloadChannel.size();
            long lastModified = Files.getLastModifiedTime(filePath).toMillis();
            String sha256 = sha256(downloadChannel);
            String filename = filePath.getFileName().toString();
            String ext = extractExtension(filename);
            String contentType = FileCategory.contentTypeForExtension(ext);

            Long cachedSize = getOptionalLong(meta, "cachedSize");
            Long cachedLastModified = getOptionalLong(meta, "cachedLastModified");
            String cachedSha256 = getString(meta, "cachedSha256");
            if (cachedSize != null && cachedLastModified != null
                    && cachedSize == size && cachedLastModified == lastModified
                    && sha256.equalsIgnoreCase(cachedSha256 == null ? "" : cachedSha256)) {
                downloadChannel.close();
                return DownloadOutcome.notModified(relativePath, category.name(), filename, size, contentType, lastModified, sha256);
            }

            downloadChannel.position(0);
            InputStream stream = Channels.newInputStream(downloadChannel);
            downloadChannel = null;
            return DownloadOutcome.ready(filePath, relativePath, category.name(), filename, size,
                    contentType, lastModified, sha256, stream);
        } catch (IOException ex) {
            return DownloadOutcome.error("Could not read requested file.");
        } finally {
            if (downloadChannel != null) {
                try { downloadChannel.close(); } catch (IOException ignored) { }
            }
        }
    }

    private static String sha256(FileChannel channel) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            ByteBuffer buffer = ByteBuffer.allocate(TcpProtocol.BUFFER_SIZE);
            channel.position(0);
            while (channel.read(buffer) != -1) {
                buffer.flip();
                digest.update(buffer);
                buffer.clear();
            }
            channel.position(0);
            StringBuilder result = new StringBuilder(64);
            for (byte value : digest.digest()) {
                result.append(String.format(Locale.ROOT, "%02x", value & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    /**
     * Checks whether a relative path is a valid stored file on the server in the expected category.
     */
    public boolean existsInCategory(String relativePath, FileCategory expectedCategory) {
        SafePathResolution resolution = resolveSafeExistingPath(relativePath);
        if (resolution == null || resolution.category != expectedCategory) {
            return false;
        }
        return Files.isRegularFile(resolution.absolutePath) && !Files.isSymbolicLink(resolution.absolutePath);
    }

    /**
     * Deletes a stored file only if it is inside managed uploads and no DB record references it.
     */
    public boolean deleteIfUnreferenced(String relativePath) {
        SafePathResolution resolution = resolveSafeExistingPath(relativePath);
        if (resolution == null) {
            return false;
        }
        try {
            if (authorizationDAO.isStoredPathReferenced(resolution.relativePath)) {
                return false;
            }
            return Files.deleteIfExists(resolution.absolutePath);
        } catch (SQLException | IOException ex) {
            return false;
        }
    }

    private boolean isAuthorizedToDownload(int userId, FileCategory category, String relativePath) {
        Integer uploaderId = recentUploadsByPath.get(relativePath);
        if (uploaderId != null && uploaderId == userId) {
            return true;
        }
        try {
            switch (category) {
                case PROFILE_PICTURE:
                    return authorizationDAO.isAuthorizedForProfilePicture(userId, relativePath);
                case WISHLIST:
                    return authorizationDAO.isAuthorizedForWishlistImage(userId, relativePath);
                case GIFT_VIDEO:
                    return authorizationDAO.isAuthorizedForGiftVideo(userId, relativePath);
                default:
                    return false;
            }
        } catch (SQLException ex) {
            return false;
        }
    }

    public SafePathResolution resolveSafeExistingPath(String requestedPath) {
        if (requestedPath == null) {
            return null;
        }
        String clean = requestedPath.trim().replace('\\', '/');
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
        String folder = parts[0];
        String filename = parts[1];
        if (filename.isEmpty() || ".".equals(filename) || "..".equals(filename)) {
            return null;
        }
        FileCategory category = FileCategory.fromFolderName(folder);
        if (category == null) {
            return null;
        }

        Path categoryDir = uploadsRoot.resolve(category.getFolderName()).normalize();
        Path resolved = categoryDir.resolve(filename).normalize();
        if (!resolved.startsWith(categoryDir) || resolved.equals(categoryDir)) {
            return null;
        }
        return new SafePathResolution(category, category.getFolderName() + "/" + filename, resolved);
    }

    private Path resolveDestinationPath(FileCategory category, String filename) throws IOException {
        Path categoryDir = uploadsRoot.resolve(category.getFolderName()).normalize();
        Files.createDirectories(categoryDir);
        Path target = categoryDir.resolve(filename).normalize();
        if (!target.startsWith(categoryDir)) {
            throw new IOException("Invalid destination path.");
        }
        return target;
    }

    private static void moveTempToTarget(Path tempFile, Path targetFile) throws IOException {
        try {
            Files.move(tempFile, targetFile, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(tempFile, targetFile);
        }
    }

    private static String extractAndValidateExtension(String originalFilename, FileCategory category) {
        if (originalFilename == null) {
            return null;
        }
        String baseName = originalFilename.trim();
        int slash = Math.max(baseName.lastIndexOf('/'), baseName.lastIndexOf('\\'));
        if (slash >= 0) {
            baseName = baseName.substring(slash + 1);
        }
        String ext = extractExtension(baseName);
        if (ext == null || !category.isAllowedExtension(ext)) {
            return null;
        }
        return ext;
    }

    private static String extractExtension(String filename) {
        if (filename == null) {
            return null;
        }
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            return null;
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * Validates actual file header magic bytes against the claimed extension.
     */
    private static boolean validateMagicBytes(Path file, String ext, FileCategory category) throws IOException {
        byte[] header = new byte[16];
        int read;
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            read = in.read(header);
        }
        if (read < 4) {
            return false;
        }

        if (category == FileCategory.PROFILE_PICTURE || category == FileCategory.WISHLIST) {
            if ("png".equals(ext)) {
                return read >= 8
                        && (header[0] & 0xFF) == 0x89
                        && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                        && header[4] == 0x0D && header[5] == 0x0A
                        && header[6] == 0x1A && header[7] == 0x0A;
            }
            if ("jpg".equals(ext) || "jpeg".equals(ext)) {
                return (header[0] & 0xFF) == 0xFF
                        && (header[1] & 0xFF) == 0xD8
                        && (header[2] & 0xFF) == 0xFF;
            }
            if ("gif".equals(ext)) {
                return header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
            }
            return false;
        }

        if (category == FileCategory.GIFT_VIDEO) {
            if ("mp4".equals(ext) || "m4v".equals(ext) || "mov".equals(ext)) {
                if (read < 8) {
                    return false;
                }
                String box = new String(header, 4, 4, java.nio.charset.StandardCharsets.US_ASCII);
                return "ftyp".equals(box)
                        || "moov".equals(box)
                        || "mdat".equals(box)
                        || "wide".equals(box)
                        || "free".equals(box)
                        || "skip".equals(box)
                        || "pnot".equals(box);
            }
            if ("avi".equals(ext)) {
                return read >= 12
                        && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                        && header[8] == 'A' && header[9] == 'V' && header[10] == 'I' && header[11] == ' ';
            }
            if ("webm".equals(ext)) {
                return (header[0] & 0xFF) == 0x1A
                        && (header[1] & 0xFF) == 0x45
                        && (header[2] & 0xFF) == 0xDF
                        && (header[3] & 0xFF) == 0xA3;
            }
            return false;
        }
        return false;
    }

    private static JsonObject parseObject(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("Missing transfer metadata.");
        }
        try {
            JsonElement element = JsonParser.parseString(json);
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException("Invalid transfer metadata format.");
            }
            return element.getAsJsonObject();
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("Invalid transfer metadata JSON.");
        }
    }

    private static String getString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        return obj.get(key).getAsString();
    }

    private static Long getOptionalLong(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        try {
            return obj.get(key).getAsLong();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static String formatSizeLimit(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return (bytes / (1024L * 1024L)) + " MB";
        }
        if (bytes >= 1024L) {
            return (bytes / 1024L) + " KB";
        }
        return bytes + " bytes";
    }

    private static void deleteQuietly(Path path) {
        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
        }
    }

    public static final class SafePathResolution {
        public final FileCategory category;
        public final String relativePath;
        public final Path absolutePath;

        private SafePathResolution(FileCategory category, String relativePath, Path absolutePath) {
            this.category = category;
            this.relativePath = relativePath;
            this.absolutePath = absolutePath;
        }
    }

    public static final class UploadOutcome {
        private final boolean success;
        private final String message;
        private final String path;
        private final String category;
        private final String filename;
        private final long size;
        private final String contentType;
        private final long lastModified;

        private UploadOutcome(
                boolean success,
                String message,
                String path,
                String category,
                String filename,
                long size,
                String contentType,
                long lastModified
        ) {
            this.success = success;
            this.message = message;
            this.path = path;
            this.category = category;
            this.filename = filename;
            this.size = size;
            this.contentType = contentType;
            this.lastModified = lastModified;
        }

        public static UploadOutcome success(
                String message,
                String path,
                String category,
                String filename,
                long size,
                String contentType,
                long lastModified
        ) {
            return new UploadOutcome(true, message, path, category, filename, size, contentType, lastModified);
        }

        public static UploadOutcome error(String message) {
            return new UploadOutcome(false, message, null, null, null, 0L, null, 0L);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getPath() {
            return path;
        }

        public String getMessage() {
            return message;
        }

        public String toMetadataJson() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("success", success);
            map.put("message", message);
            if (success) {
                map.put("path", path);
                map.put("category", category);
                map.put("filename", filename);
                map.put("size", size);
                map.put("contentType", contentType);
                map.put("lastModified", lastModified);
            }
            return GSON.toJson(map);
        }
    }

    public static final class DownloadOutcome {
        private final boolean success;
        private final boolean notModified;
        private final String message;
        private final Path filePath;
        private final String relativePath;
        private final String category;
        private final String filename;
        private final long size;
        private final String contentType;
        private final long lastModified;
        private final String sha256;
        private final InputStream stream;

        private DownloadOutcome(
                boolean success,
                boolean notModified,
                String message,
                Path filePath,
                String relativePath,
                String category,
                String filename,
                long size,
                String contentType,
                long lastModified,
                String sha256,
                InputStream stream
        ) {
            this.success = success;
            this.notModified = notModified;
            this.message = message;
            this.filePath = filePath;
            this.relativePath = relativePath;
            this.category = category;
            this.filename = filename;
            this.size = size;
            this.contentType = contentType;
            this.lastModified = lastModified;
            this.sha256 = sha256;
            this.stream = stream;
        }

        public static DownloadOutcome ready(
                Path filePath,
                String relativePath,
                String category,
                String filename,
                long size,
                String contentType,
                long lastModified,
                String sha256,
                InputStream stream
        ) {
            return new DownloadOutcome(true, false, "File ready.", filePath, relativePath, category, filename, size, contentType, lastModified, sha256, stream);
        }

        public static DownloadOutcome notModified(
                String relativePath,
                String category,
                String filename,
                long size,
                String contentType,
                long lastModified,
                String sha256
        ) {
            return new DownloadOutcome(true, true, "Cached file is up to date.", null, relativePath, category, filename, size, contentType, lastModified, sha256, null);
        }

        public static DownloadOutcome error(String message) {
            return new DownloadOutcome(false, false, message, null, null, null, null, 0L, null, 0L, null, null);
        }

        public boolean isSuccess() {
            return success;
        }

        public boolean isNotModified() {
            return notModified;
        }

        public Path getFilePath() {
            return filePath;
        }

        public long getSize() {
            return size;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public String getSha256() {
            return sha256;
        }

        public String getMessage() {
            return message;
        }

        public InputStream getStream() {
            return stream;
        }

        public String toMetadataJson() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("success", success);
            map.put("message", message);
            if (success) {
                map.put("notModified", notModified);
                map.put("path", relativePath);
                map.put("category", category);
                map.put("filename", filename);
                map.put("size", size);
                map.put("contentType", contentType);
                map.put("lastModified", lastModified);
                map.put("sha256", sha256);
            }
            return GSON.toJson(map);
        }
    }
}
