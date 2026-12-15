package dashboard;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.chat.ChatController;
import com.mycompany.iwish.client.utils.ConnectionAlert;
import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import com.mycompany.iwish.client.wishlist.WishlistController;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Side;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FriendsController {

    private static final String[] TONES = {"purple", "green", "gold", "rose"};

    private static class FriendItem {
        final int userId;
        final String name, initials, tone, since;
        final boolean online;
        final int wishes;
        String picture;

        FriendItem(int userId, String name, String initials, String tone,
                   boolean online, int wishes, String since) {
            this.userId = userId;
            this.name = name;
            this.initials = initials;
            this.tone = tone;
            this.online = online;
            this.wishes = wishes;
            this.since = since;
        }
    }

    private static class RequestItem {
        final int userId;
        final String name, initials, initialsColor, avatarBg, message;
        String picture;

        RequestItem(int userId, String name, String initials,
                    String initialsColor, String avatarBg, String message) {
            this.userId = userId;
            this.name = name;
            this.initials = initials;
            this.initialsColor = initialsColor;
            this.avatarBg = avatarBg;
            this.message = message;
        }
    }

    @FXML private SidebarController sidebarController;
    @FXML private VBox pageContent;
    @FXML private Button addFriendBtn;
    @FXML private GridPane friendsGrid;
    @FXML private VBox requestsList;
    @FXML private TextField searchField;
    @FXML private Label friendsCountLabel;
    @FXML private Label circleCountLabel;
    @FXML private Label requestsCountLabel;
    @FXML private StackPane addFriendDialog;
    @FXML private AddFriendDialogController addFriendDialogController;

    private final List<FriendItem> friends = new ArrayList<>();
    private final List<RequestItem> requests = new ArrayList<>();

    private boolean firstRender = true;

    @FXML
    private void initialize() {
        sidebarController.setActive("friends");
        searchField.textProperty().addListener((o, a, b) -> renderFriends(b));
        addFriendDialogController.setOnSend(this::onSendFriendRequest);

        if (addFriendBtn != null) addPressEffect(addFriendBtn);

        if (Session.isLoggedIn() && SocketManager.getInstance().isConnected()) {
            loadFromServer();
        } else {
            loadMock();
        }

        // دخول أقسام الصفحة واحد ورا التاني
        if (pageContent != null) {
            for (int i = 0; i < pageContent.getChildren().size(); i++) {
                animateIn(pageContent.getChildren().get(i), i);
            }
        }
    }

    // ===================== ANIMATION HELPERS =====================

    
    private static void animateIn(Node node, int index) {
        node.setOpacity(0);
        node.setTranslateY(18);

        FadeTransition fade = new FadeTransition(Duration.millis(380), node);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(380), node);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition pt = new ParallelTransition(fade, slide);
        pt.setDelay(Duration.millis(Math.min(index, 8) * 70));
        pt.play();
    }

    
    private static void addHoverLift(Node node) {
        ScaleTransition in = new ScaleTransition(Duration.millis(160), node);
        in.setToX(1.025);
        in.setToY(1.025);
        ScaleTransition out = new ScaleTransition(Duration.millis(160), node);
        out.setToX(1);
        out.setToY(1);

        node.setOnMouseEntered(e -> { out.stop(); in.playFromStart(); });
        node.setOnMouseExited(e -> { in.stop(); out.playFromStart(); });
    }

    
    private static void addPressEffect(Node node) {
        node.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            node.setScaleX(0.95);
            node.setScaleY(0.95);
        });
        node.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(140), node);
            st.setToX(1);
            st.setToY(1);
            st.play();
        });
    }

    
    private static void playPopIn(Node card) {
        card.setOpacity(0);
        card.setScaleX(0.88);
        card.setScaleY(0.88);

        FadeTransition fade = new FadeTransition(Duration.millis(220), card);
        fade.setToValue(1);

        ScaleTransition scale = new ScaleTransition(Duration.millis(260), card);
        scale.setToX(1);
        scale.setToY(1);
        scale.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(fade, scale).play();
    }

    

    private void confirmRemoveFriend(FriendItem f) {

        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);

        Window.getWindows().stream()
                .filter(Window::isFocused)
                .findFirst()
                .ifPresent(stage::initOwner);

        Label icon = new Label("♡");
        icon.setMinSize(52, 52);
        icon.setAlignment(Pos.CENTER);
        icon.setStyle(
                "-fx-background-color: #FFEEF0;" +
                "-fx-background-radius: 999px;" +
                "-fx-text-fill: #FF8F9C;" +
                "-fx-font-size: 25px;"
        );

        Label heading = new Label("Remove friend?");
        heading.setStyle(
                "-fx-font-family: 'DM Serif Display', 'Georgia';" +
                "-fx-font-size: 22px;" +
                "-fx-text-fill: #3C2F52;"
        );

        Label body = new Label(
                "Are you sure you want to remove " +
                f.name + " from your friends?"
        );
        body.setWrapText(true);
        body.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #7E6F96;" +
                "-fx-text-alignment: center;"
        );

        Button cancel = new Button("Keep friend");
        cancel.setStyle(
                "-fx-background-color: #F3F0F7;" +
                "-fx-background-radius: 999px;" +
                "-fx-text-fill: #3C2F52;" +
                "-fx-font-size: 10px;" +
                "-fx-padding: 9 18;" +
                "-fx-cursor: hand;"
        );
        cancel.setOnAction(e -> stage.close());
        addPressEffect(cancel);

        Button remove = new Button("Remove");
        remove.setStyle(
                "-fx-background-color: #FF8F9C;" +
                "-fx-background-radius: 999px;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 9 22;" +
                "-fx-cursor: hand;"
        );
        remove.setOnAction(e -> {
            stage.close();
            onRemoveFriend(f);
        });
        addPressEffect(remove);

        HBox buttons = new HBox(10, cancel, remove);
        buttons.setAlignment(Pos.CENTER);

        VBox card = new VBox(14, icon, heading, body, buttons);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(350);
        card.setMaxWidth(350);
        card.setPadding(new Insets(28));
        card.setStyle(
                "-fx-background-color: #FFFDFA;" +
                "-fx-background-radius: 24px;" +
                "-fx-border-color: #F0E9FB;" +
                "-fx-border-radius: 24px;"
        );

        StackPane root = new StackPane(card);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: transparent;");

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        stage.setScene(scene);
        stage.setOnShown(ev -> playPopIn(card));
        stage.showAndWait();
    }

    

    private void loadFromServer() {
        try {
            RequestHandler rh = SocketManager.getInstance().getRequestHandler();
            String resJson = rh.sendRequest("GET_FRIENDS_PAGE", null);
            JsonObject res = JsonParser.parseString(resJson).getAsJsonObject();

            if (!res.get("success").getAsBoolean()) {
                showAlert(Alert.AlertType.ERROR, "Error", res.get("message").getAsString());
                return;
            }

            JsonObject data = res.getAsJsonObject("data");
            friends.clear();
            JsonArray friendsArr = data.getAsJsonArray("friends");
            if (friendsArr != null) {
                for (int i = 0; i < friendsArr.size(); i++) {
                    JsonObject f = friendsArr.get(i).getAsJsonObject();
                    String name = f.get("fullName").getAsString();
                    String createdAt = f.has("createdAt") && !f.get("createdAt").isJsonNull()
                            ? f.get("createdAt").getAsString()
                            : "";
                    String since = createdAt.length() >= 10
                            ? "Friends since " + createdAt.substring(0, 10)
                            : "Friends";
                    FriendItem item = new FriendItem(
                            f.get("userId").getAsInt(),
                            name,
                            initialsOf(name),
                            TONES[i % TONES.length],
                            false,
                            f.get("wishesCount").getAsInt(),
                            since
                    );
                    if (f.has("profilePicture") && !f.get("profilePicture").isJsonNull())
                        item.picture = f.get("profilePicture").getAsString();
                    friends.add(item);
                }
            }

            requests.clear();
            JsonArray reqArr = data.getAsJsonArray("requests");
            if (reqArr != null) {
                for (JsonElement el : reqArr) {
                    JsonObject r = el.getAsJsonObject();
                    String name = r.get("fullName").getAsString();
                    RequestItem item = new RequestItem(
                            r.get("userId").getAsInt(),
                            name,
                            initialsOf(name),
                            "#6B5B95",
                            "#EFE7FF",
                            "Would love to be friends"
                    );
                    if (r.has("profilePicture") && !r.get("profilePicture").isJsonNull())
                        item.picture = r.get("profilePicture").getAsString();
                    requests.add(item);
                }
            }

            renderRequests();
            renderFriends(searchField.getText());
            loadUnreadCount(rh);
        } catch (Exception e) {
            e.printStackTrace();
            ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
        }
    }

    private void loadUnreadCount(RequestHandler rh) {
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
        sidebarController.setNotificationCount(FriendsData.SIDEBAR_NOTIFICATIONS);
        friends.clear();
        for (FriendsData.Friend f : FriendsData.FRIENDS) {
            friends.add(new FriendItem(-1, f.name(), f.initials(), f.tone(), f.online(), f.wishes(), f.since()));
        }
        requests.clear();
        for (FriendsData.FriendRequest r : FriendsData.REQUESTS) {
            requests.add(new RequestItem(-1, r.name(), r.initials(), r.initialsColor(), r.avatarBg(), r.message()));
        }
        renderRequests();
        renderFriends(searchField.getText());
    }

    // ===================== ACTIONS =====================

    @FXML
    private void onAddFriend(ActionEvent e) {
        addFriendDialogController.show();
    }

    private void onSendFriendRequest(String email) {
        if (!Session.isLoggedIn() || !SocketManager.getInstance().isConnected()) {
            showAlert(Alert.AlertType.INFORMATION, "Friend Request", "Friend request sent to " + email);
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("email", email);
            String resJson = SocketManager.getInstance().getRequestHandler()
                    .sendRequest("SEND_FRIEND_REQUEST", payload);
            JsonObject res = JsonParser.parseString(resJson).getAsJsonObject();
            boolean ok = res.get("success").getAsBoolean();
            showAlert(ok ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING,
                    "Friend Request", res.get("message").getAsString());
        } catch (Exception ex) {
            ex.printStackTrace();
            ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
        }
    }

    private void onAccept(RequestItem r) {
        if (Session.isLoggedIn() && SocketManager.getInstance().isConnected() && r.userId > 0) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("requesterId", r.userId);
                String resJson = SocketManager.getInstance().getRequestHandler()
                        .sendRequest("ACCEPT_FRIEND_REQUEST", payload);
                JsonObject res = JsonParser.parseString(resJson).getAsJsonObject();
                if (res.get("success").getAsBoolean()) {
                    loadFromServer();
                } else {
                    showAlert(Alert.AlertType.WARNING, "Accept Request", res.get("message").getAsString());
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
            }
            return;
        }

        requests.remove(r);
        friends.add(0, new FriendItem(-1, r.name, r.initials, "purple", false, 0, "Friends since today"));
        renderRequests();
        renderFriends(searchField.getText());
    }

    private void onDecline(RequestItem r) {
        if (Session.isLoggedIn() && SocketManager.getInstance().isConnected() && r.userId > 0) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("requesterId", r.userId);
                String resJson = SocketManager.getInstance().getRequestHandler()
                        .sendRequest("DECLINE_FRIEND_REQUEST", payload);
                JsonObject res = JsonParser.parseString(resJson).getAsJsonObject();
                if (res.get("success").getAsBoolean()) {
                    loadFromServer();
                } else {
                    showAlert(Alert.AlertType.WARNING, "Decline Request", res.get("message").getAsString());
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
            }
            return;
        }

        requests.remove(r);
        renderRequests();
    }

    private void onRemoveFriend(FriendItem f) {
        if (Session.isLoggedIn() && SocketManager.getInstance().isConnected() && f.userId > 0) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("friendId", f.userId);
                String resJson = SocketManager.getInstance().getRequestHandler()
                        .sendRequest("REMOVE_FRIEND", payload);
                JsonObject res = JsonParser.parseString(resJson).getAsJsonObject();
                if (res.get("success").getAsBoolean()) {
                    loadFromServer();
                } else {
                    showAlert(Alert.AlertType.WARNING, "Remove Friend", res.get("message").getAsString());
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
            }
            return;
        }

        friends.remove(f);
        renderFriends(searchField.getText());
    }

    private void updateRequestsCount() {
        requestsCountLabel.setText(String.valueOf(requests.size()));
    }

    // ===================== RENDERING =====================

    private void renderRequests() {
        requestsList.getChildren().clear();
        for (int i = 0; i < requests.size(); i++) {
            HBox row = buildRequestRow(requests.get(i), i == requests.size() - 1);
            requestsList.getChildren().add(row);
            animateIn(row, i);
        }
        updateRequestsCount();
    }

    private HBox buildRequestRow(RequestItem r, boolean last) {
        StackPane avatar = new StackPane();
        fixSize(avatar, 36);
        avatar.setStyle("-fx-background-color: " + r.avatarBg + "; -fx-background-radius: 999px;");
        Label ini = new Label(r.initials);
        ini.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: " + r.initialsColor + ";");
        avatar.getChildren().add(ini);
        showPicture(avatar, r.picture, 36);

        Label name = new Label(r.name);
        name.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #3C2F52;");
        Label msg = new Label(r.message);
        msg.setStyle("-fx-font-size: 8px; -fx-text-fill: #A296B7;");
        VBox info = new VBox(2, name, msg);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button accept = new Button("\u2713  Accept");
        accept.setStyle("-fx-background-color: #FF8F9C; -fx-background-radius: 999px; -fx-text-fill: white; "
                + "-fx-font-size: 9px; -fx-font-weight: bold; -fx-padding: 7 18 7 18; -fx-cursor: hand;");
        accept.setOnAction(e -> onAccept(r));
        addPressEffect(accept);

        Button decline = new Button("Decline");
        decline.setStyle("-fx-background-color: transparent; -fx-text-fill: #5B4B73; "
                + "-fx-font-size: 9px; -fx-font-weight: bold; -fx-cursor: hand;");
        decline.setOnAction(e -> onDecline(r));
        addPressEffect(decline);

        HBox row = new HBox(12, avatar, info, accept, decline);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 10 0 10 0;"
                + (last ? "" : " -fx-border-color: transparent transparent #F3EEFB transparent;"));
        return row;
    }

    private void renderFriends(String filter) {
        friendsGrid.getChildren().clear();
        String q = filter == null ? "" : filter.trim().toLowerCase();
        List<FriendItem> shown = new ArrayList<>();
        for (FriendItem f : friends) {
            if (f.name.toLowerCase().contains(q)) shown.add(f);
        }

        boolean animate = firstRender;
        for (int i = 0; i < shown.size(); i++) {
            VBox card = buildCard(shown.get(i));
            GridPane.setHgrow(card, Priority.ALWAYS);
            friendsGrid.add(card, i % 3, i / 3);

            if (animate) animateIn(card, i);
            addHoverLift(card);
        }
        if (!shown.isEmpty()) firstRender = false;

        int total = friends.size();
        friendsCountLabel.setText(total + " friends");
        circleCountLabel.setText(String.valueOf(total));
    }

    private VBox buildCard(FriendItem f) {
        Label initials = styled(new Label(f.initials), "friends-initials", "friends-initials-" + f.tone);
        StackPane avatar = styled(new StackPane(initials), "friends-avatar");
        fixSize(avatar, 54);
        showPicture(avatar, f.picture, 54);
        if (f.online) {
            Circle dot = styled(new Circle(4), "friends-online-dot");
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);
            StackPane.setMargin(dot, new Insets(0, 3, 3, 0));
            avatar.getChildren().add(dot);
        }

        Label more = styled(new Label("•••"), "friends-more");

        more.setOnMouseClicked(e -> {
            ContextMenu menu = new ContextMenu();
            menu.getStyleClass().add("friend-menu");

            Label deleteIcon = new Label("⌫");
            deleteIcon.setStyle("-fx-font-size: 14px;");

            Label deleteText = new Label("Remove friend");
            deleteText.setStyle(
                    "-fx-font-size: 10px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #3C2F52;"
            );

            HBox deleteContent = new HBox(9, deleteIcon, deleteText);
            deleteContent.setAlignment(Pos.CENTER_LEFT);
            deleteContent.setPadding(new Insets(9, 14, 9, 14));
            deleteContent.setStyle(
                    "-fx-background-color: transparent;" +
                    "-fx-background-radius: 8px;" +
                    "-fx-cursor: hand;"
            );

            deleteContent.setOnMouseEntered(ev ->
                    deleteContent.setStyle(
                            "-fx-background-color: #FFEEF0;" +
                            "-fx-background-radius: 8px;" +
                            "-fx-cursor: hand;"
                    )
            );

            deleteContent.setOnMouseExited(ev ->
                    deleteContent.setStyle(
                            "-fx-background-color: transparent;" +
                            "-fx-background-radius: 8px;" +
                            "-fx-cursor: hand;"
                    )
            );

            CustomMenuItem removeItem = new CustomMenuItem(deleteContent, false);
            removeItem.getStyleClass().add("friend-menu-item");
            removeItem.setOnAction(ev -> confirmRemoveFriend(f));

            menu.getItems().add(removeItem);
            menu.show(more, Side.BOTTOM, 0, 4);
            playPopIn(deleteContent);
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox top = new HBox(avatar, sp, more);
        top.setAlignment(Pos.TOP_LEFT);

        Label name = styled(new Label(f.name), "iwish-body-large", "friends-strong");
        Label since = styled(new Label(f.since), "iwish-body-small");

        StackPane bookBox = icon("M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1 0-5H20M10 2v8l3-3 3 3V2", 14, 0.55);
        Label wishes = styled(new Label(f.wishes + " wishes on their list"), "iwish-body-small");
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        HBox dots = new HBox(-6);
        for (int i = 0; i < 3; i++) dots.getChildren().add(styled(new Circle(7), "friends-wish-dot"));
        HBox wishRow = styled(new HBox(8, bookBox, wishes, sp2, dots), "friends-wish-row");
        wishRow.setAlignment(Pos.CENTER_LEFT);
        wishRow.setOnMouseClicked(e -> WishlistController.openFriend(f.name));

        Button msg = styled(new Button("Message"), "friends-message-btn");
        msg.setMaxWidth(Double.MAX_VALUE);
        msg.setGraphic(icon("M7.9 20A9 9 0 1 0 4 16.1L2 22z", 12, 0.5));
        msg.setGraphicTextGap(8);
        msg.setOnAction(e -> ChatController.openChatWithFriend(f.userId));
        addPressEffect(msg);

        return styled(new VBox(8, top, name, since, wishRow, msg),
                "iwish-card", "iwish-shadow-subtle", "friends-card");
    }

    

    private static void showAlert(Alert.AlertType type, String title, String message) {
        boolean success = type == Alert.AlertType.INFORMATION;

        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);
        Window.getWindows().stream()
                .filter(Window::isFocused)
                .findFirst()
                .ifPresent(stage::initOwner);

        Label icon = new Label(success ? "✓" : "!");
        icon.setMinSize(52, 52);
        icon.setAlignment(Pos.CENTER);
        icon.setStyle("-fx-background-color: #FFEEF0; -fx-background-radius: 999px; "
                + "-fx-text-fill: #FF8F9C; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label heading = new Label(title);
        heading.setStyle("-fx-font-family: 'DM Serif Display', 'Georgia', serif; "
                + "-fx-font-size: 22px; -fx-text-fill: #3C2F52;");

        Label body = new Label(message);
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 12px; -fx-text-fill: #7E6F96; -fx-text-alignment: center;");

        Button ok = new Button("Got it");
        ok.setDefaultButton(true);
        ok.setCancelButton(true);
        ok.setStyle("-fx-background-color: #FF8F9C; -fx-background-radius: 999px; -fx-text-fill: white; "
                + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 10 36 10 36; -fx-cursor: hand;");
        ok.setOnAction(e -> stage.close());
        addPressEffect(ok);

        VBox card = new VBox(12, icon, heading, body, ok);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(340);
        card.setMaxWidth(340);
        card.setPadding(new Insets(28));
        card.setStyle(
                "-fx-background-color: #FFFDFA;" +
                "-fx-background-radius: 24px;" +
                "-fx-border-color: #F0E9FB;" +
                "-fx-border-radius: 24px;"
        );

        StackPane root = new StackPane(card);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: transparent;");

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        stage.setScene(scene);
        stage.setOnShown(ev -> playPopIn(card));
        stage.showAndWait();
    }

    

    private static final String AVATAR_PATH_KEY = "iwish.avatarPath";

    public static void showPicture(StackPane box, String picture, double size) {
        if (box == null) return;
        if (picture == null || picture.isBlank()) {
            box.getProperties().remove(AVATAR_PATH_KEY);
            clearAvatarImage(box);
            return;
        }

        String trimmed = picture.trim();
        box.getProperties().put(AVATAR_PATH_KEY, trimmed);
        clearAvatarImage(box);

        if (trimmed.startsWith("data:")) {
            try {
                int comma = trimmed.indexOf(',');
                if (comma < 0) return;
                byte[] bytes = Base64.getMimeDecoder().decode(trimmed.substring(comma + 1));
                Image img = new Image(new ByteArrayInputStream(bytes));
                if (!img.isError() && img.getWidth() > 0 && img.getHeight() > 0) {
                    applyAvatarImage(box, new ImageView(), img, size);
                }
            } catch (Exception ex) {
                System.err.println("showPicture failed: " + ex);
            }
            return;
        }

        ImageView iv = new ImageView();
        MediaLoader.loadImageAsync(trimmed, iv, loaded -> {
            if (!Objects.equals(box.getProperties().get(AVATAR_PATH_KEY), trimmed)) {
                return;
            }
            if (loaded == null || loaded.isError() || loaded.getWidth() <= 0 || loaded.getHeight() <= 0) {
                clearAvatarImage(box);
                return;
            }
            applyAvatarImage(box, iv, loaded, size);
        });
    }

    private static void clearAvatarImage(StackPane box) {
        box.getChildren().removeIf(n -> n instanceof ImageView);
        for (Node child : box.getChildren()) {
            if (child instanceof Label) {
                child.setVisible(true);
            }
        }
    }

    private static void applyAvatarImage(StackPane box, ImageView iv, Image img, double size) {
        double w = img.getWidth(), h = img.getHeight();
        double side = Math.min(w, h);

        iv.setImage(img);
        iv.setViewport(new Rectangle2D((w - side) / 2, (h - side) / 2, side, side));
        iv.setFitWidth(size);
        iv.setFitHeight(size);
        iv.setPreserveRatio(false);
        iv.setSmooth(true);
        iv.setClip(new Circle(size / 2, size / 2, size / 2));

        box.getChildren().removeIf(n -> n instanceof ImageView);
        for (Node child : box.getChildren()) {
            if (child instanceof Label) {
                child.setVisible(false);
            }
        }
        int insertIndex = 0;
        while (insertIndex < box.getChildren().size()
                && !(box.getChildren().get(insertIndex) instanceof Circle)) {
            insertIndex++;
        }
        box.getChildren().add(insertIndex, iv);
    }

    private static String initialsOf(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private static StackPane icon(String path, double box, double scale) {
        SVGPath p = styled(new SVGPath(), "friends-icon");
        p.setContent(path);
        p.setScaleX(scale);
        p.setScaleY(scale);
        StackPane sp = new StackPane(new Group(p));
        fixSize(sp, box);
        return sp;
    }

    private static void fixSize(Region r, double s) {
        r.setMinSize(s, s);
        r.setPrefSize(s, s);
        r.setMaxSize(s, s);
    }

    private static <T extends Node> T styled(T node, String... classes) {
        node.getStyleClass().addAll(classes);
        return node;
    }
}