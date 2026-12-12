package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;

public class ConfirmRemoveWishController {

    @FXML 
    private ImageView itemImage;
    @FXML 
    private Label itemName;
    @FXML 
    private Label itemPrice;
    @FXML
    private Label confirmationMessage;

    private WishlistDialogSupport.ModalDialog dialog;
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

    public void setDialog(WishlistDialogSupport.ModalDialog dialog) {
        this.dialog = dialog;
    }

    @FXML
    private void onClose() {
        dialog.close();
    }

    @FXML
    private void onKeepWish() {
        dialog.close();
    }

    @FXML
    private void onRemoveWish() {
        if (onRemove != null) {
            onRemove.run();
        }
    }
}
