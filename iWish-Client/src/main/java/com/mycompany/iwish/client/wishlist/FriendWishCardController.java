package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import javafx.application.Platform;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.animation.Interpolator;
import javafx.util.Duration;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

public class FriendWishCardController {

    @FXML
    private VBox cardRoot;
    @FXML
    private ImageView itemImage;
    @FXML
    private StackPane cardImage;
    @FXML
    private Label itemName;
    @FXML
    private Label itemPrice;
    @FXML
    private Label itemDescription;
    @FXML
    private Label fundingStatus;
    @FXML
    private ProgressBar fundingProgress;
    @FXML
    private Label raisedAmount;
    @FXML
    private Label fundingPercent;
    @FXML
    private Label contributorCount;
    @FXML
    private Button contributeButton;
    @FXML
    private Button secretChatButton;
    @FXML
    private Button deliverButton;

    private SVGPath imageClip;
    private javafx.scene.image.Image loadedItemImage;
    private Timeline progressAnimation;

    private WishlistItemModel item;
    private FriendModel friend;
    private WishlistController parent;

    @FXML
    private void initialize() {
        itemImage.fitWidthProperty().bind(cardRoot.widthProperty().subtract(2));
        itemImage.setFitHeight(112);
        itemImage.setPreserveRatio(true);
        cardImage.prefWidthProperty().bind(cardRoot.widthProperty().subtract(2));
        cardImage.maxWidthProperty().bind(cardRoot.widthProperty().subtract(2));
        imageClip = new SVGPath();
        cardImage.setClip(imageClip);
        cardRoot.widthProperty().addListener((observable, oldWidth, newWidth) -> {
            updateImageClip(newWidth.doubleValue() - 2);
            updateImageCrop();
        });
        cardImage.widthProperty().addListener((observable, oldWidth, newWidth) -> updateImageCrop());
        updateImageClip(cardRoot.getPrefWidth() - 2);
        setButtonClasses(contributeButton, "iwish-button-primary");
        setButtonClasses(secretChatButton, "iwish-button-outline");
        setButtonClasses(deliverButton, "iwish-button-primary");
    }

    private void updateImageClip(double width) {
        if (width <= 0) {
            return;
        }
        double radius = 22;
        double height = 112;
        imageClip.setContent(String.format(java.util.Locale.US,
                "M 0 %.1f Q 0 0 %.1f 0 L %.1f 0 Q %.1f 0 %.1f %.1f L %.1f %.1f L 0 %.1f Z",
                radius, radius, width - radius, width, width, radius, width, height, height));
    }

    private void setButtonClasses(Button button, String variant) {
        button.getStyleClass().setAll("button", variant, "iwish-friend-action");
    }

    public void setItem(WishlistItemModel item, FriendModel friend, WishlistController parent) {
        this.item = item;
        this.friend = friend;
        this.parent = parent;

        itemImage.setImage(null);
        loadedItemImage = null;
        MediaLoader.loadImageAsync(item.getImagePath(), itemImage, image -> {
            loadedItemImage = image;
            updateImageCrop();
        });
        itemName.setText(item.title == null ? "" : item.title);
        itemPrice.setText(item.getPrice());
        String description = item.description == null ? "" : item.description.trim();
        boolean hasDescription = !description.isEmpty();
        itemDescription.setText(description);
        itemDescription.setVisible(hasDescription);
        itemDescription.setManaged(hasDescription);

        updateFundingState();
        updateSecretChatEligibility();
    }

    private void updateImageCrop() {
        double width = cardImage.getWidth() > 0 ? cardImage.getWidth() : cardRoot.getWidth() - 2;
        WishlistImageCrop.apply(itemImage, loadedItemImage, width, 112);
    }

    private void updateFundingState() {
        boolean delivered = item.isDelivered();
        boolean funded = item.isFullyFunded();
        fundingStatus.setText(delivered
                ? "✓  Gift Delivered"
                : funded ? "✓  Fully Funded"
                : item.getContributedAmount() > 0 ? "◉  Partially Funded"
                : "◯  Waiting for contributions");
        contributorCount.setVisible(false);
        contributorCount.setManaged(false);

        // Once delivered, live catalog pricing and funding progress are no longer
        // meaningful for this wish. Hide those figures instead of showing stale
        // percentages (for example, 83%) after the gift has already been delivered.
        setManagedVisible(itemPrice, !delivered);
        setManagedVisible(fundingProgress, !delivered);
        setManagedVisible(raisedAmount, !delivered);
        setManagedVisible(fundingPercent, !delivered);

        if (!delivered) {
            double targetProgress = item.getFundingProgress();
            if (progressAnimation != null) {
                progressAnimation.stop();
            }
            progressAnimation = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(fundingProgress.progressProperty(), fundingProgress.getProgress())),
                    new KeyFrame(Duration.millis(280),
                            new KeyValue(fundingProgress.progressProperty(), targetProgress, Interpolator.EASE_BOTH))
            );
            progressAnimation.play();
            raisedAmount.setText(String.format(java.util.Locale.US,
                    "EGP %.2f total contributed", item.getContributedAmount()));
            fundingPercent.setText(Math.round(item.getFundingProgress() * 100) + "%");
        } else if (progressAnimation != null) {
            progressAnimation.stop();
        }
        // Delivery is terminal for contributions, even if the catalog price changes later.
        boolean canContribute = !funded && !delivered;
        contributeButton.setVisible(canContribute);
        contributeButton.setManaged(canContribute);
        boolean canDeliver = funded && !delivered;
        deliverButton.setVisible(canDeliver);
        deliverButton.setManaged(canDeliver);
    }

    private void setManagedVisible(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void updateSecretChatEligibility() {
        if (item == null || friend == null || item.getBackendWishId() <= 0) {
            secretChatButton.setDisable(true);
            return;
        }

        int currentUserId = Session.isLoggedIn() ? Session.getUserId() : -1;
        if (currentUserId <= 0 || friend.getUserId() == currentUserId) {
            secretChatButton.setVisible(false);
            secretChatButton.setManaged(false);
            secretChatButton.setDisable(true);
            return;
        }

        WishlistItemModel requestedItem = item;
        secretChatButton.setVisible(true);
        secretChatButton.setManaged(true);
        secretChatButton.setDisable(true);
        ContributionApi.getByWish(requestedItem.getBackendWishId()).whenComplete((records, error)
                -> Platform.runLater(() -> {
                    if (item != requestedItem) {
                        return;
                    }
                    boolean eligible = error == null && records.stream().anyMatch(record ->
                            record.contributorId == currentUserId
                            && record.contributorId != friend.getUserId());
                    secretChatButton.setDisable(!eligible);
                }));
    }

    @FXML
    private void onContribute() {
        if (parent != null) {
            parent.contributeToWish(item, friend, () -> {
                updateFundingState();
                updateSecretChatEligibility();
            });
        }
    }

    @FXML
    private void onDeliver() {
        if (parent != null) {
            parent.deliverWish(item, friend, this::updateFundingState);
        }
    }

    @FXML
    private void onSecretChat() {
        if (parent != null) {
            parent.openSecretGiftChat(item, friend);
        }
    }
}
