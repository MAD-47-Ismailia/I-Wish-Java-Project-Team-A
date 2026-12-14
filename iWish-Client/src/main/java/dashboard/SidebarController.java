package dashboard;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.SocketManager;

import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

import java.util.function.Consumer;
import com.mycompany.iwish.client.utils.UnreadMessages;
import javafx.scene.shape.Circle;

public class SidebarController {

    @FXML private Button dashboardBtn;
    @FXML private Button wishlistBtn;
    @FXML private Button friendsBtn;
    @FXML private Button messagesBtn;
    @FXML private Button notificationsBtn;
    @FXML private Button settingsBtn;
    @FXML private StackPane notificationsBadge;
    @FXML private Label notificationsBadgeLabel;
    @FXML private Circle messagesDot;

    private static final String BASE =
            "-fx-background-radius: 16px; -fx-padding: 10.5 11 10.5 11; -fx-font-size: 13px;";

    private static final PseudoClass SELECTED =
            PseudoClass.getPseudoClass("selected");

    private Consumer<String> onNavigate = Navigator::go;

    @FXML
    private void initialize() {
        setNotificationCount(0);
        loadNotificationCount();
        setMessagesDot(UnreadMessages.hasUnread());
        UnreadMessages.setListener(this::setMessagesDot);
    }

    public void setOnNavigate(Consumer<String> handler) {
        this.onNavigate = (handler != null) ? handler : Navigator::go;
    }

    @FXML
    private void onNavigate(ActionEvent event) {
        Object key = ((Node) event.getSource()).getUserData();
        if (key != null) {
            onNavigate.accept(key.toString());
        }
    }

    public void setActive(String key) {
        Button[] all = {
            dashboardBtn, wishlistBtn, friendsBtn,
            messagesBtn, notificationsBtn, settingsBtn
        };

        for (Button b : all) {
            boolean active = b.getUserData() != null
                    && b.getUserData().toString().equals(key);

            b.setStyle(BASE);
            b.pseudoClassStateChanged(SELECTED, active);

            recolorIcon(
                    b.getGraphic(),
                    active ? "-iwish-primary" : "-iwish-text-secondary"
            );
        }
    }

    private void recolorIcon(Node n, String color) {
        if (n instanceof SVGPath) {
            ((SVGPath) n).setStyle(
                    "-fx-fill: transparent; -fx-stroke: " + color
                    + "; -fx-stroke-width: 1.8; "
                    + "-fx-stroke-line-cap: round; "
                    + "-fx-stroke-line-join: round;"
            );
        } else if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                recolorIcon(c, color);
            }
        }
    }

    public void loadNotificationCount() {
        try {
            RequestHandler requestHandler =
                    SocketManager.getInstance().getRequestHandler();

            String responseJson =
                    requestHandler.sendRequest("GET_NOTIFICATIONS", null);

            JsonObject response =
                    JsonParser.parseString(responseJson).getAsJsonObject();

            if (!response.has("success")
                    || !response.get("success").getAsBoolean()) {
                return;
            }

            int unreadCount = 0;

            JsonElement data = response.get("data");

            if (data != null && data.isJsonArray()) {
                JsonArray notifications = data.getAsJsonArray();

                for (JsonElement element : notifications) {
                    if (!element.isJsonObject()) {
                        continue;
                    }

                    JsonObject notification = element.getAsJsonObject();

                    boolean isRead = notification.has("isRead")
                            && !notification.get("isRead").isJsonNull()
                            && notification.get("isRead").getAsBoolean();

                    if (!isRead) {
                        unreadCount++;
                    }
                }
            }

            setNotificationCount(unreadCount);

        } catch (Exception e) {
            System.err.println("Could not load notification count.");
            e.printStackTrace();
        }
    }

    public void setNotificationCount(int count) {
        int safeCount = Math.max(0, count);

        notificationsBadgeLabel.setText(
                safeCount > 99 ? "99+" : String.valueOf(safeCount)
        );

        boolean showBadge = safeCount > 0;

        notificationsBadge.setVisible(showBadge);
        notificationsBadge.setManaged(showBadge);
    }
    
    public void setMessagesDot(boolean show) {
        messagesDot.setVisible(show);
        messagesDot.setManaged(show);
    }
}
