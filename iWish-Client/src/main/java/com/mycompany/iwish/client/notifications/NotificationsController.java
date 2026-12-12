package com.mycompany.iwish.client.notifications;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.App;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.SocketManager;
import com.mycompany.iwish.client.wishlist.WishlistController;
import dashboard.SidebarController;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class NotificationsController {

    private static final List<String> SECTIONS = List.of("TODAY", "YESTERDAY", "EARLIER");
    private static final String FRIENDS_FXML = "/dashboard/Friends.fxml";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE, h:mm a");

    // Notification types as stored by the server (Notifications.type)
    private static final String SERVER_FRIEND_REQUEST = "FRIEND_REQUEST";
    private static final String SERVER_FUNDING_COMPLETED = "FUNDING_COMPLETED";
    private static final String SERVER_GIFT_READY = "GIFT_READY";
    private static final String SERVER_GIFT_COMPLETE = "GIFT_COMPLETE";

    // Notification types used by this screen's own cards/actions
    private static final String UI_GIFT_REVEAL = "GIFT_REVEAL";
    private static final String UI_GIFT_FUNDED = "GIFT_FUNDED";
    private static final String UI_FRIEND_REQUEST = "FRIEND_REQUEST";

    @FXML private Label unreadPill;
    @FXML private Button markAllButton;
    @FXML private Button clearButton;
    @FXML private ScrollPane scroll;
    @FXML private VBox listBox;
    @FXML private VBox emptyCard;
    @FXML private Label noteLabel;
    @FXML private StackPane dialogOverlay;
    @FXML private SidebarController sidebarController;

    private final List<NotificationItem> items = new ArrayList<>();

    /** One notification, built from the server's JSON. */
    private static class NotificationItem {
        final int notificationId;
        final String section, title, message, time, actionText;
        final String type;       // GIFT_REVEAL, GIFT_FUNDED, FRIEND_REQUEST (for this screen)
        final int wishId;        // 0 when the notification has no wish
        final String friendRef;  // friend's id or full name (null if none)
        boolean read;

        NotificationItem(int notificationId, String section, String title, String message, String time,
                         boolean read, String actionText, String type, int wishId, String friendRef) {
            this.notificationId = notificationId;
            this.section = section;
            this.title = title;
            this.message = message;
            this.time = time;
            this.read = read;
            this.actionText = actionText;
            this.type = type;
            this.wishId = wishId;
            this.friendRef = friendRef;
        }
    }

    @FXML
    private void initialize() {
        sidebarController.setActive("notifications");
        loadNotifications();
    }

    // ---------- Loading from the server ----------

    private void loadNotifications() {
        try {
            RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();
            String responseJson = requestHandler.sendRequest("GET_NOTIFICATIONS", null);
            JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();

            if (!response.get("success").getAsBoolean()) {
                refresh();
                return;
            }

            items.clear();
            JsonElement dataElement = response.get("data");
            if (dataElement != null && dataElement.isJsonArray()) {
                JsonArray rows = dataElement.getAsJsonArray();
                for (JsonElement element : rows) {
                    if (element.isJsonObject()) {
                        items.add(toNotificationItem(element.getAsJsonObject()));
                    }
                }
            }

            refresh();

        } catch (Exception e) {
            e.printStackTrace();
            refresh();
        }
    }

    // Converts one row of the server's GET_NOTIFICATIONS response into a NotificationItem
    private NotificationItem toNotificationItem(JsonObject row) {
        int notificationId = row.get("notificationId").getAsInt();
        String serverType = getString(row, "type");
        String message = getString(row, "message");
        boolean isRead = row.has("isRead") && !row.get("isRead").isJsonNull() && row.get("isRead").getAsBoolean();
        Integer wishId = row.has("wishId") && !row.get("wishId").isJsonNull() ? row.get("wishId").getAsInt() : null;

        LocalDateTime createdAt = parseCreatedAt(getString(row, "createdAt"));
        String section = sectionFor(createdAt);
        String time = timeLabelFor(createdAt);

        String uiType;
        String title;
        String actionText;

        switch (serverType == null ? "" : serverType) {
            case SERVER_GIFT_READY:
                uiType = UI_GIFT_REVEAL;
                title = "A surprise is waiting for you!";
                actionText = "Open gift reveal";
                break;
            case SERVER_FUNDING_COMPLETED:
            case SERVER_GIFT_COMPLETE:
                uiType = UI_GIFT_FUNDED;
                title = "A gift is fully funded";
                actionText = "See gift";
                break;
            case SERVER_FRIEND_REQUEST:
                uiType = UI_FRIEND_REQUEST;
                title = "You have a new friend request";
                actionText = "View request";
                break;
            default:
                uiType = serverType == null ? "" : serverType;
                title = "Notification";
                actionText = "View";
                break;
        }

        return new NotificationItem(
                notificationId,
                section,
                title,
                message == null ? "" : message,
                time,
                isRead,
                actionText,
                uiType,
                wishId == null ? 0 : wishId,
                null
        );
    }

    private String getString(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : null;
    }

    private LocalDateTime parseCreatedAt(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(raw);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    private String sectionFor(LocalDateTime createdAt) {
        LocalDate day = createdAt.toLocalDate();
        LocalDate today = LocalDate.now();
        if (day.isEqual(today)) {
            return "TODAY";
        }
        if (day.isEqual(today.minusDays(1))) {
            return "YESTERDAY";
        }
        return "EARLIER";
    }

    private String timeLabelFor(LocalDateTime createdAt) {
        LocalDate day = createdAt.toLocalDate();
        LocalDate today = LocalDate.now();
        if (day.isEqual(today)) {
            return createdAt.format(TIME_FORMAT);
        }
        if (day.isEqual(today.minusDays(1))) {
            return "Yesterday, " + createdAt.format(TIME_FORMAT);
        }
        return createdAt.format(DAY_FORMAT);
    }

    // ---------- Rendering ----------

    // Rebuilds the whole screen from the `items` list
    private void refresh() {
        long unread = items.stream().filter(n -> !n.read).count();
        boolean empty = items.isEmpty();

        unreadPill.setText(unread + " unread");
        sidebarController.setNotificationCount((int) unread);
        setShown(unreadPill, unread > 0);
        setShown(markAllButton, unread > 0);
        setShown(clearButton, !empty);
        setShown(scroll, !empty);
        setShown(noteLabel, !empty);
        setShown(emptyCard, empty);

        listBox.getChildren().clear();
        for (String section : SECTIONS) {
            List<NotificationItem> group = items.stream().filter(n -> n.section.equals(section)).collect(Collectors.toList());
            if (group.isEmpty()) {
                continue;
            }
            Label header = new Label(section);
            header.getStyleClass().add("iwish-label");
            VBox.setMargin(header, new Insets(12, 0, 0, 4));
            listBox.getChildren().add(header);
            for (NotificationItem n : group) {
                listBox.getChildren().add(buildCard(n));
            }
        }
    }

    private Node buildCard(NotificationItem n) {
        // Left: status circle
        Label mark = new Label(n.read ? "✓" : "•");
        mark.setStyle("-fx-font-size: 18px; -fx-text-fill: " + (n.read ? "-iwish-success" : "-iwish-accent") + ";");
        StackPane circle = new StackPane(mark);
        circle.setStyle("-fx-background-radius: 999px; -fx-min-width: 44px; -fx-min-height: 44px;"
                + "-fx-max-width: 44px; -fx-max-height: 44px; -fx-background-color: "
                + (n.read ? "-iwish-background-secondary" : "-iwish-background") + ";");

        // Middle: texts
        Label title = new Label(n.title);
        title.getStyleClass().add("iwish-body-large");
        Label message = new Label(n.message);
        message.getStyleClass().add("iwish-body");
        message.setStyle("-fx-text-fill: -iwish-text-secondary;");
        Label time = new Label(n.time + " · " + (n.read ? "Read" : "Unread"));
        time.getStyleClass().add("iwish-body");
        time.setStyle("-fx-text-fill: " + (n.read ? "-iwish-success" : "-iwish-accent") + ";");
        VBox texts = new VBox(8, title, message, time);
        HBox.setHgrow(texts, Priority.ALWAYS);

        // Right: action + mark as read
        Button action = new Button(n.actionText);
        action.getStyleClass().add("iwish-button-secondary");
        action.setMinWidth(180);
        action.setOnAction(e -> onOpen(n));
        VBox actions = new VBox(10, action);
        actions.setAlignment(Pos.TOP_CENTER);
        if (!n.read) {
            Button markRead = new Button("Mark as read");
            markRead.setStyle("-fx-background-color: transparent; -fx-text-fill: -iwish-accent; -fx-cursor: hand;");
            markRead.setOnAction(e -> markAsRead(n));
            actions.getChildren().add(markRead);
        }

        HBox card = new HBox(20, circle, texts, actions);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("iwish-card");
        card.setStyle("-fx-background-radius: 24px; -fx-border-radius: 24px; -fx-padding: 22px 28px;");
        return card;
    }

    // ---------- Actions that talk to the server ----------

    private void markAsRead(NotificationItem n) {
        if (n.read) {
            return;
        }
        n.read = true;
        refresh();

        try {
            RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("notificationId", n.notificationId);
            requestHandler.sendRequest("MARK_NOTIFICATION_READ", data);
        } catch (Exception e) {
            e.printStackTrace();
            // The local state already shows it as read; a failed sync here is not
            // worth bothering the person with.
        }
    }

    private void onOpen(NotificationItem n) {
        markAsRead(n);

        try {
            if (UI_GIFT_REVEAL.equals(n.type)) {
                GiftRevealController.open(n.wishId,
                        "/com/mycompany/iwish/client/notifications/Notifications.fxml");
            } else if (UI_GIFT_FUNDED.equals(n.type)) {
                WishlistController.openFriendsTab();
            } else if (UI_FRIEND_REQUEST.equals(n.type)) {
                App.setRootResource(FRIENDS_FXML);
            } else {
                System.out.println("Unknown notification type: " + n.type);
                refresh();
            }
        } catch (Exception e) {
            System.err.println("Could not open screen for: " + n.title);
            e.printStackTrace();
            refresh();
        }
    }

    // ---------- FXML handlers ----------
    @FXML
    private void onMarkAllRead() {
        items.forEach(n -> n.read = true);
        refresh();

        try {
            RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();
            requestHandler.sendRequest("MARK_ALL_NOTIFICATIONS_READ", null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onClearClicked() {
        setShown(dialogOverlay, true);
    }

    @FXML
    private void onKeepNotifications() {
        setShown(dialogOverlay, false);
    }

    @FXML
    private void onConfirmClear() {
        setShown(dialogOverlay, false);

        try {
            RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();
            String responseJson = requestHandler.sendRequest("CLEAR_NOTIFICATIONS", null);
            JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();

            if (response.get("success").getAsBoolean()) {
                items.clear();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        refresh();
    }

    @FXML
    private void onBackToDashboard() {
        try {
            App.setRoot("home");
        } catch (Exception e) {
            System.out.println("Dashboard screen not ready yet");
        }
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}