package com.mycompany.iwish.client.chat;

import com.mycompany.iwish.client.chat.MockData.Conversation;
import com.mycompany.iwish.client.chat.MockData.Message;
import com.mycompany.iwish.client.chat.MockData.User;
import com.mycompany.iwish.client.chat.MockData.Wish;
import com.mycompany.iwish.client.App;
import dashboard.SidebarController;
import java.io.IOException;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.layout.Region;

public class ChatController implements Initializable {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color LOCK_COLOR = Color.web("#7E6F96");
    private static boolean openSecretGiftsOnNextLoad;

    @FXML private ToggleGroup chatTabsGroup;
    @FXML private AnchorPane section;
    @FXML private SidebarController sidebarController;
    @FXML private VBox aside;
    @FXML private HBox chatTabs;
    @FXML private ToggleButton friendsTab;
    @FXML private ToggleButton secretGiftsTab;
    @FXML private TextField searchField;
    @FXML private VBox friendsList;
    @FXML private VBox secretGiftsList;
    @FXML private VBox chatContainer;
    @FXML private HBox chatHeader;
    @FXML private Label avatarInitials;
    @FXML private Group avatarLock;
    @FXML private Label chatNameLabel;
    @FXML private HBox secretSubtitle;
    @FXML private HBox secretGiftCard;
    @FXML private Label giftNameLabel;
    @FXML private Label giftProgressLabel;
    @FXML private ScrollPane messagesScroll;
    @FXML private VBox messagesArea;
    @FXML private HBox messageInputArea;
    @FXML private TextField messageField;
    @FXML private Button sendButton;
    @FXML private VBox emptyState;
    @FXML private Button findFriendButton;
    @FXML private Label viewProgressLink;

    private Conversation current;

    public static void openSecretGiftsTab() {
        openSecretGiftsOnNextLoad = true;
        try {
            App.setRootResource("/com/mycompany/iwish/client/chat/chat.fxml");
        } catch (java.io.IOException exception) {
            openSecretGiftsOnNextLoad = false;
            System.err.println("Could not open secret gift messages.");
            exception.printStackTrace();
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        sidebarController.setActive("messages");
        sidebarController.setNotificationCount(2);
        if (openSecretGiftsOnNextLoad) {
            openSecretGiftsOnNextLoad = false;
            secretGiftsTab.setSelected(true);
        }
      
        chatTabsGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                old.setSelected(true);
                return;
            }
            switchTab();
        });

        searchField.textProperty().addListener((o, a, b) -> refreshLists());

        sendButton.setOnAction(e -> sendMessage());
        messageField.setOnAction(e -> sendMessage());

        findFriendButton.setOnAction(e -> {
             try {
        App.setRoot("friends");
    } catch (IOException ex) {
        ex.printStackTrace();
    }
        });

      viewProgressLink.setOnMouseClicked(e -> {
            try {
                if (current == null || !current.isSecretGroup()) {
                    return;
                    
                }
                 App.setRootResource("/com/mycompany/iwish/client/wishlist/friends_wishlist.fxml");
            } catch (IOException ex) {
                System.getLogger(ChatController.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        
});
        messagesArea.heightProperty().addListener((o, a, b) -> messagesScroll.setVvalue(1.0));
        switchTab();
    }



    private boolean isSecretTab() {
        return secretGiftsTab.isSelected();
    }

    private void switchTab() {
        boolean secret = isSecretTab();

        friendsList.setVisible(!secret);
        friendsList.setManaged(!secret);
        secretGiftsList.setVisible(secret);
        secretGiftsList.setManaged(secret);

        List<Conversation> list = MockData.conversations(secret);
        current = list.isEmpty() ? null : list.get(0);
        openConversation(current);
    }

    

    private void refreshLists() {
        String q = searchField.getText() == null
                ? "" : searchField.getText().trim().toLowerCase();
        fillList(friendsList, false, q);
        fillList(secretGiftsList, true, q);
    }

    private void fillList(VBox box, boolean secret, String q) {
        List<Conversation> all = MockData.conversations(secret);
        if (all.isEmpty()) {
            box.getChildren().setAll(buildSidebarEmpty());
            return;
        }
        List<Node> nodes = all.stream()
                .filter(c -> displayName(c).toLowerCase().contains(q))
                .map(c -> buildChatItem(c))
                .collect(Collectors.toList());
        box.getChildren().setAll(nodes);
    }

    private Node buildSidebarEmpty() {
        Label title = new Label("No conversations yet");
        title.getStyleClass().add("iwish-h3");

        Label sub = new Label("Your chats will appear here.");
        sub.getStyleClass().add("iwish-body-small");

        VBox box = new VBox(4, title, sub);
        box.setAlignment(Pos.TOP_CENTER);
        box.getStyleClass().add("iwish-side-empty");
        return box;
    }

    
    private String displayName(Conversation c) {
        if (c.isSecretGroup()) {
            Wish wish = MockData.wishOf(c);
            User owner = MockData.getUser(wish.userId());
            return owner.firstName() + "'s birthday gift";
        }
        return MockData.otherParticipant(c).fullName();
    }

    private Node buildChatItem(Conversation c) {
        Node avatar;
        String previewText;
        String timeText = "";

        if (c.isSecretGroup()) {
            avatar = buildLockAvatar();
            Wish wish = MockData.wishOf(c);
            previewText = MockData.friendsIn(wish) + " friends · " + MockData.itemOf(wish).name();
        } else {
            avatar = buildAvatar(MockData.otherParticipant(c).initials(), false);
            previewText = MockData.lastMessage(c.conversationId())
                    .map(Message::content).orElse("");
            timeText = MockData.lastMessage(c.conversationId())
                    .map(m -> m.sentAt().format(TIME)).orElse("");
        }

        Label name = new Label(displayName(c));
        name.getStyleClass().add("iwish-h3");

        Label preview = new Label(previewText);
        preview.getStyleClass().add("iwish-body-small");
        preview.setWrapText(true);

        VBox texts = new VBox(3, name, preview);
        texts.setMinWidth(0);                     
        HBox.setHgrow(texts, Priority.ALWAYS);

        HBox item = new HBox(10, avatar, texts);
        if (!timeText.isEmpty()) {
            Label time = new Label(timeText);
            time.getStyleClass().add("iwish-muted");
            time.setMinWidth(Region.USE_PREF_SIZE);
            item.getChildren().add(time);
        }

        item.setAlignment(Pos.TOP_LEFT);
        item.getStyleClass().add("iwish-chat-item");
        if (current != null && current.conversationId() == c.conversationId()) {
            item.getStyleClass().add("iwish-chat-item-selected");
        }
        item.setOnMouseClicked(e -> openConversation(c));
        return item;
    }

   

    private void showEmpty(boolean empty) {
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);

        chatHeader.setVisible(!empty);
        chatHeader.setManaged(!empty);
        messagesScroll.setVisible(!empty);
        messagesScroll.setManaged(!empty);
        messageInputArea.setVisible(!empty);
        messageInputArea.setManaged(!empty);

        if (empty) {
            secretGiftCard.setVisible(false);
            secretGiftCard.setManaged(false);
        }
    }

    private void openConversation(Conversation c) {
        current = c;
        messagesArea.getChildren().clear();
        refreshLists();

        if (c == null) {
            showEmpty(true);
            return;
        }
        showEmpty(false);

        boolean secret = c.isSecretGroup();

       
        avatarInitials.setVisible(!secret);
        avatarInitials.setManaged(!secret);
        avatarLock.setVisible(secret);
        avatarLock.setManaged(secret);
        secretSubtitle.setVisible(secret);
        secretSubtitle.setManaged(secret);
        secretGiftCard.setVisible(secret);
        secretGiftCard.setManaged(secret);

        if (secret) {
            chatNameLabel.setText(c.title());

            Wish wish = MockData.wishOf(c);
            giftNameLabel.setText(MockData.itemOf(wish).name());
            giftProgressLabel.setText(MockData.fundedPercent(wish) + "% funded · "
                    + MockData.friendsIn(wish) + " friends in");

           
            User owner = MockData.getUser(wish.userId());
            Label notice = new Label("This chat is hidden from "
                    + owner.fullName() + ", the gift recipient");
            notice.getStyleClass().add("iwish-hidden-notice");
            HBox noticeBox = new HBox(notice);
            noticeBox.setAlignment(Pos.CENTER);
            messagesArea.getChildren().add(noticeBox);
        } else {
            User other = MockData.otherParticipant(c);
            chatNameLabel.setText(other.fullName());
            avatarInitials.setText(other.initials());
        }

        for (Message m : MockData.messagesOf(c.conversationId())) {
            messagesArea.getChildren().add(buildMessage(m, secret));
        }

        Platform.runLater(() -> messagesScroll.setVvalue(1.0));
    }

 

    private Node buildMessage(Message m, boolean group) {
        boolean mine = m.senderId() == MockData.CURRENT_USER_ID;

        Label bubble = new Label(m.content());
        bubble.setWrapText(true);
        bubble.getStyleClass().add(mine ? "iwish-message-sent" : "iwish-message-received");

        VBox col = new VBox(3);
        col.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        User sender = MockData.getUser(m.senderId());
        if (group && !mine) {
            Label name = new Label(sender.fullName());
            name.getStyleClass().add("iwish-sender-name");
            col.getChildren().add(name);
        }
        col.getChildren().add(bubble);

        if (mine && m.isFailed()) {
            
            Label error = new Label("Something went wrong");
            error.getStyleClass().add("iwish-message-error");

            Button retry = new Button("Retry");
            retry.getStyleClass().add("iwish-retry-button");
            retry.setOnAction(e -> {
                MockData.retry(m);
                openConversation(current);
            });

            col.getChildren().addAll(error, retry);
        } else {
        
            Label time = new Label(m.sentAt().format(TIME));
            time.getStyleClass().add("iwish-message-time");
            col.getChildren().add(time);
        }

        HBox row = new HBox(8);
        if (mine) {
            row.setAlignment(Pos.CENTER_RIGHT);
            row.getChildren().add(col);
        } else {
            row.setAlignment(Pos.BOTTOM_LEFT);
            if (group) {
                StackPane avatar = buildAvatar(sender.initials(), true);
                HBox.setMargin(avatar, new Insets(0, 0, 17, 0));
                row.getChildren().add(avatar);
            }
            row.getChildren().add(col);
        }
        return row;
    }

  

    private StackPane buildAvatar(String initials, boolean small) {
        Label l = new Label(initials);
        l.getStyleClass().add("iwish-avatar-initials");
        StackPane p = new StackPane(l);
        p.getStyleClass().add("iwish-avatar-circle");
        if (small) {
            p.getStyleClass().add("iwish-avatar-small");
        }
        return p;
    }

    
    private StackPane buildLockAvatar() {
        SVGPath body = new SVGPath();
        body.setContent("M5 11h14v10H5z");
        body.setFill(Color.TRANSPARENT);
        body.setStroke(LOCK_COLOR);
        body.setStrokeWidth(2);
        body.setStrokeLineJoin(StrokeLineJoin.ROUND);

        SVGPath shackle = new SVGPath();
        shackle.setContent("M8 11V7a4 4 0 0 1 8 0v4");
        shackle.setFill(Color.TRANSPARENT);
        shackle.setStroke(LOCK_COLOR);
        shackle.setStrokeWidth(2);
        shackle.setStrokeLineCap(StrokeLineCap.ROUND);

        Group lock = new Group(body, shackle);
        lock.setScaleX(0.8);
        lock.setScaleY(0.8);

        StackPane p = new StackPane(lock);
        p.getStyleClass().add("iwish-avatar-circle");
        return p;
    }

  

    private void sendMessage() {
        if (current == null) {
            return;
        }
        String text = messageField.getText() == null ? "" : messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        Message m = MockData.send(current.conversationId(), MockData.CURRENT_USER_ID, text);

        messagesArea.getChildren().add(buildMessage(m, current.isSecretGroup()));
        messageField.clear();
        refreshLists();
    }
}
