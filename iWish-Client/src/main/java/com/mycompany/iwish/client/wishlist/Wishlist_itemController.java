/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import com.mycompany.iwish.client.notifications.GiftRevealController;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Alert;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;

/**
 * FXML Controller class
 *
 * @author engmg
 */
public class Wishlist_itemController implements Initializable {

    private static final Image DEFAULT_WISH_IMAGE = loadDefaultWishImageResource();

    @FXML
    private ImageView wishlistItemImg;
    @FXML
    private StackPane cardImage;
    @FXML
    private Label wishlistItemTitle;
    @FXML
    private Label wishlistItemPrice;
    @FXML
    private Label wishlistItemDesc;
    @FXML
    private Button wishlistItemEditBtn;
    @FXML
    private Button wishlistItemDeleteBtn;
    @FXML
    private Button seeGiftVideoBtn;
    @FXML
    private Label sharedWithFriendsLabel;
    @FXML
    private HBox actionsRow;

    WishlistItemModel wishlistItemModel;
    private WishlistController parent;
    private boolean editable = true;

    /**
     * Initializes the controller class.
     */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        wishlistItemImg.setFitWidth(230);
        wishlistItemImg.setFitHeight(112);
        wishlistItemImg.setPreserveRatio(true);
    }

    @FXML
    private void onWishlistItemEditBtn(ActionEvent event) {
        if (parent != null) {
            parent.editWish(wishlistItemModel);
        }
    }

    @FXML
    private void onWishlistItemDeleteBtn(ActionEvent event) {
        if (parent != null) {
            parent.confirmRemove(wishlistItemModel);
        }
    }

    @FXML
    private void onSeeGiftVideoBtn(ActionEvent event) {
        if (wishlistItemModel.isDelivered()) {
            if (wishlistItemModel.getBackendWishId() <= 0) {
                showVideoError("This wish is not linked to a saved wishlist record.");
                return;
            }
            if (!wishlistItemModel.hasGiftVideo()) {
                showVideoError("A gift was delivered, but no video is attached.");
                return;
            }
            GiftRevealController.open(wishlistItemModel.getBackendWishId(),
                    wishlistItemModel.getGiftVideoPath(),
                    "/com/mycompany/iwish/client/wishlist/wishlist.fxml");
            return;
        }
        return;
    }

    private void showVideoError(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Gift video");
        alert.setHeaderText("Video unavailable");
        alert.setContentText(message);
        alert.show();
    }

    public void setItem(WishlistItemModel wishlistItemModel) {
        this.wishlistItemModel = wishlistItemModel;
        MediaLoader.loadImageAsync(wishlistItemModel.getImagePath(), wishlistItemImg,
                image -> {
                    Image displayImage = image == null || image.isError()
                            ? DEFAULT_WISH_IMAGE
                            : image;
                    wishlistItemImg.setImage(displayImage);
                    WishlistImageCrop.apply(wishlistItemImg, displayImage, 230, 112);
                });
        wishlistItemTitle.setText(wishlistItemModel.title);
        wishlistItemTitle.setTooltip(new Tooltip(wishlistItemModel.title));
        wishlistItemPrice.setText(wishlistItemModel.getPrice());
        String description = wishlistItemModel.description == null ? "" : wishlistItemModel.description.trim();
        boolean hasDescription = !description.isEmpty();
        wishlistItemDesc.setText(description);
        wishlistItemDesc.setVisible(hasDescription);
        wishlistItemDesc.setManaged(hasDescription);
        wishlistItemDesc.setTooltip(hasDescription ? new Tooltip(description) : null);
        SVGPath imageClip = new SVGPath();
        imageClip.setContent("M 0 24 Q 0 0 24 0 L 206 0 Q 230 0 230 24 L 230 112 L 0 112 Z");
        wishlistItemImg.setClip(imageClip);
    }

    private static Image loadDefaultWishImageResource() {
        java.net.URL resource = Wishlist_itemController.class.getResource("/imgs/default.jpg");
        if (resource == null) {
            System.err.println("Wishlist default image resource not found: /imgs/default.jpg");
            return null;
        }
        Image image = new Image(resource.toExternalForm(), false);
        if (image.isError()) {
            System.err.println("Could not load Wishlist default image /imgs/default.jpg: "
                    + image.getException());
            return null;
        }
        return image;
    }

    public void setParent(WishlistController parent) {
        this.parent = parent;
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
        boolean canEdit = editable && !wishlistItemModel.isCatalogItem()
                && !wishlistItemModel.hasContributions();
        boolean canDelete = editable && !wishlistItemModel.hasContributions();
        boolean showVideoGift = editable && wishlistItemModel.isDelivered();
        boolean showSharedLabel = !showVideoGift;
        sharedWithFriendsLabel.setVisible(showSharedLabel);
        sharedWithFriendsLabel.setManaged(showSharedLabel);
        actionsRow.setAlignment(showVideoGift ? javafx.geometry.Pos.CENTER : javafx.geometry.Pos.CENTER_LEFT);
        wishlistItemEditBtn.setVisible(editable);
        wishlistItemEditBtn.setManaged(editable);
        wishlistItemEditBtn.setDisable(!canEdit);
        wishlistItemEditBtn.setTooltip(new Tooltip(wishlistItemModel.isCatalogItem()
                ? "Catalog wishes cannot be edited."
                : wishlistItemModel.hasContributions() ? "Wishes with contributions cannot be edited." : "Edit wish"));
        wishlistItemDeleteBtn.setVisible(editable);
        wishlistItemDeleteBtn.setManaged(editable);
        wishlistItemDeleteBtn.setDisable(!canDelete);
        wishlistItemDeleteBtn.setTooltip(new Tooltip(wishlistItemModel.hasContributions()
                ? "Wishes with contributions cannot be deleted." : "Delete wish"));
        seeGiftVideoBtn.setText(showVideoGift ? (wishlistItemModel.hasGiftVideo() ? "♡  See Video" : "Video unavailable") : "♡  Send a gift");
        seeGiftVideoBtn.setDisable(showVideoGift && !wishlistItemModel.hasGiftVideo());
        seeGiftVideoBtn.setVisible(showVideoGift);
        seeGiftVideoBtn.setManaged(showVideoGift);
        HBox.setHgrow(seeGiftVideoBtn, showVideoGift ? javafx.scene.layout.Priority.NEVER : javafx.scene.layout.Priority.ALWAYS);
    }

}
