package com.mycompany.iwish.client.notifications;

import com.mycompany.iwish.client.App;
import com.mycompany.iwish.client.wishlist.GiftApi;
import com.mycompany.iwish.client.wishlist.WishlistApiException;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.CompletionException;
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
 * Existing gift reveal screen, with video playback hosted by JavaFX
 * MediaPlayer.
 */
public class GiftRevealController {

    private static final String DEFAULT_RETURN_ROUTE = "/com/mycompany/iwish/client/notifications/Notifications.fxml";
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
        if (videoPath == null || videoPath.trim().isEmpty()) {
            mediaPlaceholderLabel.setText("Loading your gift video…");
            GiftApi.getVideoPath(wishId).whenComplete((path, error) -> javafx.application.Platform.runLater(() -> {
                if (error != null) {
                    Throwable cause = error instanceof CompletionException && error.getCause() != null
                            ? error.getCause() : error;
                    String message = cause instanceof WishlistApiException
                            ? ((WishlistApiException) cause).getUserMessage("gift video")
                            : "Could not retrieve the gift video.";
                    showMediaError(message);
                } else {
                    loadVideo(path);
                }
            }));
        } else {
            loadVideo(videoPath);
        }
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

    private void loadVideo(String path) {
        if (path == null || path.trim().isEmpty()) {
            showMediaError("A gift was delivered, but no video is attached.");
            return;
        }
        disposeMedia();
        try {
            String uri = toMediaUri(path.trim());
            media = new Media(uri);
            media.errorProperty().addListener((observable, previous, error) -> {
                if (error != null) {
                    javafx.application.Platform.runLater(
                            () -> showMediaError(error.getMessage()));
                }
            });
            mediaPlayer = new MediaPlayer(media);
            mediaView.setMediaPlayer(mediaPlayer);
            mediaView.setPreserveRatio(true);
            mediaPlayer.setVolume(volumeSlider.getValue() / 100.0);
            mediaPlayer.setOnReady(() -> {
                Duration duration = mediaPlayer.getTotalDuration();
                double seconds = duration == null || duration.isUnknown() ? 0 : duration.toSeconds();
                timelineSlider.setMin(0);
                timelineSlider.setMax(Math.max(0.1, seconds));
                durationLabel.setText(formatTime(seconds));
                mediaPlaceholderLabel.setVisible(false);
                mediaPlaceholderLabel.setManaged(false);
                mediaErrorLabel.setVisible(false);
                mediaErrorLabel.setManaged(false);
                mediaPlayer.currentTimeProperty().addListener((observable, oldTime, newTime) -> {
                    currentTimeLabel.setText(formatTime(newTime.toSeconds()));
                    if (!timelineSlider.isValueChanging()) {
                        timelineSlider.setValue(newTime.toSeconds());
                    }
                });
                mediaPlayer.setOnEndOfMedia(() -> {
                    playPauseButton.setText("▶");
                    timelineSlider.setValue(0);
                });
                mediaPlayer.play();
                playPauseButton.setText("❚❚");
            });
            mediaPlayer.setOnError(() -> {
                MediaException error = mediaPlayer == null ? null : mediaPlayer.getError();
                showMediaError(error == null ? "Could not play this video." : error.getMessage());
            });
        } catch (RuntimeException ex) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING,
                    "Could not initialize gift video playback", ex);
            showMediaError(ex.getMessage() == null ? "Could not load this video." : ex.getMessage());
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
    }

    public static void disposeActivePlayer() {
        GiftRevealController controller = activeController;
        if (controller != null) {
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
