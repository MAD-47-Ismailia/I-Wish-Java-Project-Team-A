package dashboard;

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

public class SidebarController {

    @FXML private Button dashboardBtn;
    @FXML private Button wishlistBtn;
    @FXML private Button friendsBtn;
    @FXML private Button messagesBtn;
    @FXML private Button notificationsBtn;
    @FXML private Button settingsBtn;
    @FXML private StackPane notificationsBadge;
    @FXML private Label notificationsBadgeLabel;

    private static final String BASE =
            "-fx-background-radius: 16px; -fx-padding: 10.5 11 10.5 11; -fx-font-size: 13px;";
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

   
    private Consumer<String> onNavigate = Navigator::go;

    public void setOnNavigate(Consumer<String> handler) {
        this.onNavigate = (handler != null) ? handler : Navigator::go;
    }

    @FXML
    private void onNavigate(ActionEvent event) {
        Object key = ((Node) event.getSource()).getUserData();
        if (key != null) onNavigate.accept(key.toString());
    }

    public void setActive(String key) {
        Button[] all = {dashboardBtn, wishlistBtn, friendsBtn, messagesBtn, notificationsBtn, settingsBtn};
        for (Button b : all) {
            boolean active = b.getUserData() != null && b.getUserData().toString().equals(key);
            b.setStyle(BASE);                      
            b.pseudoClassStateChanged(SELECTED, active); 
            recolorIcon(b.getGraphic(), active ? "-iwish-primary" : "-iwish-text-secondary");
        }
    }

    private void recolorIcon(Node n, String color) {
        if (n instanceof SVGPath) {
            ((SVGPath) n).setStyle("-fx-fill: transparent; -fx-stroke: " + color
                    + "; -fx-stroke-width: 1.8; -fx-stroke-line-cap: round; -fx-stroke-line-join: round;");
        } else if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                recolorIcon(c, color);
            }
        }
    }
    public void setNotificationCount(int count) {
        notificationsBadge.setVisible(count > 0);
        notificationsBadge.setManaged(count > 0);
        notificationsBadgeLabel.setText(count > 99 ? "99+" : String.valueOf(count));
    }
}
