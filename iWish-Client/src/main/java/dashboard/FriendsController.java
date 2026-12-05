package dashboard;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

import java.util.ArrayList;
import java.util.List;

public class FriendsController {

    @FXML private SidebarController sidebarController;

    @FXML private GridPane friendsGrid;
    @FXML private VBox requestsList;
    @FXML private TextField searchField;
    @FXML private Label friendsCountLabel;
    @FXML private Label circleCountLabel;
    @FXML private Label requestsCountLabel;

    @FXML private StackPane addFriendDialog;
    @FXML private AddFriendDialogController addFriendDialogController;

    @FXML
    private void initialize() {
        sidebarController.setActive("friends");
        sidebarController.setNotificationCount(FriendsData.SIDEBAR_NOTIFICATIONS);

        renderRequests();
        renderFriends("");
        searchField.textProperty().addListener((o, a, b) -> renderFriends(b));
        addFriendDialogController.setOnSend(email -> System.out.println("Friend request to: " + email));
    }

    // ===================== Actions =====================

    @FXML private void onAddFriend(ActionEvent e) {
        // TODO: افتحي dialog الإضافة
        addFriendDialogController.show();
    }

    private void onAccept(ActionEvent e) {
        // TODO: ابعتي accept للسيرفر وضيفي الصديق للقايمة
        removeRequestRow((Node) e.getSource());
    }

    private void onDecline(ActionEvent e) {
        removeRequestRow((Node) e.getSource());
    }

    private void removeRequestRow(Node source) {
        Node row = source;
        while (row != null && row.getParent() != requestsList) row = row.getParent();
        if (row != null) requestsList.getChildren().remove(row);
        updateRequestsCount();
    }

    private void updateRequestsCount() {
        requestsCountLabel.setText(String.valueOf(requestsList.getChildren().size()));
    }

    // ===================== Requests =====================

    private void renderRequests() {
        requestsList.getChildren().clear();
        List<FriendsData.FriendRequest> reqs = FriendsData.REQUESTS;
        for (int i = 0; i < reqs.size(); i++) {
            requestsList.getChildren().add(buildRequestRow(reqs.get(i), i == reqs.size() - 1));
        }
        updateRequestsCount();
    }

    private HBox buildRequestRow(FriendsData.FriendRequest r, boolean last) {
        StackPane avatar = new StackPane();
        fixSize(avatar, 36);
        avatar.setStyle("-fx-background-color: " + r.avatarBg() + "; -fx-background-radius: 999px;");
        Label ini = new Label(r.initials());
        ini.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: " + r.initialsColor() + ";");
        avatar.getChildren().add(ini);

        Label name = new Label(r.name());
        name.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #3C2F52;");
        Label msg = new Label(r.message());
        msg.setStyle("-fx-font-size: 8px; -fx-text-fill: #A296B7;");
        VBox info = new VBox(2, name, msg);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button accept = new Button("\u2713  Accept");
        accept.setStyle("-fx-background-color: #FF8F9C; -fx-background-radius: 999px; -fx-text-fill: white; "
                + "-fx-font-size: 9px; -fx-font-weight: bold; -fx-padding: 7 18 7 18; -fx-cursor: hand;");
        accept.setOnAction(this::onAccept);

        Button decline = new Button("Decline");
        decline.setStyle("-fx-background-color: transparent; -fx-text-fill: #5B4B73; "
                + "-fx-font-size: 9px; -fx-font-weight: bold; -fx-cursor: hand;");
        decline.setOnAction(this::onDecline);

        HBox row = new HBox(12, avatar, info, accept, decline);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 10 0 10 0;"
                + (last ? "" : " -fx-border-color: transparent transparent #F3EEFB transparent;"));
        return row;
    }

    // ===================== Cards =====================

    private void renderFriends(String filter) {
        friendsGrid.getChildren().clear();
        String q = filter == null ? "" : filter.trim().toLowerCase();
        List<FriendsData.Friend> shown = new ArrayList<>();
        for (FriendsData.Friend f : FriendsData.FRIENDS) {
            if (f.name().toLowerCase().contains(q)) shown.add(f);
        }

        for (int i = 0; i < shown.size(); i++) {
            VBox card = buildCard(shown.get(i));
            GridPane.setHgrow(card, Priority.ALWAYS);
            friendsGrid.add(card, i % 3, i / 3);
        }
        int total = FriendsData.FRIENDS.size();
        friendsCountLabel.setText(total + " friends");
        circleCountLabel.setText(String.valueOf(total));
    }

    private VBox buildCard(FriendsData.Friend f) {
        // avatar + online dot
        Label initials = styled(new Label(f.initials()), "friends-initials", "friends-initials-" + f.tone());
        StackPane avatar = styled(new StackPane(initials), "friends-avatar");
        fixSize(avatar, 54);
        if (f.online()) {
            Circle dot = styled(new Circle(4), "friends-online-dot");
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);
            StackPane.setMargin(dot, new Insets(0, 3, 3, 0));
            avatar.getChildren().add(dot);
        }
        Label more = styled(new Label("•••"), "friends-more");
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        HBox top = new HBox(avatar, sp, more);
        top.setAlignment(Pos.TOP_LEFT);

        Label name  = styled(new Label(f.name()), "iwish-body-large", "friends-strong");
        Label since = styled(new Label(f.since()), "iwish-body-small");

        // wishes row
        StackPane bookBox = icon("M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1 0-5H20M10 2v8l3-3 3 3V2", 14, 0.55);
        Label wishes = styled(new Label(f.wishes() + " wishes on their list"), "iwish-body-small");
        Region sp2 = new Region(); HBox.setHgrow(sp2, Priority.ALWAYS);
        HBox dots = new HBox(-6);
        for (int i = 0; i < 3; i++) dots.getChildren().add(styled(new Circle(7), "friends-wish-dot"));
        HBox wishRow = styled(new HBox(8, bookBox, wishes, sp2, dots), "friends-wish-row");
        wishRow.setAlignment(Pos.CENTER_LEFT);
        wishRow.setOnMouseClicked(e -> Navigator.go("friend-wishes"));

        // message button
        Button msg = styled(new Button("Message"), "friends-message-btn");
        msg.setMaxWidth(Double.MAX_VALUE);
        msg.setGraphic(icon("M7.9 20A9 9 0 1 0 4 16.1L2 22z", 12, 0.5));
        msg.setGraphicTextGap(8);
        msg.setOnAction(e -> Navigator.go("messages"));

        return styled(new VBox(8, top, name, since, wishRow, msg),
                "iwish-card", "iwish-shadow-subtle", "friends-card");
    }

    private static StackPane icon(String path, double box, double scale) {
        SVGPath p = styled(new SVGPath(), "friends-icon");
        p.setContent(path);
        p.setScaleX(scale); p.setScaleY(scale);
        StackPane sp = new StackPane(new Group(p));
        fixSize(sp, box);
        return sp;
    }

    private static void fixSize(Region r, double s) {
        r.setMinSize(s, s); r.setPrefSize(s, s); r.setMaxSize(s, s);
    }

    private static <T extends Node> T styled(T node, String... classes) {
        node.getStyleClass().addAll(classes);
        return node;
    }
}
