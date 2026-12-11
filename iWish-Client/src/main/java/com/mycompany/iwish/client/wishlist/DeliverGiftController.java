package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.utils.FileTransferException;
import com.mycompany.iwish.client.utils.MediaCategory;
import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BiFunction;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class DeliverGiftController {

    @FXML
    private Label recipientLine;
    @FXML
    private Label itemName;
    @FXML
    private ImageView itemImage;
    @FXML
    private Label itemFunding;
    @FXML
    private Label videoName;
    @FXML
    private Label validationMessage;
    @FXML
    private TextArea personalMessage;
    @FXML
    private Button sendButton;
    @FXML
    private Button browseButton;
    @FXML
    private Button cancelButton;
    @FXML
    private Button closeButton;
    @FXML
    private ProgressIndicator progressIndicator;

    private File selectedVideo;
    private BiFunction<String, File, CompletableFuture<Integer>> onSend;

    public void setData(WishlistItemModel item, FriendModel friend,
            BiFunction<String, File, CompletableFuture<Integer>> onSend) {
        itemName.setText(item.title);
        itemImage.setImage(null);
        MediaLoader.loadImageAsync(item.getImagePath(), itemImage);
        itemFunding.setText(item.getPrice() + " · Fully Funded");
        recipientLine.setText("Send a little video and a personal note to " + friend.name + ".");
        personalMessage.setText("Hope this makes you smile! Your wish finally came true!");
        this.onSend = onSend;
    }

    @FXML
    private void onClose() {
        close();
    }

    @FXML
    private void onCancel() {
        close();
    }

    @FXML
    private void onBrowseVideo() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a gift video");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Video files", "*.mp4", "*.mov", "*.avi", "*.m4v", "*.webm"));
        File chosen = chooser.showOpenDialog(videoName.getScene().getWindow());
        if (chosen == null) {
            return;
        }
        String validationError = MediaCategory.GIFT_VIDEO.validateLocalFile(chosen);
        if (validationError != null) {
            selectedVideo = null;
            videoName.setText("No video selected");
            validationMessage.setText(validationError);
            validationMessage.setVisible(true);
            validationMessage.setManaged(true);
            return;
        }
        selectedVideo = chosen;
        videoName.setText(selectedVideo.getName());
        validationMessage.setVisible(false);
        validationMessage.setManaged(false);
    }

    @FXML
    private void onSendGift() {
        if (selectedVideo == null) {
            validationMessage.setText("Choose a short video before sending the gift.");
            validationMessage.setVisible(true);
            validationMessage.setManaged(true);
            return;
        }
        String validationError = MediaCategory.GIFT_VIDEO.validateLocalFile(selectedVideo);
        if (validationError != null) {
            validationMessage.setText(validationError);
            validationMessage.setVisible(true);
            validationMessage.setManaged(true);
            return;
        }
        if (onSend == null) {
            return;
        }
        String message = personalMessage.getText() == null ? "" : personalMessage.getText().trim();
        if (message.isEmpty()) {
            validationMessage.setText("Write a personal message before sending the gift.");
            validationMessage.setVisible(true);
            validationMessage.setManaged(true);
            return;
        }
        setLoading(true);
        onSend.apply(message, selectedVideo).whenComplete((deliveryId, error)
                -> Platform.runLater(() -> {
                    setLoading(false);
                    if (error != null) {
                        Throwable cause = error instanceof CompletionException && error.getCause() != null
                                ? error.getCause() : error;
                        if (cause instanceof FileTransferException) {
                            validationMessage.setText(cause.getMessage());
                        } else if (cause instanceof WishlistApiException) {
                            validationMessage.setText(((WishlistApiException) cause).getUserMessage("gift delivery"));
                        } else {
                            // The insert may have succeeded even if its response was lost.
                            sendButton.setDisable(true);
                            validationMessage.setText("We couldn’t confirm whether the gift was delivered. Refresh the wishlist before trying again.");
                        }
                        validationMessage.setVisible(true);
                        validationMessage.setManaged(true);
                        return;
                    }
                    close();
                }));
    }

    private void setLoading(boolean loading) {
        sendButton.setDisable(loading);
        browseButton.setDisable(loading);
        cancelButton.setDisable(loading);
        closeButton.setDisable(loading);
        personalMessage.setDisable(loading);
        sendButton.setText(loading ? "Uploading..." : "♧  Send Gift");
        progressIndicator.setVisible(loading);
        progressIndicator.setManaged(loading);
    }

    private void close() {
        ((Stage) videoName.getScene().getWindow()).close();
    }
}
