/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.wishlist;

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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;
/**
 * FXML Controller class
 *
 * @author engmg
 */
public class Wishlist_itemController implements Initializable {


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
    }    
    
    @FXML
    private void onWishlistItemEditBtn(ActionEvent event) {
        if (parent != null) 
            parent.editWish(wishlistItemModel);
    }

    @FXML
    private void onWishlistItemDeleteBtn(ActionEvent event) {
        if (parent != null) 
            parent.confirmRemove(wishlistItemModel);
    }

    @FXML
    private void onSeeGiftVideoBtn(ActionEvent event) {
        if (wishlistItemModel.isDelivered()) {
            // The reveal screen currently uses mock content and does not resolve UUID wish IDs yet.
            // Open it with its demo wish ID and return to the wishlist when closed.
            GiftRevealController.open(1, "/com/mycompany/iwish/client/wishlist/wishlist.fxml");
            return;
        }
        boolean planned = WishlistMockData.GIFT_INTENTS.add(wishlistItemModel.getId());
        Alert preview = new Alert(Alert.AlertType.INFORMATION);
        preview.setTitle("Send a little joy");
        preview.setHeaderText(planned ? "A gift for " + wishlistItemModel.title : "This gift is already planned");
        preview.setContentText(planned ? "Your gift intention is saved locally for this demo." : "Your gift intention is still saved locally.");
        seeGiftVideoBtn.setText("✓  Gift planned");
        preview.showAndWait();
    }
    
    public void setItem(WishlistItemModel wishlistItemModel){
        this.wishlistItemModel = wishlistItemModel;
        wishlistItemImg.setImage(wishlistItemModel.getImage());
        wishlistItemTitle.setText(wishlistItemModel.title);
        wishlistItemTitle.setTooltip(new Tooltip(wishlistItemModel.title));
        wishlistItemPrice.setText(wishlistItemModel.getPrice());
        wishlistItemDesc.setText(wishlistItemModel.description);
        wishlistItemDesc.setTooltip(new Tooltip(wishlistItemModel.description));
        SVGPath imageClip = new SVGPath();
        imageClip.setContent("M 0 24 Q 0 0 24 0 L 206 0 Q 230 0 230 24 L 230 112 L 0 112 Z");
        wishlistItemImg.setClip(imageClip);
    }

    public void setParent(WishlistController parent) { 
        this.parent = parent; 
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
        boolean canEdit = editable && !wishlistItemModel.isDelivered() && !wishlistItemModel.hasContributions();
        boolean showVideoGift = editable && wishlistItemModel.isDelivered();
        boolean showSharedLabel = !showVideoGift;
        sharedWithFriendsLabel.setVisible(showSharedLabel);
        sharedWithFriendsLabel.setManaged(showSharedLabel);
        actionsRow.setAlignment(showVideoGift ? javafx.geometry.Pos.CENTER : javafx.geometry.Pos.CENTER_LEFT);
        wishlistItemEditBtn.setVisible(canEdit); wishlistItemEditBtn.setManaged(canEdit);
        wishlistItemDeleteBtn.setVisible(canEdit); wishlistItemDeleteBtn.setManaged(canEdit);
        seeGiftVideoBtn.setText(showVideoGift ? "♡  See video gift" : "♡  Send a gift");
        seeGiftVideoBtn.setVisible(!editable || showVideoGift);
        seeGiftVideoBtn.setManaged(!editable || showVideoGift);
        HBox.setHgrow(seeGiftVideoBtn, showVideoGift ? javafx.scene.layout.Priority.NEVER : javafx.scene.layout.Priority.ALWAYS);
    }

}
