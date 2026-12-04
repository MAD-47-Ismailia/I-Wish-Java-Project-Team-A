/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.chat;

import com.mycompany.iwish.client.chat.MockData.Conversation;
import com.mycompany.iwish.client.chat.MockData.Message;
import com.mycompany.iwish.client.chat.MockData.User;
import com.mycompany.iwish.client.chat.MockData.Wish;
import java.net.URL;
import java.time.LocalDateTime;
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

/**
 * FXML Controller class
 *
 * @author ok
 */
public class ChatController implements Initializable {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private ToggleGroup chatTabsGroup;
    @FXML private AnchorPane section;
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

    private Conversation current;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        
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

        List<Node> friends = MockData.conversations(false).stream()
                .filter(c -> displayName(c).toLowerCase().contains(q))
                .map(c -> buildChatItem(c))
                .collect(Collectors.toList());
        friendsList.getChildren().setAll(friends);

        List<Node> secrets = MockData.conversations(true).stream()
                .filter(c -> displayName(c).toLowerCase().contains(q))
                .map(c -> buildChatItem(c))
                .collect(Collectors.toList());
        secretGiftsList.getChildren().setAll(secrets);
    }

    private String displayName(Conversation c) {
        return c.isSecretGroup() ? c.title() : MockData.otherParticipant(c).fullName();
    }

    private Node buildChatItem(Conversation c) {
        Node avatar;
        if (c.isSecretGroup()) {
            Label gift = new Label("🎁");
            gift.getStyleClass().add("iwish-avatar");
            avatar = gift;
        } else {
            avatar = buildAvatar(MockData.otherParticipant(c).initials(), false);
        }

        Label name = new Label(displayName(c));
        name.getStyleClass().add("iwish-h3");

        String preview = MockData.lastMessage(c.conversationId())
                .map(Message::content).orElse("");
        Label last = new Label(preview);
        last.getStyleClass().add("iwish-body-small");
        last.setWrapText(true);

        VBox texts = new VBox(3, name, last);
        HBox.setHgrow(texts, Priority.ALWAYS);

        Label time = new Label(MockData.lastMessage(c.conversationId())
                .map(m -> m.sentAt().format(TIME)).orElse(""));
        time.getStyleClass().add("iwish-muted");

        HBox item = new HBox(10, avatar, texts, time);
        item.setAlignment(Pos.TOP_LEFT);
        item.getStyleClass().add("iwish-chat-item");
        if (current != null && current.conversationId() == c.conversationId()) {
            item.getStyleClass().add("iwish-chat-item-selected");
        }
        item.setOnMouseClicked(e -> openConversation(c));
        return item;
    }



    private void openConversation(Conversation c) {
        current = c;
        messagesArea.getChildren().clear();
        refreshLists();

        if (c == null) {
            return;
        }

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

        // time under the bubble: right if mine, left if received
        Label time = new Label(m.sentAt().format(TIME));
        time.getStyleClass().add("iwish-message-time");

        VBox col = new VBox(3);
        col.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        User sender = MockData.getUser(m.senderId());
        if (group && !mine) {
            Label name = new Label(sender.fullName());
            name.getStyleClass().add("iwish-sender-name");
            col.getChildren().add(name);
        }
        col.getChildren().addAll(bubble, time);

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

 

    private void sendMessage() {
        if (current == null) {
            return;
        }
        String text = messageField.getText() == null ? "" : messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        Message m = MockData.addMessage(current.conversationId(),
                MockData.CURRENT_USER_ID, text, LocalDateTime.now());

        messagesArea.getChildren().add(buildMessage(m, current.isSecretGroup()));
        messageField.clear();
        refreshLists(); 
    }
}
