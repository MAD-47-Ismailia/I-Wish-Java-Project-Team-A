/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.utils.AvatarInitials;
import com.mycompany.iwish.client.wishlist.models.FriendModel;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.control.Label;
import java.util.function.Consumer;
import javafx.scene.input.MouseEvent;

/**
 * FXML Controller class
 *
 * @author engmg
 */
public class Friends_wishlists_itemController implements Initializable {

    @FXML
    private ImageView friendImg;
    @FXML
    private Label friendInitials;
    @FXML
    private Label friendName;
    @FXML
    private Label friendWhishesNumber;
    private FriendModel friend;
    private Consumer<FriendModel> onOpen;

    /**
     * Initializes the controller class.
     */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // TODO
    }

    public void setItem(FriendModel friend) {
        this.friend = friend;
        String name = friend.name == null ? "" : friend.name;
        friendInitials.setText(AvatarInitials.fromName(name));
        friendImg.setImage(null);
        friendImg.setVisible(false);
        friendInitials.setVisible(true);
        String imgPath = friend.getImgPath();
        if (imgPath != null && !imgPath.isBlank()) {
            MediaLoader.loadImageAsync(imgPath, friendImg, loaded -> {
                boolean hasPicture = loaded != null;
                friendImg.setVisible(hasPicture);
                friendInitials.setVisible(!hasPicture);
            });
        }
        friendName.setText(name.isBlank() ? "Friend" : name);
        friendWhishesNumber.setText(String.valueOf(friend.noWishes));
    }

    public void setOnOpen(Consumer<FriendModel> onOpen) {
        this.onOpen = onOpen;
    }

    @FXML
    private void openFriend(MouseEvent event) {
        if (onOpen != null && friend != null) {
            onOpen.accept(friend);
        }
    }
}
