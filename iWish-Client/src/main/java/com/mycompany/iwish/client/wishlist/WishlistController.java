package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.chat.ChatController;
import com.mycompany.iwish.client.utils.ConnectionAlert;
import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import com.mycompany.iwish.client.utils.Session;
import dashboard.SidebarController;
import java.io.IOException;
import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ResourceBundle;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.VPos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

public class WishlistController implements Initializable {

    @FXML
    private BorderPane rootPane;
    @FXML
    private VBox mainContent;
    @FXML
    private SidebarController sidebarController;
    @FXML
    private Button addWishBtn;
    @FXML
    private Button myWishListBtn;
    @FXML
    private Button friendsWishlists;
    @FXML
    private TextField searchTextField;
    @FXML
    private FlowPane gridPane;
    @FXML
    private VBox emptyState;
    @FXML
    private Label emptyTitle;
    @FXML
    private Label emptyDescription;
    @FXML
    private Label countLabel;
    @FXML
    private ProgressIndicator loadingIndicator;
    @FXML
    private TextFlow noticeLabel;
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

    private FriendModel[] friends = new FriendModel[0];
    private WishlistItemModel[] wishlist = new WishlistItemModel[0];
    private boolean isCurrentMyWishlist = true;
    private FriendModel selectedFriend;
    private static String pendingFriendName;
    private static boolean pendingFriendsTab;
    private static Integer pendingFriendWishId;
    private final AtomicInteger searchRequest = new AtomicInteger();
    private final AtomicInteger friendRequest = new AtomicInteger();
    private final AtomicInteger activeRequests = new AtomicInteger();

    public static void openFriend(String friendName) {
        if (friendName == null || friendName.isBlank()) {
            return;
        }
        pendingFriendWishId = null;
        pendingFriendsTab = false;
        pendingFriendName = friendName.trim();
        dashboard.Navigator.go("wishlist");
    }

    public static void openFriendWish(int wishId) {
        pendingFriendName = null;
        pendingFriendsTab = false;
        pendingFriendWishId = wishId;
        dashboard.Navigator.go("wishlist");
    }

    public static void openFriendsTab() {
        pendingFriendName = null;
        pendingFriendWishId = null;
        pendingFriendsTab = true;
        dashboard.Navigator.go("wishlist");
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        sidebarController.setActive("wishlist");
        Platform.runLater(() -> {
            noticeLabel.getParent().setVisible(false);
            noticeLabel.getParent().setManaged(false);
            String requestedFriend = pendingFriendName;
            pendingFriendName = null;
            boolean openFriends = pendingFriendsTab;
            pendingFriendsTab = false;
            Integer requestedWishId = pendingFriendWishId;
            pendingFriendWishId = null;

            if (requestedWishId != null) {
                isCurrentMyWishlist = false;
                searchTextField.clear();
                searchTextField.setPromptText("Search friends by name...");
                refresh();
                loadSpecificFriendWish(requestedWishId);
            } else if (requestedFriend != null) {
                isCurrentMyWishlist = false;
                searchTextField.clear();
                searchTextField.setPromptText("Search friends by name...");
                refresh();
                loadFriends(() -> Arrays.stream(friends)
                        .filter(friend -> (friend.getId() != null
                                && friend.getId().equalsIgnoreCase(requestedFriend))
                                || (friend.name != null
                                && friend.name.equalsIgnoreCase(requestedFriend)))
                        .findFirst().ifPresent(this::showFriendWishlist));
            } else if (openFriends) {
                onFriendsWishlists(null);
            } else {
                refresh();
                loadMyWishlist();
            }
        });
    }

    @FXML
    private void onAddWishBtn(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/add_new_wish_popup.fxml"));
            Parent root = loader.load();

            WishlistDialogSupport.ModalDialog dialog = WishlistDialogSupport.createModal(root, addWishBtn.getScene().getWindow());
            dialog.showAndWait();

            WishlistItemModel added = loader.<Add_new_wish_popupController>getController().getNewWish();
            if (added != null) {
                track(WishlistApi.addWish(added)).whenComplete((ignored, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showApiError("Could not add your wish.", error);
                    } else {
                        refreshAfterMutation(added.title + " was added to My Wishlist.",
                                "Your wish was added, but your wishlist could not refresh.");
                    }
                }));
            }
        } catch (IOException ex) {
            showError("Could not open the add wish form.", ex);
        }
    }

    @FXML
    private void onMyWishListBtn(ActionEvent event) {
        friendRequest.incrementAndGet();
        selectedFriend = null;
        isCurrentMyWishlist = true;
        searchTextField.clear();
        searchTextField.setPromptText("Search your wishes...");
        refresh();
        updateTabSelection();
        loadMyWishlist();
    }

    @FXML
    private void onDashboard() {
        dashboard.Navigator.go("dashboard");
    }

    @FXML
    private void onFriendsWishlists(ActionEvent event) {
        friendRequest.incrementAndGet();
        selectedFriend = null;
        isCurrentMyWishlist = false;
        searchTextField.clear();
        searchTextField.setPromptText("Search friends by name...");
        refresh();
        updateTabSelection();
        loadFriends(null);
    }

    @FXML
    private void onBackToFriends() {
        friendRequest.incrementAndGet();
        selectedFriend = null;
        isCurrentMyWishlist = false;
        searchTextField.clear();
        searchTextField.setPromptText("Search friends by name...");
        refresh();
    }

    private void showFriendWishlist(FriendModel friend) {
        int requestNumber = friendRequest.incrementAndGet();
        track(WishlistApi.getFriendWishlist(friend)).whenComplete((items, error) -> Platform.runLater(() -> {
            if (requestNumber != friendRequest.get()) {
                return;
            }
            if (error != null) {
                showApiError("Could not load this friend’s wishlist.", error);
                return;
            }
            displayFriendWishlist(friend, 0, null, items);
        }));
    }

    private void loadSpecificFriendWish(int wishId) {
        if (wishId <= 0) {
            showStyledError("Wishlist", "Could not open that wish", "Choose a valid wish and try again.");
            return;
        }
        int requestNumber = friendRequest.incrementAndGet();
        track(WishlistApi.getFriendWishReference(wishId)).whenComplete((reference, error) -> Platform.runLater(() -> {
            if (requestNumber != friendRequest.get()) {
                return;
            }
            if (error != null) {
                Throwable cause = error;
                while (cause instanceof CompletionException && cause.getCause() != null) {
                    cause = cause.getCause();
                }
                if (cause instanceof WishlistApiException
                        && cause.getMessage() != null
                        && cause.getMessage().startsWith("FRIENDSHIP_REQUIRED:")) {
                    showFriendshipEndedDialog();
                } else {
                    showApiError("Could not open that wish.", error);
                }
                return;
            }
            if (reference == null || reference.userId <= 0) {
                showStyledError("Wishlist", "Could not find that wish", "It may no longer be in a friend's wishlist.");
                return;
            }
            FriendModel friend = new FriendModel(String.valueOf(reference.userId), reference.fullName,
                    0, reference.profilePicture);
            track(WishlistApi.getFriendWishlist(friend)).whenComplete((items, wishlistError) ->
                    Platform.runLater(() -> {
                        if (requestNumber != friendRequest.get()) {
                            return;
                        }
                        if (wishlistError != null) {
                            showApiError("Could not load this friend's wishlist.", wishlistError);
                            return;
                        }
                        displayFriendWishlist(friend, wishId, reference.wishName, items);
                    }));
        }));
    }

    private void displayFriendWishlist(FriendModel friend, int selectedWishId, String selectedWishName,
            List<WishlistItemModel> items) {
        List<WishlistItemModel> allItems = items == null
                ? java.util.Collections.emptyList()
                : items;
        if (selectedWishId > 0 && allItems.stream()
                .noneMatch(item -> item.getBackendWishId() == selectedWishId)) {
            showStyledError("Wishlist", "Could not find that wish",
                    "It may no longer be in this friend's wishlist.");
            return;
        }
        friend.wishes.clear();
        for (WishlistItemModel item : allItems) {
            friend.addWish(item);
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friends_wishlist.fxml"));
            Parent friendPage = loader.load();
            FriendsWishlistController controller = loader.getController();
            controller.setData(friend, this, selectedWishId, selectedWishName);
            selectedFriend = friend;
            isCurrentMyWishlist = false;
            rootPane.setCenter(friendPage);
            WishlistAnimations.reveal(friendPage, 0);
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
        ChatController.openChatWithFriend(selectedFriend.getUserId());
    }

    private void showMainWishlist(boolean showMyWishes) {
        rootPane.setCenter(mainContent);
        WishlistAnimations.reveal(mainContent, 0);
        selectedFriend = null;
        isCurrentMyWishlist = showMyWishes;
        searchTextField.clear();
        searchTextField.setPromptText(showMyWishes ? "Search your wishes..." : "Search friends by name...");
        refresh();

        if (showMyWishes) {
            loadMyWishlist();
        } else {
            loadFriends(null);
        }
    }

    private void updateTabSelection() {
        myWishListBtn.getStyleClass().remove("iwish-tab-active");
        friendsWishlists.getStyleClass().remove("iwish-tab-active");

        if (selectedFriend == null && isCurrentMyWishlist) {
            myWishListBtn.getStyleClass().add("iwish-tab-active");
        }
        if (selectedFriend == null && !isCurrentMyWishlist) {
            friendsWishlists.getStyleClass().add("iwish-tab-active");
        }
    }

    @FXML
    private void onSearchKeyPressed(KeyEvent event) {
        searchWishlist();
    }

    @FXML
    private void onSearchTextField(ActionEvent event) {
        searchWishlist();
    }

    @FXML
    private void clearNotice() {
        noticeLabel.getParent().setVisible(false);
        noticeLabel.getParent().setManaged(false);
    }

    @FXML
    private void onClearSearch() {
        searchTextField.clear();
        searchWishlist();
    }

    @FXML
    private void onEmptyStateAction() {
        if (searchTextField.getText() != null && !searchTextField.getText().isBlank()) {
            onClearSearch();
        } else {
            onAddWishBtn(null);
        }
    }

    void editWish(WishlistItemModel item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/add_new_wish_popup.fxml"));
            Parent root = loader.load();
            Add_new_wish_popupController controller = loader.getController();
            controller.setWishToEdit(item);

            WishlistDialogSupport.ModalDialog dialog = WishlistDialogSupport.createModal(root, addWishBtn.getScene().getWindow());
            dialog.showAndWait();

            WishlistItemModel edited = controller.getNewWish();
            if (edited != null) {
                track(WishlistApi.updateWish(edited)).whenComplete((ignored, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showApiError("Could not save your changes.", error);
                    } else {
                        refreshAfterMutation(edited.title + " was updated.",
                                "Your changes were saved, but your wishlist could not refresh.");
                    }
                }));
            }
        } catch (IOException ex) {
            showError("Could not open the edit wish form.", ex);
        }
    }

    void confirmRemove(WishlistItemModel item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/confirm_remove_wish.fxml"));
            Parent root = loader.load();
            WishlistDialogSupport.ModalDialog dialog = WishlistDialogSupport.createModal(root, addWishBtn.getScene().getWindow());

            ConfirmRemoveWishController controller = loader.getController();
            controller.setItem(item, () -> {
                dialog.close();
                track(WishlistApi.deleteWish(item)).whenComplete((ignored, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showApiError("Could not remove this wish.", error);
                    } else {
                        refreshAfterMutation(item.title + " was removed from your wishlist.",
                                "Your wish was removed, but your wishlist could not refresh.");
                    }
                }));
            });
            controller.setDialog(dialog);
            dialog.showAndWait();
        } catch (IOException ex) {
            showError("Could not open the remove wish confirmation.", ex);
        }
    }

    void contributeToWish(WishlistItemModel item, FriendModel friend, Runnable onUpdated) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/contribute_wish.fxml"));
            Parent root = loader.load();
            WishlistDialogSupport.ModalDialog dialog = WishlistDialogSupport.createModal(root, rootPane.getScene().getWindow());
            ContributeWishController controller = loader.getController();
            controller.setData(item, friend, amount
                    -> ContributionApi.add(item.getBackendWishId(), amount).thenApply(result -> {
                        Platform.runLater(() -> {
                            if (result.total != null) {
                                item.setTotalContributions(result.total.doubleValue());
                            }
                            item.setHasContributions(true);
                            if (onUpdated != null) {
                                onUpdated.run();
                            }
                            if (result.refreshError == null) {
                                showNotice(String.format(java.util.Locale.US,
                                        "EGP %s was added to %s’s gift.", amount.toPlainString(), friend.name));
                            } else {
                                showNotice("Your contribution was saved. Refresh the wishlist to see the updated total.");
                            }
                        });
                        return result;
                    }));
            dialog.showAndWait();
        } catch (IOException ex) {
            showError("Could not open the contribution form.", ex);
        }
    }

    void deliverWish(WishlistItemModel item, FriendModel friend, Runnable onDelivered) {
        if (!item.isFullyFunded()) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/deliver_gift.fxml"));
            Parent root = loader.load();
            WishlistDialogSupport.ModalDialog dialog = WishlistDialogSupport.createModal(root, rootPane.getScene().getWindow());
            DeliverGiftController controller = loader.getController();
            controller.setData(item, friend, (String message, File videoFile)
                    -> GiftApi.deliverWithVideoFile(item.getBackendWishId(), message, videoFile).thenApply(deliveryId -> {
                        Platform.runLater(() -> {
                            item.setDeliveryId(deliveryId > 0 ? deliveryId : null).setDelivered(true);
                            if (onDelivered != null) {
                                onDelivered.run();
                            }
                            showNotice("Your gift for " + friend.name + " was delivered.");
                        });
                        return deliveryId;
                    }));
            dialog.showAndWait();
        } catch (IOException ex) {
            showError("Could not open the gift delivery form.", ex);
        }
    }

    void openSecretGiftChat(WishlistItemModel item, FriendModel friend) {
        if (item == null || item.getBackendWishId() <= 0) {
            return;
        }
        com.mycompany.iwish.client.chat.ChatController.openSecretGiftForWish(item.getBackendWishId());
    }

    private void showNotice(String message) {
        noticeLabel.getChildren().setAll(new Text(message));
        noticeLabel.setVisible(true);
        noticeLabel.setManaged(true);
        noticeLabel.getParent().setVisible(true);
        noticeLabel.getParent().setManaged(true);
    }

    private static boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(java.util.Locale.ROOT).contains(query);
    }

    private void refresh() {
        if (gridPane == null) {
            return;
        }

        gridPane.setRowValignment(selectedFriend == null && isCurrentMyWishlist ? VPos.TOP : VPos.CENTER);
        gridPane.getChildren().clear();
        String query = searchTextField.getText() == null ? "" : searchTextField.getText().trim().toLowerCase();

        int shown;
        if (selectedFriend != null) {
            ArrayList<WishlistItemModel> matches = new ArrayList<>();
            for (WishlistItemModel item : selectedFriend.wishes) {
                if (containsIgnoreCase(item.title, query)
                        || containsIgnoreCase(item.description, query)) {
                    matches.add(item);
                }
            }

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
            for (WishlistItemModel item : wishlist) {
                if (containsIgnoreCase(item.title, query)
                        || containsIgnoreCase(item.description, query)) {
                    matches.add(item);
                }
            }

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
            for (FriendModel friend : friends) {
                if (containsIgnoreCase(friend.name, query)) {
                    matches.add(friend);
                }
            }

            shown = matches.size();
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

        boolean showEmptyState = shown == 0;
        boolean wasEmptyStateVisible = emptyState.isVisible();
        emptyState.setVisible(showEmptyState);
        emptyState.setManaged(showEmptyState);
        if (showEmptyState && !wasEmptyStateVisible) {
            WishlistAnimations.reveal(emptyState, 0);
        }
        updateTabSelection();
        countLabel.setText(selectedFriend != null ? shown + (shown == 1 ? " wish" : " wishes") : isCurrentMyWishlist ? shown + (shown == 1 ? " wish" : " wishes") + " · Scroll to see all" : shown + " friends");

        boolean firstWish = selectedFriend == null && isCurrentMyWishlist && query.isEmpty() && wishlist.length == 0;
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

        if (firstWish) {
            emptyState.getStyleClass().add("iwish-empty-panel");
        }
    }

    private void loadMyWishlistItems(WishlistItemModel[] items) {
        loadWishlistItems(items, true);
    }

    private void loadWishlistItems(WishlistItemModel[] items, boolean editable) {
        for (int i = 0; i < items.length; i++)
            try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/wishlist_item.fxml"));
            VBox card = loader.load();

            Wishlist_itemController controller = loader.getController();
            controller.setItem(items[i]);
            controller.setParent(editable ? this : null);
            controller.setEditable(editable);

            gridPane.getChildren().add(card);
            WishlistAnimations.reveal(card, i);
            WishlistAnimations.addSubtleHover(card);
        } catch (IOException ex) {
            showError("Could not display a wishlist item.", ex);
        }
    }

    private void loadFriendWishItems(WishlistItemModel[] items) {
        for (int i = 0; i < items.length; i++) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friend_wish_card.fxml"));
                VBox card = loader.load();
                FriendWishCardController controller = loader.getController();
                controller.setItem(items[i], selectedFriend, this);
                gridPane.getChildren().add(card);
            WishlistAnimations.reveal(card, i);
            WishlistAnimations.addSubtleHover(card);
            } catch (IOException ex) {
                showError("Could not display a friend’s wish.", ex);
            }
        }
    }

    private void loadMyFriendsWishlists(FriendModel[] items) {
        for (int i = 0; i < items.length; i++) 
            try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/mycompany/iwish/client/wishlist/friends_wishlists_item.fxml"));
            HBox card = loader.load();

            Friends_wishlists_itemController controller = loader.getController();
            controller.setItem(items[i]);
            controller.setOnOpen(this::showFriendWishlist);

            card.setMinWidth(0.0);
            card.setMaxWidth(Double.MAX_VALUE);
            card.prefWidthProperty().bind(gridPane.widthProperty());
            gridPane.getChildren().add(card);
            WishlistAnimations.reveal(card, i);
            WishlistAnimations.addSubtleHover(card);
        } catch (IOException ex) {
            showError("Could not display a friend’s wishlist.", ex);
        }
    }

    private void showError(String message, Exception ex) {
        System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR, message, ex);
        showStyledError("Wishlist", message, "Please try again.");
    }

    public void setWishlistItems(java.util.List<WishlistItemModel> items) {
        wishlist = items == null ? new WishlistItemModel[0] : items.toArray(new WishlistItemModel[0]);
        refresh();
    }

    public void setFriends(java.util.List<FriendModel> items) {
        friends = items == null ? new FriendModel[0] : items.toArray(new FriendModel[0]);
        refresh();
    }

    private void loadMyWishlist() {
        if (!Session.isLoggedIn()) {
            return;
        }
        track(WishlistApi.getMyWishlist()).whenComplete((items, error) -> Platform.runLater(() -> {
            if (error != null) {
                showApiError("Could not load your wishlist.", error);
                return;
            }
            wishlist = items.toArray(new WishlistItemModel[0]);
            refresh();
        }));
    }

    private void loadFriends(Runnable afterLoad) {
        track(WishlistApi.getFriends()).whenComplete((items, error) -> Platform.runLater(() -> {
            if (error != null) {
                showApiError("Could not load your accepted friends.", error);
                return;
            }
            friends = items.toArray(new FriendModel[0]);
            refresh();
            if (afterLoad != null) {
                afterLoad.run();
            }
        }));
    }

    private void searchWishlist() {
        if (selectedFriend != null || !isCurrentMyWishlist) {
            refresh();
            return;
        }
        String keyword = searchTextField.getText() == null ? "" : searchTextField.getText().trim();
        int requestNumber = searchRequest.incrementAndGet();
        java.util.concurrent.CompletableFuture<List<WishlistItemModel>> request = keyword.isEmpty()
                ? WishlistApi.getMyWishlist() : WishlistApi.searchMyWishlist(keyword);
        track(request).whenComplete((items, error) -> Platform.runLater(() -> {
            if (requestNumber != searchRequest.get()) {
                return;
            }
            if (error != null) {
                showApiError("Could not search your wishlist.", error);
                return;
            }
            wishlist = items.toArray(new WishlistItemModel[0]);
            refresh();
        }));
    }

    private void showApiError(String heading, Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR,
                "Wishlist request failed: " + heading, cause);
        String detail;
        if (cause instanceof WishlistApiException) {
            detail = ((WishlistApiException) cause).getUserMessage();
        } else if (cause instanceof IOException) {
            ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
            return;
        } else {
            detail = "An unexpected problem occurred. Please try again.";
        }
        showStyledError("Wishlist request", heading, detail);
    }

    private void refreshAfterMutation(String successMessage, String refreshFailureMessage) {
        track(WishlistApi.getMyWishlist()).whenComplete((items, error) -> Platform.runLater(() -> {
            if (error != null) {
                showApiError(refreshFailureMessage, error);
                return;
            }
            wishlist = items.toArray(new WishlistItemModel[0]);
            refresh();
            showNotice(successMessage);
        }));
    }

    private <T> java.util.concurrent.CompletableFuture<T> track(
            java.util.concurrent.CompletableFuture<T> request) {
        activeRequests.incrementAndGet();
        updateLoadingIndicator();
        return request.whenComplete((result, error) -> Platform.runLater(() -> {
            activeRequests.decrementAndGet();
            updateLoadingIndicator();
        }));
    }

    private void updateLoadingIndicator() {
        if (loadingIndicator == null) {
            return;
        }
        boolean loading = activeRequests.get() > 0;
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }

    private void showFriendshipEndedDialog() {
        ConnectionAlert.showMessage(
                "You’re no longer friends",
                "This person is no longer in your friends list, so their wishlist isn’t available here. "
                + "Send them a new friend request to see their wishes again.",
                "Got it"
        );
    }

    private void showStyledError(String title, String header, String content) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.getButtonTypes().setAll(new ButtonType("Got it", ButtonBar.ButtonData.OK_DONE));
        alert.getDialogPane().getStyleClass().add("iwish-dialog");
        java.net.URL stylesheet = getClass().getResource("/css/style.css");
        if (stylesheet != null) {
            alert.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        }
        if (rootPane != null && rootPane.getScene() != null) {
            alert.initOwner(rootPane.getScene().getWindow());
        }
        alert.show();
    }
}
