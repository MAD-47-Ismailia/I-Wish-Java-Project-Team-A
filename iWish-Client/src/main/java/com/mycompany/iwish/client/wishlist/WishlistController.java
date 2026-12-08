package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import dashboard.SidebarController;
import java.io.IOException;
import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class WishlistController implements Initializable {
    @FXML private BorderPane rootPane;
    @FXML private VBox mainContent;
    @FXML private SidebarController sidebarController;
    @FXML 
    private Button addWishBtn;
    @FXML 
    private Button myWishListBtn;
    @FXML 
    private Button friendsWishlists;
    @FXML 
    private TextField searchTextField;
    @FXML 
    private GridPane gridPane;
    @FXML 
    private VBox emptyState;
    @FXML 
    private Label emptyTitle;
    @FXML 
    private Label emptyDescription;
    @FXML 
    private Label countLabel;
    @FXML 
    private Label noticeLabel;
    @FXML 
    private Button emptyStateActionBtn;
    @FXML 
    private Button friendBackBtn;
    @FXML 
    private HBox friendBackRow;
    @FXML 
    private Label pageTitle;
    @FXML 
    private Label pageSubtitle;

    private FriendModel[] friends = WishlistMockData.FRIENDS.toArray(new FriendModel[0]);
    private WishlistItemModel[] wishlist = WishlistMockData.MY_WISHES.toArray(new WishlistItemModel[0]);
    private boolean isCurrentMyWishlist = true;
    private FriendModel selectedFriend;
    private static String pendingFriendName;
    private static boolean pendingFriendsTab;

    public static void openFriend(String friendName) {
        if (friendName == null || friendName.isBlank()) return;
        pendingFriendName = friendName.trim();
        dashboard.Navigator.go("wishlist");
    }
    public static void openFriendsTab() {
    pendingFriendsTab = true;
    dashboard.Navigator.go("wishlist");
    }

    @Override public void initialize(URL url, ResourceBundle rb) { 
        sidebarController.setActive("wishlist");
        sidebarController.setNotificationCount(2);
        Platform.runLater(() -> { 
            noticeLabel.getParent().setVisible(false); 
            noticeLabel.getParent().setManaged(false); 
            refresh(); 
            if (pendingFriendsTab) {
               pendingFriendsTab = false;
               onFriendsWishlists(null);
        }
            
            String requestedFriend = pendingFriendName;
            pendingFriendName = null;
            if (requestedFriend != null) {
                Arrays.stream(friends)
                        .filter(friend -> friend.getId().equalsIgnoreCase(requestedFriend)
                                || friend.name.equalsIgnoreCase(requestedFriend))
                        .findFirst()
                        .ifPresent(this::showFriendWishlist);
            }
        }); 
    }

    @FXML private void onAddWishBtn(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/add_new_wish_popup.fxml"));
            Parent root = loader.load();
            
            Stage stage = new Stage(); 
            stage.initOwner(addWishBtn.getScene().getWindow()); 
            stage.initModality(Modality.APPLICATION_MODAL); 
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setScene(new Scene(root)); 
            stage.setResizable(false); 
            stage.showAndWait();
            
            WishlistItemModel added = loader.<Add_new_wish_popupController>getController().getNewWish();
            if (added != null) { 
                WishlistMockData.MY_WISHES.add(0, added);
                wishlist = WishlistMockData.MY_WISHES.toArray(new WishlistItemModel[0]);
                noticeLabel.setText(added.title + " was added to My Wishlist."); 
                noticeLabel.getParent().setVisible(true); 
                noticeLabel.getParent().setManaged(true); 
                noticeLabel.setVisible(true); 
                noticeLabel.setManaged(true); 
                refresh(); 
            }
        } catch (IOException ex) { 
            showError("Could not open the add wish form.", ex); 
        }
    }

    @FXML 
    private void onMyWishListBtn(ActionEvent event) { 
        selectedFriend = null;
        isCurrentMyWishlist = true; 
        searchTextField.setPromptText("Search your wishes..."); 
        refresh(); 
        updateTabSelection();
    }

    @FXML
    private void onDashboard() {
        dashboard.Navigator.go("dashboard");
    }
    
    @FXML 
    private void onFriendsWishlists(ActionEvent event) { 
        selectedFriend = null;
        isCurrentMyWishlist = false; 
        searchTextField.setPromptText("Search friends by name..."); 
        refresh(); 
        updateTabSelection();
    }

    @FXML 
    private void onBackToFriends() {
        selectedFriend = null;
        isCurrentMyWishlist = false;
        searchTextField.clear();
        searchTextField.setPromptText("Search friends by name...");
        refresh();
    }

    private void showFriendWishlist(FriendModel friend) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friends_wishlist.fxml"));
            Parent friendPage = loader.load();
            FriendsWishlistController controller = loader.getController();
            controller.setData(friend, this);
            selectedFriend = friend;
            isCurrentMyWishlist = false;
            rootPane.setCenter(friendPage);
        } catch (IOException ex) {
            showError("Could not open this friend’s wishlist.", ex);
        }
    }

    void showFriendsList() {
        showMainWishlist(false);
    }

    void showMyWishlist() {
        showMainWishlist(true);
    }

    void openMessages() {
        dashboard.Navigator.go("messages");
    }

    private void showMainWishlist(boolean showMyWishes) {
        rootPane.setCenter(mainContent);
        selectedFriend = null;
        isCurrentMyWishlist = showMyWishes;
        searchTextField.clear();
        searchTextField.setPromptText(showMyWishes ? "Search your wishes..." : "Search friends by name...");
        refresh();
    }

    private void updateTabSelection() {
        myWishListBtn.getStyleClass().remove("iwish-tab-active");
        friendsWishlists.getStyleClass().remove("iwish-tab-active");
        
        if (selectedFriend == null && isCurrentMyWishlist) 
            myWishListBtn.getStyleClass().add("iwish-tab-active");
        if (selectedFriend == null && !isCurrentMyWishlist) 
            friendsWishlists.getStyleClass().add("iwish-tab-active");
    }
    
    @FXML 
    private void onSearchKeyPressed(KeyEvent event) { 
        refresh(); 
    }
    
    @FXML 
    private void onSearchTextField(ActionEvent event) { 
        refresh(); 
    }
    
    @FXML 
    private void clearNotice() { 
        noticeLabel.getParent().setVisible(false); 
        noticeLabel.getParent().setManaged(false); 
    }
    
    @FXML 
    private void onClearSearch() { 
        searchTextField.clear(); 
        refresh(); 
    }
    
    @FXML 
    private void onEmptyStateAction() { 
        if (searchTextField.getText() != null && !searchTextField.getText().isBlank()) 
            onClearSearch(); 
        else 
            onAddWishBtn(null); 
    }

    void editWish(WishlistItemModel item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/add_new_wish_popup.fxml"));
            Parent root = loader.load(); 
            Add_new_wish_popupController controller = loader.getController(); 
            controller.setWishToEdit(item);
            
            Stage stage = new Stage(); 
            stage.initOwner(addWishBtn.getScene().getWindow()); 
            stage.initModality(Modality.APPLICATION_MODAL); 
            stage.initStyle(StageStyle.UNDECORATED); stage.setScene(new Scene(root)); 
            stage.setWidth(510); 
            stage.setHeight(670); 
            stage.setResizable(false); 
            stage.showAndWait();
            
            WishlistItemModel edited = controller.getNewWish();
            if (edited != null) { 
                refresh(); 
            }
        } catch (IOException ex) { 
            showError("Could not open the edit wish form.", ex); 
        }
    }

    void confirmRemove(WishlistItemModel item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/confirm_remove_wish.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.initOwner(addWishBtn.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.initStyle(StageStyle.UNDECORATED);
            stage.setScene(new Scene(root, 510, 371));
            stage.setResizable(false);

            ConfirmRemoveWishController controller = loader.getController();
            controller.setItem(item, () -> {
                stage.close();
                noticeLabel.setText(item.title + " was removed from your wishlist."); 
                noticeLabel.setVisible(true); 
                noticeLabel.setManaged(true); 
                noticeLabel.getParent().setVisible(true); 
                noticeLabel.getParent().setManaged(true); 
                refresh(); 
                
                
                
            });
            controller.setStage(stage);
            stage.showAndWait();
        } catch (IOException ex) {
            showError("Could not open the remove wish confirmation.", ex);
        }
    }
    
    void contributeToWish(WishlistItemModel item, FriendModel friend, Runnable onUpdated) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/contribute_wish.fxml"));
            Parent root = loader.load();
            Stage stage = createModal(root, 440, 512);
            ContributeWishController controller = loader.getController();
            controller.setData(item, friend, amount -> {
                if (item.addContribution(amount)) {
                    if (onUpdated != null) onUpdated.run();
                    showNotice(String.format(java.util.Locale.US, "EGP %.2f was added to %s’s gift.", amount, friend.name));
                }
            });
            stage.showAndWait();
        } catch (IOException ex) {
            showError("Could not open the contribution form.", ex);
        }
    }

    void deliverWish(WishlistItemModel item, FriendModel friend) {
        if (!item.isFullyFunded()) return;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/deliver_gift.fxml"));
            Parent root = loader.load();
            Stage stage = createModal(root, 620, 586);
            DeliverGiftController controller = loader.getController();
            controller.setData(item, friend, (File video, String message) ->
                    showNotice("Your gift video for " + friend.name + " is ready to send."));
            stage.showAndWait();
        } catch (IOException ex) {
            showError("Could not open the gift delivery form.", ex);
        }
    }

    void openSecretGiftChat(WishlistItemModel item, FriendModel friend) {
        com.mycompany.iwish.client.chat.ChatController.openSecretGiftsTab();
    }

    private Stage createModal(Parent root, double width, double height) {
        Stage stage = new Stage();
        stage.initOwner(rootPane.getScene().getWindow());
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setScene(new Scene(root, width, height));
        stage.setResizable(false);
        return stage;
    }

    private void showNotice(String message) {
        noticeLabel.setText(message);
        noticeLabel.setVisible(true);
        noticeLabel.setManaged(true);
        noticeLabel.getParent().setVisible(true);
        noticeLabel.getParent().setManaged(true);
    }

    private void refresh() {
        if (gridPane == null) 
            return;
        
        gridPane.getChildren().clear(); 
        String query = searchTextField.getText() == null ? "" : searchTextField.getText().trim().toLowerCase();
        
        int shown;
        if (selectedFriend != null) {
            ArrayList<WishlistItemModel> matches = new ArrayList<>();
            for (WishlistItemModel item : selectedFriend.wishes)
                if ((item.title.toLowerCase().contains(query) || item.description.toLowerCase().contains(query))) 
                    matches.add(item);
            
            shown = matches.size();
            loadFriendWishItems(matches.toArray(new WishlistItemModel[0]));
            
            pageTitle.setText(selectedFriend.name + "’s Wishlist");
            pageSubtitle.setText("A few things " + selectedFriend.name + " would love.");
            
            friendBackBtn.setVisible(true); 
            friendBackBtn.setManaged(true);
            
            friendBackRow.setVisible(true); 
            friendBackRow.setManaged(true);
            
            myWishListBtn.setVisible(false); 
            myWishListBtn.setManaged(false);
            
            friendsWishlists.setVisible(false); 
            friendsWishlists.setManaged(false);
            
            addWishBtn.setVisible(false); 
            addWishBtn.setManaged(false);
            
            searchTextField.setPromptText("Search " + selectedFriend.name + "’s wishes...");
            emptyTitle.setText("No wishes found");
            emptyDescription.setText(query.isEmpty() ? selectedFriend.name + " hasn’t added any wishes yet." : "Try another name to find a wish.");
        } else if (isCurrentMyWishlist) { 
            ArrayList<WishlistItemModel> matches = new ArrayList<>(); 
            for (WishlistItemModel item : wishlist) 
                if ((item.title.toLowerCase().contains(query) || item.description.toLowerCase().contains(query)))
                    matches.add(item); 

            // Keep delivered gifts at the front while preserving the order of all other wishes.
            matches.sort((first, second) -> Boolean.compare(second.isDelivered(), first.isDelivered()));
            
            shown = matches.size(); 
            loadMyWishlistItems(matches.toArray(new WishlistItemModel[0])); 
            
            pageTitle.setText("Wishlist");
            pageSubtitle.setText("Keep your wishes close, and help make your friends' wishes come true.");
            
            friendBackBtn.setVisible(false); 
            friendBackBtn.setManaged(false);
            
            friendBackRow.setVisible(false); 
            friendBackRow.setManaged(false);
            
            myWishListBtn.setVisible(true); 
            myWishListBtn.setManaged(true);
            
            friendsWishlists.setVisible(true); 
            friendsWishlists.setManaged(true);
            
            addWishBtn.setVisible(true); 
            addWishBtn.setManaged(true);
            
            emptyTitle.setText(query.isEmpty() ? "Your wishlist is waiting" : "No wishes found just yet"); 
            emptyDescription.setText(query.isEmpty() ? "Add a wish to start collecting the little things you love." : "We couldn’t find anything named “" + searchTextField.getText().trim() + "”. Try another name or explore all items."); 
            
            searchTextField.setVisible(true); 
            searchTextField.setManaged(true); 
        } else { 
            ArrayList<FriendModel> matches = new ArrayList<>(); 
            for (FriendModel friend : friends) 
                if (friend.name.toLowerCase().contains(query)) 
                    matches.add(friend);
            
            shown=matches.size();
            loadMyFriendsWishlists(matches.toArray(new FriendModel[0]));
            pageTitle.setText("Wishlist");
            pageSubtitle.setText("Keep your wishes close, and help make your friends' wishes come true.");
            
            friendBackBtn.setVisible(false); 
            friendBackBtn.setManaged(false);
            
            friendBackRow.setVisible(false); 
            friendBackRow.setManaged(false);
            
            myWishListBtn.setVisible(true); 
            myWishListBtn.setManaged(true);
            
            friendsWishlists.setVisible(true); 
            friendsWishlists.setManaged(true);
            
            addWishBtn.setVisible(false); 
            addWishBtn.setManaged(false);
            
            emptyTitle.setText("No friends found");
            emptyDescription.setText("Try another name to find a friend’s wishlist.");
        }
        
        emptyState.setVisible(shown == 0); 
        emptyState.setManaged(shown == 0); 
        updateTabSelection();
        countLabel.setText(selectedFriend != null ? shown + (shown == 1 ? " wish" : " wishes") : isCurrentMyWishlist ? shown + (shown == 1 ? " wish" : " wishes") + " · Scroll to see all" : shown + " friends");
        
        boolean firstWish = selectedFriend == null && isCurrentMyWishlist && query.isEmpty() && Arrays.stream(wishlist).noneMatch(item -> true);
        searchTextField.setVisible(!firstWish); 
        searchTextField.setManaged(!firstWish); 
        countLabel.setVisible(!firstWish); 
        countLabel.setManaged(!firstWish); 
        
        boolean showAddButton = selectedFriend == null && isCurrentMyWishlist && !firstWish;
        addWishBtn.setVisible(showAddButton);
        addWishBtn.setManaged(showAddButton);
        
        if (emptyStateActionBtn != null) { 
            emptyStateActionBtn.setText(firstWish ? "Add your first wish" : "Clear search"); 
            emptyStateActionBtn.getStyleClass().removeAll("iwish-button-primary", "iwish-button-secondary"); 
            emptyStateActionBtn.getStyleClass().add(firstWish ? "iwish-button-primary" : "iwish-button-secondary"); 
            boolean showEmptyAction = firstWish || !query.isEmpty();
            emptyStateActionBtn.setVisible(showEmptyAction);
            emptyStateActionBtn.setManaged(showEmptyAction);
        }
        
        Label emptyIcon = (Label) emptyState.getChildren().get(0); 
        emptyIcon.setVisible(!firstWish); 
        emptyIcon.setManaged(!firstWish); 
        
        emptyState.getStyleClass().remove("iwish-empty-panel");
        
        if (firstWish) 
            emptyState.getStyleClass().add("iwish-empty-panel");
    }
    
    private void loadMyWishlistItems(WishlistItemModel[] items) { 
        loadWishlistItems(items, true);
    }

    private void loadWishlistItems(WishlistItemModel[] items, boolean editable) {
        for (int i=0;i<items.length;i++)
            try { 
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/wishlist_item.fxml")); 
                VBox card = loader.load(); 
                
                Wishlist_itemController controller = loader.getController(); 
                controller.setItem(items[i]); 
                controller.setParent(editable ? this : null); 
                controller.setEditable(editable);

                GridPane.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
                GridPane.setFillWidth(card, true);
                gridPane.add(card, i % 3, i / 3);
            } catch(IOException ex) { 
                showError("Could not display a wishlist item.",ex); 
            } 
    }

    private void loadFriendWishItems(WishlistItemModel[] items) {
        for (int i = 0; i < items.length; i++) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friend_wish_card.fxml"));
                VBox card = loader.load();
                FriendWishCardController controller = loader.getController();
                controller.setItem(items[i], selectedFriend, this);
                GridPane.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
                GridPane.setFillWidth(card, true);
                gridPane.add(card, i % 3, i / 3);
            } catch (IOException ex) {
                showError("Could not display a friend’s wish.", ex);
            }
        }
    }
    
    private void loadMyFriendsWishlists(FriendModel[] items) { 
        for (int i=0;i<items.length;i++) 
            try { 
                FXMLLoader loader=new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friends_wishlists_item.fxml")); 
                HBox card=loader.load(); 
                
                Friends_wishlists_itemController controller = loader.getController();
                controller.setItem(items[i]); 
                controller.setOnOpen(this::showFriendWishlist);

                GridPane.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
                GridPane.setFillWidth(card, true);
                GridPane.setColumnSpan(card, 3);
                gridPane.add(card, 0, i);
            } catch(IOException ex) { 
                showError("Could not display a friend’s wishlist.",ex); 
            } 
    }
    
    private void showError(String message, Exception ex) { 
        System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR,message,ex); 
        new Alert(Alert.AlertType.ERROR,message).show(); 
    }
    
    public void setWishlistItems(java.util.List<WishlistItemModel> items) { 
        wishlist = items == null ? new WishlistItemModel[0] : items.toArray(new WishlistItemModel[0]); 
        refresh(); 
    }

    public void setFriends(java.util.List<FriendModel> items) { 
        friends = items == null ? new FriendModel[0] : items.toArray(new FriendModel[0]); 
        refresh(); 
    }
}
