package dashboard;

import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;

public class HomeController {

    @FXML private Label userInitialsLabel, userNameLabel;
    @FXML private Label bannerDateLabel, greetingLabel;
    @FXML private Label wishlistCountLabel, friendsCountLabel, totalGivenLabel;
    @FXML private Label upcomingMonthLabel, upcomingDayLabel;
    @FXML private Text birthdayPrefixText, birthdayInText, birthdayIdeasText;
    @FXML private VBox friendsList;

    @FXML
    private void initialize() {
        // Header
        userInitialsLabel.setText(HomeData.USER_INITIALS);
        userNameLabel.setText(HomeData.USER_FULL_NAME);

        // Banner
        bannerDateLabel.setText(HomeData.BANNER_DATE);
        greetingLabel.setText("Good morning, " + HomeData.USER_FIRST + ". Ready to make someone's day?");

        // Stats
        wishlistCountLabel.setText(String.valueOf(HomeData.WISHLIST_COUNT));
        friendsCountLabel.setText(String.valueOf(HomeData.FRIENDS_COUNT));
        totalGivenLabel.setText(HomeData.TOTAL_GIVEN);

        // Coming up soon
        upcomingMonthLabel.setText(HomeData.UPCOMING_MONTH);
        upcomingDayLabel.setText(HomeData.UPCOMING_DAY);
        birthdayPrefixText.setText(HomeData.BIRTHDAY_OWNER + "'s birthday is in ");
        birthdayInText.setText(HomeData.BIRTHDAY_IN);
        birthdayIdeasText.setText(". Her wishlist has " + HomeData.BIRTHDAY_IDEAS + " ideas you'll love.");

        // Friends
        for (HomeData.Friend f : HomeData.FRIENDS) {
            friendsList.getChildren().add(buildFriendRow(f));
        }
    }

    // One handler for every clickable element: the key comes from its userData
    private static final String BIRTHDAY_FRIEND_REF = "Sophie Chen";
    @FXML
    
    private void onGo(Event event) {
        Object key = ((Node) event.getSource()).getUserData();
        if (key == null) return;

        if ("friend_wishlist".equals(key.toString())) {
            // Opens the Wishlist screen directly on the birthday friend's page
            com.mycompany.iwish.client.wishlist.WishlistController
                    .openFriend(BIRTHDAY_FRIEND_REF);
            return;
        }
        if ("friend_wishlists".equals(key.toString())) {
            com.mycompany.iwish.client.wishlist.WishlistController.openFriendsTab();
            return;
        }
        if ("messages".equals(key.toString())) {
            com.mycompany.iwish.client.chat.ChatController.openSecretGiftsTab();
            return;
}

        Navigator.go(key.toString());
    }
    

    

    private HBox buildFriendRow(HomeData.Friend f) {
        StackPane avatar = new StackPane();
        avatar.setMinSize(27, 27);
        avatar.setPrefSize(27, 27);
        avatar.setMaxSize(27, 27);
        avatar.setStyle("-fx-background-color: " + f.avatarBg() + "; -fx-background-radius: 20px;");

        Label initials = new Label(f.initials());
        initials.getStyleClass().add("iwish-body");
        initials.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: " + f.initialsColor() + ";");
        avatar.getChildren().add(initials);

        if (f.online()) {
            Circle dot = new Circle(3.5);
            dot.setStyle("-fx-fill: #71A37A; -fx-stroke: #F8F5FF; -fx-stroke-width: 1;");
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);
            avatar.getChildren().add(dot);
        }

        Label name = new Label(f.name());
        name.getStyleClass().add("iwish-body");
        name.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #3C2F52; -fx-padding: 0 "
                + f.namePad() + " 0 0;");

        Label status = new Label(f.status());
        status.getStyleClass().add("iwish-body");
        status.setStyle("-fx-font-size: 8px; -fx-text-fill: #A296B7;");

        HBox row = new HBox(9, avatar, name, status);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 7 0 7 0; -fx-cursor: hand;");
        row.setOnMouseClicked(e -> Navigator.go("friends"));
        return row;
    }
}
