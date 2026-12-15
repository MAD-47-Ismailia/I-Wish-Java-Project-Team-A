package com.mycompany.iwish.client.notifications;

import com.mycompany.iwish.client.App;
import com.mycompany.iwish.client.utils.ClientCacheManager;
import com.mycompany.iwish.client.utils.FileTransferException;
import com.mycompany.iwish.client.utils.FileTransferService;
import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.wishlist.GiftApi;
import com.mycompany.iwish.client.wishlist.WishlistApiException;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Existing gift reveal screen, with video download/cache and playback hosted by
 * JavaFX MediaPlayer.
 */
public class GiftRevealController {

    private static final String DEFAULT_RETURN_ROUTE = "/com/mycompany/iwish/client/notifications/Notifications.fxml";
    private static final System.Logger LOG = System.getLogger(GiftRevealController.class.getName());
    private static int pendingWishId;
    private static String pendingReturnRoute;
    private static String pendingVideoPath;
    private static GiftRevealController activeController;

    @FXML
    private StackPane imagePanel;
    @FXML
    private ImageView giftImage;
    @FXML
    private Label giftTitleLabel;
    @FXML
    private Label avatarOneLabel;
    @FXML
    private Label avatarTwoLabel;
    @FXML
    private Label fromLabel;
    @FXML
    private Label noteTitleLabel;
    @FXML
    private Label noteTextLabel;
    @FXML
    private Label currentTimeLabel;
    @FXML
    private Label durationLabel;
    @FXML
    private StackPane videoArea;
    @FXML
    private MediaView mediaView;
    @FXML
    private Label mediaPlaceholderLabel;
    @FXML
    private Label mediaErrorLabel;
    @FXML
    private Button playPauseButton;
    @FXML
    private Button muteButton;
    @FXML
    private Slider timelineSlider;
    @FXML
    private Slider volumeSlider;

    private int wishId;
    private Media media;
    private MediaPlayer mediaPlayer;
    private Path activeCachedVideoPath;
    private String currentServerVideoPath;
    private String currentLocalVideoPath;
    private String currentPlaybackRequestId;
    private boolean disposed;
    private boolean playbackFailureHandled;
    private double lastNonZeroVolume = 0.8;

    public static void open(int wishId, String returnRoute) {
        open(wishId, null, returnRoute);
    }

    /**
     * Opens this existing screen with the already selected Wish video path.
     */
    public static void open(int wishId, String videoPath, String returnRoute) {
        pendingWishId = wishId;
        pendingVideoPath = videoPath;
        pendingReturnRoute = returnRoute;
        try {
            App.setRootResource("/com/mycompany/iwish/client/notifications/GiftReveal.fxml");
        } catch (Exception e) {
            System.getLogger(GiftRevealController.class.getName()).log(
                    System.Logger.Level.ERROR, "Gift reveal screen could not be opened", e);
        }
    }

    @FXML
    private void initialize() {
        activeController = this;
        disposed = false;
        Rectangle clip = new Rectangle();
        clip.setArcWidth(48);
        clip.setArcHeight(48);
        clip.widthProperty().bind(imagePanel.widthProperty());
        clip.heightProperty().bind(imagePanel.heightProperty());
        imagePanel.setClip(clip);

        mediaView.fitWidthProperty().bind(videoArea.widthProperty());
        mediaView.fitHeightProperty().bind(videoArea.heightProperty());
        mediaView.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (oldScene != null && newScene == null) {
                disposed = true;
                disposeMedia();
                if (activeController == this) {
                    activeController = null;
                }
            }
        });
        timelineSlider.valueChangingProperty().addListener((observable, wasChanging, isChanging) -> {
            if (!isChanging) {
                seekToSliderPosition();
            }
        });
        timelineSlider.setOnMouseReleased(event -> seekToSliderPosition());
        timelineSlider.setOnKeyReleased(event -> seekToSliderPosition());
        volumeSlider.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (mediaPlayer != null) {
                mediaPlayer.setVolume(newValue.doubleValue() / 100.0);
            }
            muteButton.setText(newValue.doubleValue() <= 0.0 ? "🔇" : "🔊");
        });

        wishId = pendingWishId;
        loadExistingRevealCopy();
        String videoPath = pendingVideoPath;
        pendingVideoPath = null;

        playPauseButton.setDisable(true);
        mediaPlaceholderLabel.setText("Loading your gift video…");
        mediaPlaceholderLabel.setVisible(true);
        mediaPlaceholderLabel.setManaged(true);

        if (wishId > 0) {
            GiftApi.getGiftReveal(wishId).whenComplete((reveal, error) -> Platform.runLater(() -> {
                if (disposed) {
                    return;
                }
                if (error != null) {
                    if (videoPath != null && !videoPath.trim().isEmpty()) {
                        downloadAndPlayVideo(videoPath);
                        return;
                    }
                    Throwable cause = error instanceof CompletionException && error.getCause() != null
                            ? error.getCause() : error;
                    String message = cause instanceof WishlistApiException
                            ? ((WishlistApiException) cause).getUserMessage("gift video")
                            : "Could not retrieve the gift video.";
                    showMediaError(message);
                    return;
                }
                if (reveal != null) {
                    applyRevealDetails(reveal);
                }
                String resolvedVideoPath = (videoPath != null && !videoPath.trim().isEmpty())
                        ? videoPath
                        : (reveal != null ? reveal.videoPath : null);
                downloadAndPlayVideo(resolvedVideoPath);
            }));
        } else {
            downloadAndPlayVideo(videoPath);
        }
    }

    private void applyRevealDetails(GiftApi.GiftRevealData reveal) {
        if (reveal.itemName != null && !reveal.itemName.isBlank()) {
            giftTitleLabel.setText(reveal.itemName);
        }
        if (reveal.deliveredBy != null && !reveal.deliveredBy.isBlank()) {
            noteTitleLabel.setText("A note from " + reveal.deliveredBy);
        }
        if (reveal.message != null && !reveal.message.isBlank()) {
            noteTextLabel.setText(reveal.message);
        }
        List<String> contributors = reveal.contributors;
        if (contributors != null && !contributors.isEmpty()) {
            fromLabel.setText("With love from " + String.join(" & ", contributors));
            avatarOneLabel.setText(initials(contributors.get(0)));
            avatarTwoLabel.setText(contributors.size() > 1 ? initials(contributors.get(1)) : "♥");
        } else if (reveal.deliveredBy != null && !reveal.deliveredBy.isBlank()) {
            fromLabel.setText("With love from " + reveal.deliveredBy);
            avatarOneLabel.setText(initials(reveal.deliveredBy));
            avatarTwoLabel.setText("♥");
        }
        if (reveal.imagePath != null && !reveal.imagePath.isBlank()) {
            MediaLoader.loadImageAsync(reveal.imagePath, giftImage);
        }
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "♥";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.length() == 0 ? "♥" : sb.toString();
    }

    private void loadExistingRevealCopy() {
        giftTitleLabel.setText("Your gift is here");
        avatarOneLabel.setText("♥");
        avatarTwoLabel.setText("♥");
        fromLabel.setText("A gift from your people");
        noteTitleLabel.setText("A note for you");
        noteTextLabel.setText("Enjoy this little surprise, sent with love.");
        currentTimeLabel.setText("0:00");
        durationLabel.setText("0:00");
    }

    private void downloadAndPlayVideo(String videoPath) {
        if (disposed) {
            return;
        }
        if (videoPath == null || videoPath.trim().isEmpty()) {
            showMediaError("A gift was delivered, but no video is attached.");
            return;
        }
        String trimmed = videoPath.trim();
        String requestId = UUID.randomUUID().toString();
        currentPlaybackRequestId = requestId;
        currentServerVideoPath = trimmed;
        LOG.log(System.Logger.Level.INFO,
                "Gift video playback requested: requestId={0}, serverPath={1}, serverRelative={2}, "
                + "otherPlaybackActive={3}", requestId, trimmed,
                ClientCacheManager.isServerRelativePath(trimmed),
                ClientCacheManager.getInstance().hasActiveMedia() || mediaPlayer != null);

        if (!ClientCacheManager.isServerRelativePath(trimmed)) {
            loadVideo(trimmed, null, requestId);
            return;
        }

        mediaPlaceholderLabel.setText("Downloading your gift video…");
        mediaPlaceholderLabel.setVisible(true);
        mediaPlaceholderLabel.setManaged(true);

        FileTransferService.getOrDownloadFileForPlayback(trimmed, requestId).whenComplete((cachedFile, error) -> Platform.runLater(() -> {
            if (disposed || !requestId.equals(currentPlaybackRequestId)) {
                if (cachedFile != null) ClientCacheManager.getInstance().releaseActiveMedia(cachedFile);
                return;
            }
            if (error != null || cachedFile == null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause() : error;
                String message = cause instanceof FileTransferException
                        ? cause.getMessage()
                        : "Could not download the gift video.";
                showMediaError(message);
                return;
            }
            try {
                LOG.log(System.Logger.Level.INFO,
                        "Gift video verified for playback: requestId={0}, serverPath={1}, cachePath={2}, "
                        + "bytes={3}, sha256={4}", requestId, trimmed, cachedFile,
                        java.nio.file.Files.size(cachedFile), ClientCacheManager.sha256(cachedFile));
            } catch (java.io.IOException ex) {
                ClientCacheManager.getInstance().releaseActiveMedia(cachedFile);
                showMediaError("Could not verify the downloaded gift video.");
                LOG.log(System.Logger.Level.WARNING,
                        "Playback integrity recheck failed: requestId=" + requestId, ex);
                return;
            }
            loadVideo(cachedFile.toAbsolutePath().toString(), cachedFile, requestId);
        }));
    }

    private void loadVideo(String localOrUriPath, Path cachedFile, String requestId) {
        if (disposed || !requestId.equals(currentPlaybackRequestId)) {
            if (cachedFile != null) ClientCacheManager.getInstance().releaseActiveMedia(cachedFile);
            return;
        }
        if (localOrUriPath == null || localOrUriPath.trim().isEmpty()) {
            showMediaError("A gift was delivered, but no video is attached.");
            return;
        }
        disposeMedia();
        playbackFailureHandled = false;
        currentLocalVideoPath = localOrUriPath;
        try {
            if (cachedFile != null) {
                activeCachedVideoPath = cachedFile;
            }
            String uri = toMediaUri(localOrUriPath.trim());
            long initializationStarted = System.nanoTime();
            LOG.log(System.Logger.Level.INFO,
                    "Initializing gift video media: requestId={0}, serverPath={1}, localPath={2}, "
                    + "extension={3}, mediaUri={4}",
                    requestId, currentServerVideoPath, currentLocalVideoPath,
                    new File(localOrUriPath).getName(), uri);
            Media requestedMedia = new Media(uri);
            media = requestedMedia;
            requestedMedia.errorProperty().addListener((observable, previous, error) -> {
                if (error != null) {
                    Platform.runLater(() -> {
                        if (disposed || media != requestedMedia || !requestId.equals(currentPlaybackRequestId)) {
                            return;
                        }
                        handleMediaPlaybackFailure(error);
                    });
                }
            });
            MediaPlayer requestedPlayer = new MediaPlayer(requestedMedia);
            mediaPlayer = requestedPlayer;
            int playerId = System.identityHashCode(requestedPlayer);
            LOG.log(System.Logger.Level.INFO,
                    "Gift video MediaPlayer created: requestId={0}, playerId={1}, initMs={2}",
                    requestId, playerId, (System.nanoTime() - initializationStarted) / 1_000_000L);
            requestedPlayer.statusProperty().addListener((observable, previous, status) -> {
                if (disposed || mediaPlayer != requestedPlayer
                        || !requestId.equals(currentPlaybackRequestId)) return;
                    LOG.log(System.Logger.Level.INFO,
                            "Gift video player status: requestId={0}, playerId={1}, serverPath={2}, "
                            + "previous={3}, current={4}",
                            requestId, playerId, currentServerVideoPath, previous, status);
            });
            mediaView.setMediaPlayer(requestedPlayer);
            mediaView.setPreserveRatio(true);
            requestedPlayer.setVolume(volumeSlider.getValue() / 100.0);
            requestedPlayer.setOnReady(() -> {
                if (disposed || mediaPlayer != requestedPlayer || !requestId.equals(currentPlaybackRequestId)
                        || requestedPlayer.getStatus() != MediaPlayer.Status.READY) {
                    return;
                }
                LOG.log(System.Logger.Level.INFO,
                        "Gift video player ready: requestId={0}, playerId={1}, serverPath={2}, localPath={3}",
                        requestId, playerId, currentServerVideoPath, localOrUriPath);
                Duration duration = requestedPlayer.getTotalDuration();
                double seconds = duration == null || duration.isUnknown() ? 0 : duration.toSeconds();
                timelineSlider.setMin(0);
                timelineSlider.setMax(Math.max(0.1, seconds));
                durationLabel.setText(formatTime(seconds));
                mediaPlaceholderLabel.setVisible(false);
                mediaPlaceholderLabel.setManaged(false);
                mediaErrorLabel.setVisible(false);
                mediaErrorLabel.setManaged(false);
                playPauseButton.setDisable(false);
                requestedPlayer.currentTimeProperty().addListener((observable, oldTime, newTime) -> {
                    currentTimeLabel.setText(formatTime(newTime.toSeconds()));
                    if (!timelineSlider.isValueChanging()) {
                        timelineSlider.setValue(newTime.toSeconds());
                    }
                });
                requestedPlayer.setOnEndOfMedia(() -> {
                    if (disposed || mediaPlayer != requestedPlayer
                            || !requestId.equals(currentPlaybackRequestId)) return;
                    playPauseButton.setText("▶");
                    timelineSlider.setValue(0);
                });
                requestedPlayer.play();
                LOG.log(System.Logger.Level.INFO,
                        "Gift video playback started: requestId={0}, playerId={1}", requestId, playerId);
                playPauseButton.setText("❚❚");
            });
            requestedPlayer.setOnError(() -> {
                if (disposed || mediaPlayer != requestedPlayer || !requestId.equals(currentPlaybackRequestId)) {
                    return;
                }
                handleMediaPlaybackFailure(requestedPlayer.getError());
            });
        } catch (RuntimeException ex) {
            LOG.log(System.Logger.Level.WARNING,
                    "Could not initialize gift video: serverPath=" + currentServerVideoPath
                    + ", localPath=" + localOrUriPath, ex);
            if (ex instanceof MediaException) {
                handleMediaPlaybackFailure((MediaException) ex);
            } else {
                playbackFailureHandled = true;
                showMediaError("Could not open this video. The file may be incomplete or use an unsupported format.");
            }
        }
    }

    private void handleMediaPlaybackFailure(MediaException error) {
        if (disposed || playbackFailureHandled) {
            return;
        }
        playbackFailureHandled = true;
        String serverPath = currentServerVideoPath;
        String type = error == null || error.getType() == null ? "UNKNOWN" : error.getType().toString();
        String technicalMessage = error == null ? "No error details supplied." : error.getMessage();
        LOG.log(System.Logger.Level.WARNING,
                "Gift video playback failed: requestId={0}, playerId={1}, serverPath={2}, localPath={3}, "
                + "cachePath={4}, status={5}, errorType={6}, errorMessage={7}",
                currentPlaybackRequestId, mediaPlayer == null ? null : System.identityHashCode(mediaPlayer),
                serverPath, currentLocalVideoPath, activeCachedVideoPath,
                mediaPlayer == null ? null : mediaPlayer.getStatus(),
                type, technicalMessage);
        showMediaError("Could not play this gift video. Please try again later.");
        if (serverPath != null && ClientCacheManager.isServerRelativePath(serverPath)) {
            ClientCacheManager.getInstance().invalidate(serverPath);
        }
    }

    private String toMediaUri(String path) {
        if (path.startsWith("file:") || path.startsWith("http://") || path.startsWith("https://")) {
            return path;
        }
        return new File(path).toURI().toString();
    }

    @FXML
    private void onPlay() {
        if (mediaPlayer == null) {
            return;
        }
        if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            mediaPlayer.pause();
            playPauseButton.setText("▶");
        } else {
            if (mediaPlayer.getStatus() != MediaPlayer.Status.READY
                    && mediaPlayer.getStatus() != MediaPlayer.Status.PAUSED
                    && mediaPlayer.getStatus() != MediaPlayer.Status.STOPPED) {
                return;
            }
            if (mediaPlayer.getStatus() == MediaPlayer.Status.STOPPED) {
                mediaPlayer.seek(Duration.ZERO);
            }
            mediaPlayer.play();
            playPauseButton.setText("❚❚");
        }
    }

    @FXML
    private void onToggleMute() {
        if (volumeSlider.getValue() > 0) {
            lastNonZeroVolume = volumeSlider.getValue() / 100.0;
            volumeSlider.setValue(0);
        } else {
            volumeSlider.setValue(lastNonZeroVolume * 100.0);
        }
    }

    private void seekToSliderPosition() {
        if (mediaPlayer != null && mediaPlayer.getStatus() != MediaPlayer.Status.UNKNOWN) {
            mediaPlayer.seek(Duration.seconds(timelineSlider.getValue()));
        }
    }

    private String formatTime(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            seconds = 0;
        }
        int total = (int) seconds;
        return String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60);
    }

    private void showMediaError(String message) {
        mediaPlaceholderLabel.setVisible(false);
        mediaPlaceholderLabel.setManaged(false);
        mediaErrorLabel.setText(message == null || message.trim().isEmpty()
                ? "Could not load or play this video." : message);
        mediaErrorLabel.setVisible(true);
        mediaErrorLabel.setManaged(true);
        playPauseButton.setDisable(true);
        playPauseButton.setText("▶");
        disposeMedia();
    }

    private void disposeMedia() {
        MediaPlayer oldPlayer = mediaPlayer;
        mediaPlayer = null;
        if (mediaView != null) {
            mediaView.setMediaPlayer(null);
        }
        if (oldPlayer != null) {
            oldPlayer.stop();
            oldPlayer.dispose();
        }
        media = null;
        Path oldCached = activeCachedVideoPath;
        activeCachedVideoPath = null;
        if (oldCached != null) {
            ClientCacheManager.getInstance().releaseActiveMedia(oldCached);
        }
    }

    public static void disposeActivePlayer() {
        GiftRevealController controller = activeController;
        if (controller != null) {
            controller.disposed = true;
            controller.disposeMedia();
            activeController = null;
        }
    }

    @FXML
    private void onClose() {
        goBack();
    }

    @FXML
    private void onBack() {
        goBack();
    }

    private void goBack() {
        disposed = true;
        disposeMedia();
        if (activeController == this) {
            activeController = null;
        }
        String target = pendingReturnRoute == null ? DEFAULT_RETURN_ROUTE : pendingReturnRoute;
        try {
            App.setRootResource(target);
        } catch (Exception e) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING,
                    "Could not return from gift reveal", e);
        }
    }
}
