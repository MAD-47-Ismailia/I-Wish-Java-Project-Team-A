package dashboard;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

import java.util.List;
import java.util.function.Consumer;

public class SidebarController {

    private static final String ACTIVE_BG   = "-fx-background-color: #FFEEF0; -fx-text-fill: #FF8F9C; -fx-font-weight: bold;";
    private static final String ACTIVE_ICON = "#FF8F9C";
    private static final String IDLE_ICON   = "#7E6F96";

    @FXML private Button dashboardBtn;
    @FXML private Button wishlistBtn;
    @FXML private Button friendsBtn;
    @FXML private Button messagesBtn;
    @FXML private Button notificationsBtn;
    @FXML private Button settingsBtn;
    @FXML private StackPane notificationsBadge;
    @FXML private Label notificationsBadgeLabel;

    private List<Button> navButtons;
    private final String baseStyle = "-fx-background-radius: 16px; -fx-padding: 9 12 9 12; -fx-font-size: 11px;";
    private Consumer<String> onNavigate = key -> { };

    @FXML
    private void initialize() {
        navButtons = List.of(dashboardBtn, wishlistBtn, friendsBtn, messagesBtn, notificationsBtn, settingsBtn);
        setActive("dashboard");
    }

    /** الصفحة الرئيسية بتسجّل هنا اللي هيحصل لما المستخدم يضغط على عنصر (مثلاً تغيير الـ center). */
    public void setOnNavigate(Consumer<String> handler) {
        this.onNavigate = handler != null ? handler : key -> { };
    }

    /** تحديد العنصر النشط: dashboard / wishlist / friends / messages / notifications / settings */
    public void setActive(String key) {
        for (Button b : navButtons) {
            boolean active = key.equals(b.getUserData());
            b.setStyle(active ? baseStyle + ACTIVE_BG : baseStyle);
            Node graphic = b.getGraphic();
            if (graphic instanceof Group) {
                for (Node n : ((Group) graphic).getChildren()) {
                    if (n instanceof SVGPath) {
                        String color = active ? ACTIVE_ICON : IDLE_ICON;
                        n.setStyle("-fx-fill: transparent; -fx-stroke: " + color
                                + "; -fx-stroke-width: 1.8; -fx-stroke-line-cap: round; -fx-stroke-line-join: round;");
                    }
                }
            }
        }
    }

    /** عدد الإشعارات: 0 يخفي البادج. */
    public void setNotificationCount(int count) {
        notificationsBadge.setVisible(count > 0);
        notificationsBadge.setManaged(count > 0);
        notificationsBadgeLabel.setText(count > 99 ? "99+" : String.valueOf(count));
    }

    @FXML
    private void onNavigate(ActionEvent event) {
        Button source = (Button) event.getSource();
        String key = (String) source.getUserData();
        setActive(key);
        onNavigate.accept(key);
    }
}
