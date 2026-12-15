package dashboard;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.chat.ChatController;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import com.mycompany.iwish.client.wishlist.WishlistController;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.mycompany.iwish.client.utils.ConnectionAlert;

public class HomeController {

    @FXML private SidebarController sidebarController;
    @FXML private Label userInitialsLabel, userNameLabel;
    @FXML private Label bannerDateLabel, greetingLabel;
    @FXML private Label wishlistCountLabel, friendsCountLabel, totalGivenLabel;
    @FXML private Label upcomingMonthLabel, upcomingDayLabel;
    @FXML private VBox upcomingDateBox;
    @FXML private HBox takeAPeekBox;
    @FXML private Text birthdayPrefixText, birthdayInText, birthdayIdeasText;
    @FXML private VBox friendsList;

    private String upcomingBirthdayFriendRef;
    private static final DateTimeFormatter BANNER_DATE_FMT =
            DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH);

    @FXML
    private void initialize() {
        if (sidebarController != null) {
            sidebarController.setActive("dashboard");
        }

        if (Session.isLoggedIn() && SocketManager.getInstance().isConnected()) {
            loadFromServer();
        } else {
            loadMock();
        }
    }

    private void loadFromServer() {
        try {
            RequestHandler rh = SocketManager.getInstance().getRequestHandler();
            String resJson = rh.sendRequest("GET_DASHBOARD", null);
            JsonObject res = JsonParser.parseString(resJson).getAsJsonObject();

            if (!res.get("success").getAsBoolean()) {
                loadMock();
                return;
            }

            JsonObject data = res.getAsJsonObject("data");
            String fullName = data.has("userName") && !data.get("userName").isJsonNull()
                    ? data.get("userName").getAsString()
                    : Session.getFullName();
            String profilePicture = data.has("profilePicture")
                    ? (data.get("profilePicture").isJsonNull() ? null : data.get("profilePicture").getAsString())
                    : Session.getProfilePicture();
            if (data.has("profilePicture")) {
                Session.setProfilePicture(profilePicture);
            }

            userInitialsLabel.setText(initialsOf(fullName));
            if (userInitialsLabel.getParent() instanceof StackPane) {
                StackPane box = (StackPane) userInitialsLabel.getParent();
                FriendsController.showPicture(box, profilePicture, 30);
            }
            userNameLabel.setText(fullName);
            bannerDateLabel.setText(LocalDate.now().format(BANNER_DATE_FMT).toUpperCase(Locale.ENGLISH));
            greetingLabel.setText("Good morning, " + firstNameOf(fullName) + ". Ready to make someone's day?");

            wishlistCountLabel.setText(String.valueOf(data.get("wishesCount").getAsInt()));
            friendsCountLabel.setText(String.valueOf(data.get("friendsCount").getAsInt()));
            totalGivenLabel.setText("EGP" + data.get("totalContributed").getAsInt());

            JsonObject upcoming = data.has("upcomingBirthday") && data.get("upcomingBirthday").isJsonObject()
                    ? data.getAsJsonObject("upcomingBirthday")
                    : null;
            applyUpcomingBirthday(upcoming);

            friendsList.getChildren().clear();
            List<HomeData.Friend> list = new ArrayList<>();
            if (data.has("friends") && data.get("friends").isJsonArray()) {
                for (JsonElement el : data.getAsJsonArray("friends")) {
                    JsonObject fObj = el.getAsJsonObject();
                    String name = fObj.has("fullName") && !fObj.get("fullName").isJsonNull()
                            ? fObj.get("fullName").getAsString()
                            : "Friend";
                    String pic = fObj.has("profilePicture") && !fObj.get("profilePicture").isJsonNull()
                            ? fObj.get("profilePicture").getAsString()
                            : null;
                    list.add(new HomeData.Friend(name, initialsOf(name), "#735C7C", "#EFE7FF", "Friend", false, 120, pic));
                }
            } else {
                JsonArray names = data.getAsJsonArray("friendNames");
                if (names != null) {
                    for (JsonElement el : names) {
                        String name = el.getAsString();
                        list.add(new HomeData.Friend(name, initialsOf(name), "#735C7C", "#EFE7FF", "Friend", false, 120));
                    }
                }
            }
            for (HomeData.Friend f : list) {
                friendsList.getChildren().add(buildFriendRow(f));
            }

            loadUnreadCount(rh);
        } catch (Exception e) {
            e.printStackTrace();
            ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
        }
    }

    private void loadUnreadCount(RequestHandler rh) {
        if (sidebarController == null) return;
        try {
            String unreadJson = rh.sendRequest("GET_UNREAD_COUNT", null);
            JsonObject unreadRes = JsonParser.parseString(unreadJson).getAsJsonObject();
            if (unreadRes.get("success").getAsBoolean()) {
                int count = unreadRes.getAsJsonObject("data").get("unreadCount").getAsInt();
                sidebarController.setNotificationCount(count);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadMock() {
        userInitialsLabel.setText(HomeData.USER_INITIALS);
        userNameLabel.setText(HomeData.USER_FULL_NAME);

        bannerDateLabel.setText(HomeData.BANNER_DATE);
        greetingLabel.setText("Good morning, " + HomeData.USER_FIRST + ". Ready to make someone's day?");

        wishlistCountLabel.setText(String.valueOf(HomeData.WISHLIST_COUNT));
        friendsCountLabel.setText(String.valueOf(HomeData.FRIENDS_COUNT));
        totalGivenLabel.setText(HomeData.TOTAL_GIVEN);

        upcomingBirthdayFriendRef = "Sophie Chen";
        setUpcomingCardVisible(true);
        upcomingMonthLabel.setText(HomeData.UPCOMING_MONTH);
        upcomingDayLabel.setText(HomeData.UPCOMING_DAY);
        birthdayPrefixText.setText(HomeData.BIRTHDAY_OWNER + "'s birthday is in ");
        birthdayInText.setText(HomeData.BIRTHDAY_IN);
        birthdayIdeasText.setText(". Her wishlist has " + HomeData.BIRTHDAY_IDEAS + " ideas you'll love.");

        friendsList.getChildren().clear();
        for (HomeData.Friend f : HomeData.FRIENDS) {
            friendsList.getChildren().add(buildFriendRow(f));
        }
    }

    private void applyUpcomingBirthday(JsonObject upcoming) {
        if (upcoming == null) {
            upcomingBirthdayFriendRef = null;
            setUpcomingCardVisible(false);
            upcomingMonthLabel.setText("");
            upcomingDayLabel.setText("");
            birthdayPrefixText.setText("No upcoming friend birthdays yet. Add friends to celebrate together!");
            birthdayInText.setText("");
            birthdayIdeasText.setText("");
            return;
        }

        upcomingBirthdayFriendRef = upcoming.has("userId") && !upcoming.get("userId").isJsonNull()
                ? String.valueOf(upcoming.get("userId").getAsInt())
                : null;

        String fullName = upcoming.has("fullName") && !upcoming.get("fullName").isJsonNull()
                ? upcoming.get("fullName").getAsString()
                : "Friend";
        String firstName = firstNameOf(fullName);
        String month = upcoming.has("month") && !upcoming.get("month").isJsonNull()
                ? upcoming.get("month").getAsString()
                : "";
        int day = upcoming.has("day") && !upcoming.get("day").isJsonNull()
                ? upcoming.get("day").getAsInt()
                : 0;
        long daysUntil = upcoming.has("daysUntil") && !upcoming.get("daysUntil").isJsonNull()
                ? upcoming.get("daysUntil").getAsLong()
                : 0;
        int wishesCount = upcoming.has("wishesCount") && !upcoming.get("wishesCount").isJsonNull()
                ? upcoming.get("wishesCount").getAsInt()
                : 0;

        setUpcomingCardVisible(upcomingBirthdayFriendRef != null);
        upcomingMonthLabel.setText(month);
        upcomingDayLabel.setText(day > 0 ? String.valueOf(day) : "");

        String ideasSentence = formatIdeasSentence(wishesCount);
        if (daysUntil == 0) {
            birthdayPrefixText.setText(firstName + "'s birthday is ");
            birthdayInText.setText("today!");
            birthdayIdeasText.setText(" " + ideasSentence);
        } else {
            birthdayPrefixText.setText(firstName + "'s birthday is in ");
            birthdayInText.setText(daysUntil == 1 ? "1 day" : daysUntil + " days");
            birthdayIdeasText.setText(". " + ideasSentence);
        }
    }

    private void setUpcomingCardVisible(boolean hasUpcoming) {
        if (upcomingDateBox != null) {
            upcomingDateBox.setVisible(hasUpcoming);
            upcomingDateBox.setManaged(hasUpcoming);
        }
        if (takeAPeekBox != null) {
            takeAPeekBox.setVisible(hasUpcoming);
            takeAPeekBox.setManaged(hasUpcoming);
        }
    }

    private static String formatIdeasSentence(int wishesCount) {
        if (wishesCount <= 0) {
            return "Their wishlist has no ideas yet.";
        }
        if (wishesCount == 1) {
            return "Their wishlist has 1 idea you'll love.";
        }
        return "Their wishlist has " + wishesCount + " ideas you'll love.";
    }

    @FXML
    private void onGo(Event event) {
        Object key = ((Node) event.getSource()).getUserData();
        if (key == null) return;

        if ("friend_wishlist".equals(key.toString())) {
            WishlistController.openFriend(upcomingBirthdayFriendRef);
            return;
        }
        if ("friend_wishlists".equals(key.toString())) {
            WishlistController.openFriendsTab();
            return;
        }
        if ("messages".equals(key.toString())) {
            ChatController.openSecretGiftsTab();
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
        FriendsController.showPicture(avatar, f.profilePicture(), 27);

        if (f.online()) {
            Circle dot = new Circle(3.5);
            dot.setStyle("-fx-fill: #71A37A; -fx-stroke: #F8F5FF; -fx-stroke-width: 1;");
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);
            avatar.getChildren().add(dot);
        }
//
//        Label name = new Label(f.name());
//        name.getStyleClass().add("iwish-body");
//        name.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #3C2F52; -fx-padding: 0 "
//                + f.namePad() + " 0 0;");
//
//        Label status = new Label(f.status());
//        status.getStyleClass().add("iwish-body");
//        status.setStyle("-fx-font-size: 8px; -fx-text-fill: #A296B7;");
//
//        HBox row = new HBox(9, avatar, name, status);
//        row.setAlignment(Pos.CENTER_LEFT);
//        row.setStyle("-fx-padding: 7 0 7 0; -fx-cursor: hand;");
//        row.setOnMouseClicked(e -> Navigator.go("friends"));
//        return row;
//    }

            Label name = new Label(f.name());
            name.getStyleClass().add("iwish-body");
            name.setStyle(
                    "-fx-font-size: 10px; " +
                    "-fx-font-weight: bold; " +
                    "-fx-text-fill: #3C2F52;"
            );

            // Fixed-width container for names
            StackPane nameBox = new StackPane(name);
            nameBox.setMinWidth(253);
            nameBox.setPrefWidth(253);
            nameBox.setMaxWidth(253);
            nameBox.setAlignment(Pos.CENTER_LEFT);

            Label status = new Label(f.status());
            status.getStyleClass().add("iwish-body");
            status.setStyle(
                    "-fx-font-size: 8px; " +
                    "-fx-text-fill: #A296B7;"
            );

            HBox row = new HBox(9, avatar, nameBox, status);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 7 0 7 0; -fx-cursor: hand;");
            row.setOnMouseClicked(e -> Navigator.go("friends"));

            return row;
    }

    private static String initialsOf(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private static String firstNameOf(String fullName) {
        if (fullName == null || fullName.isBlank()) return "there";
        return fullName.trim().split("\\s+")[0];
    }
}