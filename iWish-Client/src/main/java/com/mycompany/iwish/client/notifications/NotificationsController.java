package com.mycompany.iwish.client.notifications;

import com.mycompany.iwish.client.App;
import com.mycompany.iwish.client.wishlist.WishlistController;
import dashboard.SidebarController;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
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

    /** One notification. Later this will be built from the server's JSON. */
    private static class NotificationItem {
        final String section, title, message, time, actionText;
        final String type;       // GIFT_REVEAL, GIFT_FUNDED, FRIEND_REQUEST
        final int wishId;        // 0 when the notification has no wish
        final String friendRef;  // friend's id or full name (null if none)
        boolean read;

        NotificationItem(String section, String title, String message, String time,
                         boolean read, String actionText, String type, int wishId, String friendRef) {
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
        loadDummyData();   // TODO (next week): replace with the server's GET_NOTIFICATIONS
        refresh();
    }

    private void loadDummyData() {
        items.add(new NotificationItem("TODAY", "A surprise is waiting for you!",
                "Sophie and Ava have a little something to share.", "12 minutes ago", false,
                "Open gift reveal", "GIFT_REVEAL", 1, null));
        items.add(new NotificationItem("YESTERDAY", "A gift for Sophie is fully funded",
                "The Instax Mini 12 is ready for its next chapter.", "Yesterday, 4:32 PM", false,
                "See gift", "GIFT_FUNDED", 2, "Sophie Chen"));
        items.add(new NotificationItem("EARLIER", "Olivia Martin would like to be friends",
                "You have a friend request.", "Monday, 9:18 AM", true,
                "View request", "FRIEND_REQUEST", 0, null));
    }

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
            markRead.setOnAction(e -> {
                n.read = true;
                refresh();
            });
            actions.getChildren().add(markRead);
        }

        HBox card = new HBox(20, circle, texts, actions);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("iwish-card");
        card.setStyle("-fx-background-radius: 24px; -fx-border-radius: 24px; -fx-padding: 22px 28px;");
        return card;
    }

    private void onOpen(NotificationItem n) {
        // TODO (server): send MARK_NOTIFICATION_READ here
        n.read = true;

        try {
            if ("GIFT_REVEAL".equals(n.type)) {
                GiftRevealController.open(n.wishId,
                        "/com/mycompany/iwish/client/notifications/Notifications.fxml");
            } else if ("GIFT_FUNDED".equals(n.type)) {
                // Opens the Wishlist screen directly on this friend's page.
                // TODO later: also open the exact wish using n.wishId
                WishlistController.openFriend(n.friendRef);
            } else if ("FRIEND_REQUEST".equals(n.type)) {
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
        // TODO (next week): tell the server (only dismisses notifications, nothing else)
        items.clear();
        setShown(dialogOverlay, false);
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