package com.mycompany.iwish.client.chat;

import com.mycompany.iwish.client.App;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import com.mycompany.iwish.client.wishlist.WishlistController;
import dashboard.SidebarController;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import java.util.HashSet;
import java.util.Set;
import com.mycompany.iwish.client.utils.MediaLoader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;
import com.mycompany.iwish.client.utils.ConnectionAlert;
import com.mycompany.iwish.client.utils.UnreadMessages;
import java.util.Comparator;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.util.Duration;

public class ChatController implements Initializable {

   
    private static final String GET_CONVERSATIONS = "GET_CONVERSATIONS";
    private static final String GET_MESSAGES = "GET_MESSAGES";
    private static final String GET_GIFT_INFO = "GET_GIFT_INFO";
    private static final String SEND_MESSAGE = "SEND_MESSAGE";
    private static final String ENSURE_SECRET_GIFT_CONVERSATION = "ENSURE_SECRET_GIFT_CONVERSATION";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color LOCK_COLOR = Color.web("#7E6F96");
    private static boolean openSecretGiftsOnNextLoad;
    private static Integer pendingSecretWishId;
    private static Integer pendingFriendId;
    private LocalDate lastDisplayedMessageDate;
    private static final boolean ANIMATIONS = true;   // false switches every animation off
    private FadeTransition openFade;

   
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "chat-io");
        t.setDaemon(true);
        return t;
    });
    
    
    private boolean firstLoad = true;
    private final Set<Integer> displayedMessageIds = new HashSet<>();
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
    @FXML private StackPane headerAvatar;
    @FXML private StackPane giftThumb;

    private List<ConversationSummary> friends = new ArrayList<>();
    private List<ConversationSummary> secrets = new ArrayList<>();
    private ConversationSummary current;
    private GiftInfo currentGift;      // set when the open chat is a secret group
    private Integer initialSecretWishId;
    private Integer initialFriendId;
    private ImageView headerPicture;                         // the picture now on the header avatar
    private final Map<String, Image> pictures = new HashMap<>();
    private final Set<String> missingPictures = new HashSet<>();
    private boolean connectionAlertShown;
    

    public static void openSecretGiftsTab() {
        openSecretGiftsOnNextLoad = true;
        pendingSecretWishId = null;
        pendingFriendId = null;
        try {
            App.setRootResource("/com/mycompany/iwish/client/chat/chat.fxml");
        } catch (java.io.IOException exception) {
            openSecretGiftsOnNextLoad = false;
            System.err.println("Could not open secret gift messages.");
            exception.printStackTrace();
        }
    }

  
    public static void openSecretGiftForWish(int wishId) {
        if (wishId <= 0) {
            return;
        }
        pendingFriendId = null;    
        pendingSecretWishId = wishId;
        openSecretGiftsOnNextLoad = true;
        try {
            App.setRootResource("/com/mycompany/iwish/client/chat/chat.fxml");
        } catch (IOException exception) {
            pendingSecretWishId = null;
            openSecretGiftsOnNextLoad = false;
            System.err.println("Could not open the Secret Gifts conversation.");
            exception.printStackTrace();
        }
    }
    
    
    
    private void updateInputState(ConversationSummary c) {
        boolean canSend = c == null || c.isCanMessage();
        messageField.setDisable(!canSend);
        sendButton.setDisable(!canSend);
        messageField.setPromptText(canSend ? "Write a message..." : "You are no longer friends");
    }
    
    
   
public static void openChatWithFriend(int friendId) {
    if (friendId <= 0) {
        return;
    }
    pendingFriendId = friendId;
    pendingSecretWishId = null;
    openSecretGiftsOnNextLoad = false;
    try {
        App.setRootResource("/com/mycompany/iwish/client/chat/chat.fxml");
    } catch (IOException exception) {
        pendingFriendId = null;
        System.err.println("Could not open the chat with this friend.");
        exception.printStackTrace();
    }
}
    

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        sidebarController.setActive("messages");
        UnreadMessages.clear();
        initialSecretWishId = pendingSecretWishId;
        pendingSecretWishId = null;
        initialFriendId = pendingFriendId;
        pendingFriendId = null;
        if (openSecretGiftsOnNextLoad || initialSecretWishId != null) {
            openSecretGiftsOnNextLoad = false;
            secretGiftsTab.setSelected(true);
        }else if (initialFriendId != null) {            // ← new
               friendsTab.setSelected(true);
            }           

        chatTabsGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                old.setSelected(true);
                return;
            }
            if (!firstLoad) {
                switchTab();
            }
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
            if (currentGift != null) {
                WishlistController.openFriendWish(currentGift.getWishId());
            }
        });

        messagesArea.heightProperty().addListener((o, a, b) -> messagesScroll.setVvalue(1.0));

        hideChatArea();
        loadLists();
        SocketManager.getInstance().setEventListener(this::handleSocketEvent);
    }

    
  
   
    // ---------------------------------------------------------- talking to the server

    /* What one round trip brings for the sidebar. */
    private static class Lists {
        List<ConversationSummary> friends;
        List<ConversationSummary> secrets;
        ConversationSummary requestedSecret;
        String secretOpenError;
    }

    /* What one round trip brings when a chat is opened. */
    private static class Opened {
        List<ChatMessage> messages;
        GiftInfo gift;   // only for secret groups
    }
    
    /* Sidebar: both tabs at once. */
    private void loadLists() {
    Integer requestedWishId = initialSecretWishId;
    initialSecretWishId = null;
    Integer requestedFriendId = initialFriendId;
    initialFriendId = null;
    async(() -> {
                Lists l = new Lists();
                if (requestedWishId != null) {
                    try {
                        l.requestedSecret = ChatMapper.toConversation(request(
                                ENSURE_SECRET_GIFT_CONVERSATION,
                                data("wishId", requestedWishId)));
                    } catch (RuntimeException ex) {
                        if (isConnectionFailure(ex)) {      
                            throw ex;                      
                        }
                        l.secretOpenError = errorText(ex);
                    }
                }
                l.friends = ChatMapper.toConversations(request(GET_CONVERSATIONS, data("secret", false)));
                l.secrets = ChatMapper.toConversations(request(GET_CONVERSATIONS, data("secret", true)));
                return l;
            },
            l -> {
                friends = l.friends;
                secrets = l.secrets;
                if (firstLoad) {
                    firstLoad = false;
                    if (requestedWishId != null) {
                        showConversationList(true);

                        ConversationSummary requested = l.requestedSecret == null ? null
                                : secrets.stream()
                                        .filter(c -> c.getConversationId()
                                                == l.requestedSecret.getConversationId())
                                        .findFirst().orElse(null);
                        if (requested != null) {
                            openConversation(requested);
                        } else {
                            current = null;
                            currentGift = null;
                            refreshLists();
                            showEmpty(true);
                            showError(l.secretOpenError == null
                                    ? "The Secret Gifts conversation could not be found."
                                    : l.secretOpenError);
                        }
                    } else if (requestedFriendId != null) {
                        showConversationList(false);
                        ConversationSummary friend = findFriendConversation(requestedFriendId);
                        if (friend != null) {
                            openConversation(friend);
                        } else {
                            switchTab();
                            showError("You can only message your friends.");
                        }
                    } else {
                        switchTab();
                    }
                } else {
                    refreshLists();
                }
            },
            message -> showSidebarMessage("Something went wrong", message));
}
    /* Sends one request and returns the answer line. Runs on the chat-io thread. */
    private String request(String action, Map<String, Object> data) {
        try {
            RequestHandler handler = SocketManager.getInstance().getRequestHandler();
            return handler.sendRequest(action, data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Object> data(Object... keysAndValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            m.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return m;
    }

    

    private <T> void async(Supplier<T> work, Consumer<T> onOk, Consumer<String> onFail) {
    CompletableFuture.supplyAsync(work, IO).whenComplete((value, ex) -> Platform.runLater(() -> {
        if (ex == null) {
            onOk.accept(value);
        } else if (isConnectionFailure(ex)) {
            ex.printStackTrace();
            if (!connectionAlertShown) {   // several requests can fail together: show it once
                connectionAlertShown = true;
                ConnectionAlert.show(ConnectionAlert::signOutAndReturnToLogin);
            }
        } else {
            onFail.accept(errorText(ex));
        }
    }));
}

private static Throwable rootCause(Throwable ex) {
    Throwable root = ex;
    while ((root instanceof CompletionException || root instanceof UncheckedIOException)
            && root.getCause() != null) {
        root = root.getCause();
    }
    return root;
}


private static boolean isConnectionFailure(Throwable ex) {
    Throwable root = rootCause(ex);
    return root instanceof IOException || root instanceof IllegalStateException;
}

private static String errorText(Throwable ex) {
    Throwable root = rootCause(ex);
    if (root instanceof ChatMapper.ResponseException) {
        return root.getMessage();   // the server's own text
    }
    return "Something went wrong";
}

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).show();
    }

    
    private int myId() {
        return Session.isLoggedIn() ? Session.getUserId() : -1;
    }

    // ---------------------------------------------------------- tabs

    private boolean isSecretTab() {
        return secretGiftsTab.isSelected();
    }

    private void switchTab() {
        boolean secret = isSecretTab();

        showConversationList(secret);

        List<ConversationSummary> list = secret ? secrets : friends;
        openConversation(list.isEmpty() ? null : list.get(0));
    }

    private void showConversationList(boolean secret) {
        friendsList.setVisible(!secret);
        friendsList.setManaged(!secret);
        secretGiftsList.setVisible(secret);
        secretGiftsList.setManaged(secret);
    }
    
    
    
    
    private ConversationSummary findFriendConversation(int friendId) {
    for (ConversationSummary c : friends) {
        if (!c.isSecretGroup() && c.getOtherUserId() == friendId) {
            return c;
        }
    }
    return null;
}
    

    // ---------------------------------------------------------- sidebar lists

    private void refreshLists() {
        String q = searchField.getText() == null
                ? "" : searchField.getText().trim().toLowerCase();
        fillList(friendsList, friends, q);
        fillList(secretGiftsList, secrets, q);
    }

    private void fillList(VBox box, List<ConversationSummary> all, String q) {
        if (all.isEmpty()) {
            box.getChildren().setAll(buildSidebarMessage("No conversations yet",
                    "Your chats will appear here."));
            return;
        }
        List<Node> nodes = all.stream()
                .filter(c -> c.getDisplayName().toLowerCase().contains(q))
                .map(c -> buildChatItem(c))
                .collect(Collectors.toList());
        box.getChildren().setAll(nodes);
    }

    private Node buildSidebarMessage(String title, String subtitle) {
        Label t = new Label(title);
        t.getStyleClass().add("iwish-h3");

        Label sub = new Label(subtitle);
        sub.getStyleClass().add("iwish-body-small");
        sub.setWrapText(true);

        VBox box = new VBox(4, t, sub);
        box.setAlignment(Pos.TOP_CENTER);
        box.getStyleClass().add("iwish-side-empty");
        return box;
    }

    private void showSidebarMessage(String title, String subtitle) {
        friendsList.getChildren().setAll(buildSidebarMessage(title, subtitle));
        secretGiftsList.getChildren().setAll(buildSidebarMessage(title, subtitle));
    }

    private Node buildChatItem(ConversationSummary c) {
        Node avatar;
        String previewText;
        String timeText = "";

        if (c.isSecretGroup()) {
            avatar = buildLockAvatar();
            previewText = c.getFriendsIn() + " friends · " + c.getItemName();
        } else {
            avatar = buildAvatar(initials(c.getOtherFullName()), c.getOtherProfilePicture(), false);
            previewText = c.getLastMessage() == null ? "" : c.getLastMessage();
            timeText = c.getLastSentAt() == null ? "" : formatChatTime(c.getLastSentAt());
        }

        Label name = new Label(c.getDisplayName());
        name.getStyleClass().add("iwish-h3");

        Label preview = new Label(previewText);
        preview.getStyleClass().add("iwish-body-small");
        preview.setWrapText(true);
        preview.setMinHeight(Region.USE_PREF_SIZE);
        preview.setPrefHeight(32);
        preview.setMaxHeight(32);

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
        if (current != null && current.getConversationId() == c.getConversationId()) {
            item.getStyleClass().add("iwish-chat-item-selected");
        }
        item.setOnMouseClicked(e -> openConversation(c));
        return item;
    }


    private String formatChatTime(LocalDateTime dateTime) {
    LocalDateTime now = LocalDateTime.now();

    if (dateTime.toLocalDate().equals(now.toLocalDate())) {
        return dateTime.format(TIME);
    }

    if (dateTime.toLocalDate().equals(now.toLocalDate().minusDays(1))) {
        return "Yesterday";
    }

    if (dateTime.isAfter(now.minusDays(7))) {
        return dateTime.format(DateTimeFormatter.ofPattern("EEEE"));
    }

    return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
}


   private void addMessageWithDate(ChatMessage m, boolean isSecretGift, boolean animate) {
    LocalDate messageDate = m.getSentAt().toLocalDate();

    if (!messageDate.equals(lastDisplayedMessageDate)) {
        Label dateLabel = new Label(formatMessageDate(messageDate));
        dateLabel.getStyleClass().add("iwish-date-separator");

        HBox dateContainer = new HBox(dateLabel);
        dateContainer.setAlignment(Pos.CENTER);
        messagesArea.getChildren().add(dateContainer);
        if (animate) {
            animateIn(dateContainer, 0, 8);
        }

        lastDisplayedMessageDate = messageDate;
    }

    Node row = buildMessage(m, isSecretGift);
    messagesArea.getChildren().add(row);
    if (animate) {
        boolean mine = m.getSenderId() == myId();
        animateIn(row, mine ? 24 : -24, 10);
    }
}

    private String formatMessageDate(LocalDate date) {
    LocalDate today = LocalDate.now();

    if (date.equals(today)) {
        return "Today";
    }

    if (date.equals(today.minusDays(1))) {
        return "Yesterday";
    }

    return date.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
}


    // ---------------------------------------------------------- show / hide areas

    private void show(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }

    private void hideChatArea() {
        show(emptyState, false);
        show(chatHeader, false);
        show(secretGiftCard, false);
        show(messagesScroll, false);
        show(messageInputArea, false);
    }

    private void showEmpty(boolean empty) {
        show(emptyState, empty);
        show(chatHeader, !empty);
        show(messagesScroll, !empty);
        show(messageInputArea, !empty);
        if (empty) {
            show(secretGiftCard, false);
        }
    }

    // ---------------------------------------------------------- open chat

    private void openConversation(ConversationSummary c) {
        current = c;
        currentGift = null;
        displayedMessageIds.clear();
        messagesArea.getChildren().clear();
        refreshLists();
        if (headerPicture != null) {
             headerAvatar.getChildren().remove(headerPicture);
             headerPicture = null;
        }
        if (c == null) {
            showEmpty(true);
            return;
        }
        showEmpty(false);
        updateInputState(c);
        boolean secret = c.isSecretGroup();


        show(avatarInitials, !secret);
        show(avatarLock, secret);
        show(secretSubtitle, secret);
        show(secretGiftCard, false);  

        if (secret) {
            chatNameLabel.setText(c.getTitle());
        }else {
             chatNameLabel.setText(c.getDisplayName());
             avatarInitials.setText(initials(c.getOtherFullName()));
             headerPicture = addPicture(headerAvatar, c.getOtherProfilePicture(), 44, 22);
            }

        int id = c.getConversationId();
        async(() -> {
                    Opened o = new Opened();
                    if (secret) {
                        o.gift = ChatMapper.toGiftInfo(request(GET_GIFT_INFO, data("conversationId", id)));
                    }
                    o.messages = ChatMapper.toMessages(request(GET_MESSAGES, data("conversationId", id)));
                    return o;
                },
                o -> {
                    if (current != c) {
                        return; 
                    }
                    if (o.gift != null) {
                        showGift(o.gift);
                    }
                    renderMessages(o.messages, o.gift);
                },
                message -> {
                    if (current == c) {
                        showError(message);
                    }
                });
    }

    private void showGift(GiftInfo g) {
    currentGift = g;
    giftNameLabel.setText(g.getItemName());
    giftProgressLabel.setText(g.getFundedPercent() + "% funded · "
            + g.getFriendsIn() + " friends in");

    giftThumb.getChildren().clear();
    addPicture(giftThumb, g.getItemImage(), 42, 12);   // no picture: the empty square stays

    show(secretGiftCard, true);
}

    /* gift != null means a secret group: the "hidden from" notice goes first. */
   private void renderMessages(List<ChatMessage> list, GiftInfo gift) {

    messagesArea.getChildren().clear();
    displayedMessageIds.clear();
        lastDisplayedMessageDate = null;
    if (gift != null) {

        Label notice = new Label("Secret chat for contributors to "
                + gift.getItemName());

        notice.getStyleClass().add("iwish-hidden-notice");

        HBox noticeBox = new HBox(notice);
        noticeBox.setAlignment(Pos.CENTER);

        messagesArea.getChildren().add(noticeBox);
    }

    for (ChatMessage m : list) {
        displayedMessageIds.add(m.getMessageId());
        addMessageWithDate(m, gift != null, false);
    }
    fadeInMessages();
    Platform.runLater(() -> messagesScroll.setVvalue(1.0));
}

    // ---------------------------------------------------------- messages

    private Node buildMessage(ChatMessage m, boolean group) {
        boolean mine = m.getSenderId() == myId();

        Label bubble = new Label(m.getContent());
        bubble.setWrapText(true);
        bubble.getStyleClass().add(mine ? "iwish-message-sent" : "iwish-message-received");

        // time under the bubble: right if mine, left if received
        Label time = new Label(m.getSentAt() == null ? "" : m.getSentAt().format(TIME));
        time.getStyleClass().add("iwish-message-time");

        VBox col = new VBox(3);
        col.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        if (group && !mine) {
            Label name = new Label(m.getSenderName());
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
                StackPane avatar = buildAvatar(initials(m.getSenderName()), m.getSenderProfilePicture(), true);                HBox.setMargin(avatar, new Insets(0, 0, 17, 0));
                row.getChildren().add(avatar);
            }
            row.getChildren().add(col);
        }
        return row;
    }

    /* A messsage that could not be sent: error text + Retry instead of the time. */
    /* A message that could not be sent: the reason + Retry instead of the time. */
private Node buildFailedMessage(ConversationSummary c, String text, String reason) {
    Label bubble = new Label(text);
    bubble.setWrapText(true);
    bubble.getStyleClass().add("iwish-message-sent");

    Label error = new Label(reason);                 // ← was "Something went wrong"
    error.setWrapText(true);
    error.setMaxWidth(320);
    error.setTextAlignment(javafx.scene.text.TextAlignment.RIGHT);
    error.getStyleClass().add("iwish-message-error");

    Button retry = new Button("Retry");
    retry.getStyleClass().add("iwish-retry-button");

    VBox col = new VBox(3, bubble, error, retry);
    col.setAlignment(Pos.CENTER_RIGHT);

    HBox row = new HBox(8, col);
    row.setAlignment(Pos.CENTER_RIGHT);

    retry.setOnAction(e -> {
        messagesArea.getChildren().remove(row);
        doSend(c, text);
    });
    return row;
}

    // ---------------------------------------------------------- avatars

    private StackPane buildAvatar(String initials, String picture, boolean small) {
    Label l = new Label(initials);
    l.getStyleClass().add("iwish-avatar-initials");
    StackPane p = new StackPane(l);
    p.getStyleClass().add("iwish-avatar-circle");
    if (small) {
        p.getStyleClass().add("iwish-avatar-small");
    }
    double size = small ? 32 : 44;
    addPicture(p, picture, size, size / 2);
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

    private static String initials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "?";
        }
        String name = fullName.trim();
        String[] p = name.split("\\s+");
        String s = p.length >= 2
                ? "" + p[0].charAt(0) + p[1].charAt(0)
                : name.substring(0, Math.min(2, name.length()));
        return s.toUpperCase();
    }


    //-------------------------- pics

    private ImageView addPicture(StackPane holder, String path, double size, double radius) {
    if (path == null || path.trim().isEmpty()) {
        return null;
    }
    String key = path.trim();
    if (missingPictures.contains(key)) {
        return null;
    }

    ImageView view = new ImageView();
    view.setFitWidth(size);
    view.setFitHeight(size);
    view.setPreserveRatio(false);   // the viewport is already square
    view.setSmooth(true);

    Rectangle clip = new Rectangle(size, size);
    clip.setArcWidth(radius * 2);
    clip.setArcHeight(radius * 2);
    view.setClip(clip);

    holder.getChildren().add(view);

    Image cached = pictures.get(key);
    if (cached != null) {
        view.setImage(cached);
        cropToSquare(view, cached);
        return view;
    }

    MediaLoader.loadImageAsync(key, view, image -> {
        if (image == null) {                    // not found / failed
            missingPictures.add(key);
            holder.getChildren().remove(view);
            return;
        }
        pictures.put(key, image);
        cropToSquare(view, image);
    });
    return view;
}

    private static void cropToSquare(ImageView view, Image image) {
    double w = image.getWidth();
    double h = image.getHeight();
    if (w <= 0 || h <= 0) {
        return;
    }
    double s = Math.min(w, h);
    view.setViewport(new Rectangle2D((w - s) / 2, (h - s) / 2, s, s));
}


    // ---------------------------------------------------------- sending

    private void sendMessage() {
        if (current == null || !current.isCanMessage()) {
            return;
        }
        String text = messageField.getText() == null ? "" : messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        messageField.clear();
        doSend(current, text);
    }

    private void doSend(ConversationSummary c, String text) {
        int id = c.getConversationId();
        async(() -> ChatMapper.toMessage(
                        request(SEND_MESSAGE, data("conversationId", id, "content", text))),
                saved -> {
                    c.setLastMessage(saved.getContent());
                    c.setLastSentAt(saved.getSentAt());
                    if (current == c && displayedMessageIds.add(saved.getMessageId())) {

                        addMessageWithDate(saved, c.isSecretGroup(), true);

                             messagesScroll.setVvalue(1.0);
                        }
                    refreshLists();
                },
                message -> {
                    Node failed = buildFailedMessage(c, text, message);
                    messagesArea.getChildren().add(failed);
                    shake(failed);
                });
    }
    
    
    
   private void handleSocketEvent(String eventJson) {
    final ChatMessage message;
    try {
        message = ChatMapper.toEventMessage(eventJson);
    } catch (RuntimeException ex) {
        System.err.println("Invalid chat event: " + ex.getMessage());
        return;
    }
    Platform.runLater(() -> {
        if (section.getScene() == null) {
            return; 
        }
        handleNewMessage(message);
    });
}

private void handleNewMessage(ChatMessage message) {
    ConversationSummary c = findConversation(message.getConversationId());
    if (c == null) {
        loadLists(); 
        return;
    }

    c.setLastMessage(message.getContent());
    c.setLastSentAt(message.getSentAt());

    boolean isOpen = current != null && current.getConversationId() == c.getConversationId();
    if (isOpen && displayedMessageIds.add(message.getMessageId())) {
        addMessageWithDate(message, c.isSecretGroup(), true);
        messagesScroll.setVvalue(1.0);
    }

    sortFriends();
    refreshLists();
}


    // ---------------------------------------------------------- animations

/* Fades the node in while it slides from (fromX, fromY) to its place. */
private void animateIn(Node node, double fromX, double fromY) {
    if (!ANIMATIONS) {
        return;
    }
    node.setOpacity(0);
    node.setTranslateX(fromX);
    node.setTranslateY(fromY);

    FadeTransition fade = new FadeTransition(Duration.millis(220), node);
    fade.setToValue(1);

    TranslateTransition slide = new TranslateTransition(Duration.millis(260), node);
    slide.setToX(0);
    slide.setToY(0);
    slide.setInterpolator(Interpolator.EASE_OUT);

    new ParallelTransition(fade, slide).play();
}

/* A short horizontal shake, for a message that failed to send. */
private void shake(Node node) {
    if (!ANIMATIONS) {
        return;
    }
    TranslateTransition t = new TranslateTransition(Duration.millis(60), node);
    t.setFromX(0);
    t.setByX(8);
    t.setCycleCount(6);        // an even number brings it back to the start
    t.setAutoReverse(true);
    t.setOnFinished(e -> node.setTranslateX(0));
    t.play();
}

/* The message list fades in when a chat is opened. */
private void fadeInMessages() {
    if (!ANIMATIONS) {
        return;
    }
    if (openFade != null) {
        openFade.stop();       // the user switched chats quickly
    }
    messagesArea.setOpacity(0);
    openFade = new FadeTransition(Duration.millis(180), messagesArea);
    openFade.setToValue(1);
    openFade.play();
}

private ConversationSummary findConversation(int conversationId) {
    for (ConversationSummary c : friends) {
        if (c.getConversationId() == conversationId) {
            return c;
        }
    }
    for (ConversationSummary c : secrets) {
        if (c.getConversationId() == conversationId) {
            return c;
        }
    }
    return null;
}

private void sortFriends() {
    friends.sort(Comparator.comparing(ConversationSummary::getLastSentAt,
            Comparator.nullsLast(Comparator.reverseOrder())));
}
    
}
