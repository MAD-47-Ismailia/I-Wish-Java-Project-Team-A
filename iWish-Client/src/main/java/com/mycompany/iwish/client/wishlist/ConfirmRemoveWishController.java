package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

public class ConfirmRemoveWishController {

    @FXML 
    private ImageView itemImage;
    @FXML 
    private Label itemName;
    @FXML 
    private Label itemPrice;
    @FXML
    private Label confirmationMessage;

    private Stage stage;
    private Runnable onRemove;

    @FXML
    private void initialize() {
        Rectangle clip = new Rectangle(68, 68);
        clip.setArcWidth(8);
        clip.setArcHeight(8);
        itemImage.setClip(clip);
    }

    public void setItem(WishlistItemModel item, Runnable onRemove) {
        itemImage.setImage(item.getImage());
        itemName.setText(item.title == null ? "" : item.title);
        itemPrice.setText(item.getPrice());
        confirmationMessage.setText((item.title == null ? "This wish" : item.title)
                + " will no longer appear on your wishlist.");
        this.onRemove = onRemove;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    private void onClose() {
        stage.close();
    }

    @FXML
    private void onKeepWish() {
        stage.close();
    }

    @FXML
    private void onRemoveWish() {
        if (onRemove != null) {
            onRemove.run();
        }
    }
}
