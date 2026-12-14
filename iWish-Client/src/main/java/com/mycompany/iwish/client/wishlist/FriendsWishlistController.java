package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import com.mycompany.iwish.client.utils.AvatarInitials;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class FriendsWishlistController {
    @FXML 
    private Label friendInitials;
    @FXML 
    private Label friendTitle;
    @FXML 
    private Label friendSubtitle;
    @FXML
    private FlowPane friendWishesGrid;
    @FXML
    private TextField wishSearchField;

    private FriendModel friend;
    private WishlistController parent;
    private int pinnedWishId;

    @FXML
    private void initialize() {
        wishSearchField.textProperty().addListener((observable, oldValue, newValue) -> renderWishes());
    }

    public void setData(FriendModel friend, WishlistController parent) {
        setData(friend, parent, 0, null);
    }

    public void setData(FriendModel friend, WishlistController parent, int selectedWishId, String selectedWishName) {
        this.friend = friend;
        this.parent = parent;
        this.pinnedWishId = selectedWishId;
        String friendName = friend.name == null ? "" : friend.name.trim();
        friendInitials.setText(AvatarInitials.fromName(friendName));
        friendTitle.setText(friendName.isEmpty() ? "Friend's wishes" : friendName + "'s wishes");
        friendSubtitle.setText("A thoughtful little something to make their day brighter.");
        wishSearchField.clear();
        if (selectedWishId > 0) {
            String targetName = selectedWishName;
            if (targetName == null || targetName.isBlank()) {
                targetName = friend.wishes.stream()
                        .filter(item -> item.getBackendWishId() == selectedWishId)
                        .map(item -> item.title)
                        .findFirst().orElse("");
            }
            wishSearchField.setText(targetName);
        }
        renderWishes();
    }

    @FXML 
    private void onBackToFriends() { 
        parent.showFriendsList(); 
    }
    
    @FXML 
    private void onMessageFriend() {
        parent.openMessages();
    }

    private static boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(java.util.Locale.ROOT).contains(query);
    }

    private void renderWishes() {
        if (friend == null || friendWishesGrid == null) {
            return;
        }
        friendWishesGrid.getChildren().clear();
        String query = wishSearchField.getText() == null ? "" : wishSearchField.getText().trim().toLowerCase();
        for (int index = 0; index < friend.wishes.size(); index++) {
            WishlistItemModel item = friend.wishes.get(index);
            if (pinnedWishId > 0 && item.getBackendWishId() != pinnedWishId) {
                continue;
            }
            if (!query.isEmpty()
                    && !containsIgnoreCase(item.title, query)
                    && !containsIgnoreCase(item.description, query)) {
                continue;
            }
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friend_wish_card.fxml"));
                VBox card = loader.load();
                FriendWishCardController controller = loader.getController();
                controller.setItem(item, friend, parent);
                friendWishesGrid.getChildren().add(card);
                WishlistAnimations.reveal(card, index);
                WishlistAnimations.addSubtleHover(card);
            } catch (IOException exception) {
                new Alert(Alert.AlertType.ERROR, "Could not display a friend’s wish.").show();
            }
        }
    }
}
