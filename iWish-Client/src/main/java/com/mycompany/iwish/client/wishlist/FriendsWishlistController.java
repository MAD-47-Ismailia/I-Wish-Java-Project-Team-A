package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class FriendsWishlistController {
    @FXML 
    private Label friendInitials;
    @FXML 
    private Label friendTitle;
    @FXML 
    private Label friendSubtitle;
    @FXML
    private GridPane friendWishesGrid;

    private FriendModel friend;
    private WishlistController parent;

    public void setData(FriendModel friend, WishlistController parent) {
        this.friend = friend;
        this.parent = parent;
        friendInitials.setText(initials(friend.name));
        friendTitle.setText(friend.name + "'s wishes");
        friendSubtitle.setText("A thoughtful little something to make their day brighter.");
        loadWishes();
    }

    private String initials(String name) {
        StringBuilder result = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty()) result.append(Character.toUpperCase(part.charAt(0)));
            if (result.length() == 2) break;
        }
        return result.toString();
    }

    @FXML 
    private void onBackToFriends() { 
        parent.showFriendsList(); 
    }
    
    @FXML 
    private void onMessageFriend() {
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("Messages");
        info.setHeaderText("Message " + friend.name);
        info.setContentText("Messaging is available in a future app update.");
        info.showAndWait();
    }

    private void loadWishes() {
        for (int index = 0; index < friend.wishes.size(); index++) {
            WishlistItemModel item = friend.wishes.get(index);
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friend_wish_card.fxml"));
                VBox card = loader.load();
                FriendWishCardController controller = loader.getController();
                controller.setItem(item, friend, parent);
                GridPane.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
                GridPane.setFillWidth(card, true);
                friendWishesGrid.add(card, index % 3, index / 3);
            } catch (IOException exception) {
                new Alert(Alert.AlertType.ERROR, "Could not display a friend’s wish.").show();
            }
        }
    }
}
