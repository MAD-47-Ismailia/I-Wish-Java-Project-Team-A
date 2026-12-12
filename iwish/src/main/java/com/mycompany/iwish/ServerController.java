package com.mycompany.iwish;

import com.google.gson.JsonParser;
import com.mycompany.iwish.database.DatabaseConnection;
import com.mycompany.iwish.database.item.Item;
import com.mycompany.iwish.database.item.ItemDAO;
import com.mycompany.iwish.server.ClientHandler;
import com.mycompany.iwish.server.ClientInfo;
import com.mycompany.iwish.server.ClientListBuilder;
import com.mycompany.iwish.server.Server;
import com.mycompany.iwish.server.ServerListener;
import com.mycompany.iwish.storage.FileStorageService;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
//import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public class ServerController {

    // Top bar
    @FXML private Label statusLabel;
    @FXML private TextField portField;
    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Label dbStatusLabel;
    @FXML private Label clientsCountLabel;
//    @FXML private Label requestsCountLabel;

    //  Items tab: form
    @FXML private Label itemFormTitle;
    @FXML private TextField itemNameField;
    @FXML private TextField itemPriceField;
    @FXML private TextField itemImageField;
    @FXML private ImageView itemImagePreview;
    @FXML private TextField itemUrlField;
    @FXML private TextArea itemDescriptionArea;
    @FXML private Button addItemButton;
    @FXML private Button updateItemButton;
    @FXML private Button deleteItemButton;

    // Items tab: cards
    @FXML private FlowPane itemsGrid;
    @FXML private ComboBox<String> itemSortBox;

    // Clients tab
    @FXML private TableView<ClientInfo> clientsTable;
    @FXML private TableColumn<ClientInfo, String> clientIdCol;
    @FXML private TableColumn<ClientInfo, String> clientUserCol;
    @FXML private TableColumn<ClientInfo, String> clientAddressCol;
    @FXML private TableColumn<ClientInfo, String> clientConnectedAtCol;
    @FXML private TableColumn<ClientInfo, String> clientStatusCol;
    @FXML private Button disconnectClientButton;

    // Log tab
    @FXML private CheckBox autoScrollCheck;
    @FXML private TextArea logArea;

    // Status bar
    @FXML private Label messageLabel;

    // Data
    private final ItemDAO itemDAO = new ItemDAO();
    private final FileStorageService fileStorageService = FileStorageService.getInstance();
    private File pendingItemImageFile;
    private final Server server = new Server();
    private final ObservableList<Item> items = FXCollections.observableArrayList();
    private final ObservableList<ClientInfo> clients = FXCollections.observableArrayList();
    private final ObjectProperty<Item> selectedItem = new SimpleObjectProperty<>();

//    private final AtomicInteger requestCount = new AtomicInteger();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final System.Logger LOG = System.getLogger(ServerController.class.getName());

    private static final String FORM_TITLE_ADD = "Add new item";

    private static final String SORT_BY_ID = "ID";
    private static final String SORT_BY_NAME = "Name";
    private static final String SORT_PRICE_LOW = "Price: low to high";
    private static final String SORT_PRICE_HIGH = "Price: high to low";

    private static final String CARD_STYLE =
            "-fx-background-color: white; -fx-background-radius: 14;"
          + "-fx-border-color: #e5deee; -fx-border-radius: 14; -fx-border-width: 2; -fx-cursor: hand;";
    private static final String CARD_SELECTED_STYLE =
            CARD_STYLE + "-fx-border-color: #a14f6a;";

    // Actions that change who is logged in on a connection
    private static final Set<String> SESSION_ACTIONS = Set.of("LOGIN", "REGISTER", "LOGOUT");

    // Database calls run on this background thread so the window never freezes.
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "db-worker");
        t.setDaemon(true);
        return t;
    });

    // Builds the clients list (reads all users from the DB) off the UI thread.
    private final ExecutorService refresher = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "clients-refresh");
        t.setDaemon(true);
        return t;
    });

    // The server calls these from its own threads; every UI change goes through Platform.runLater.
    private final ServerListener serverListener = new ServerListener() {
        @Override
        public void onClientConnected(ClientHandler c) {
            Platform.runLater(() -> log("Client connected: " + c.getAddress()));
            refreshClients();
        }

        @Override
        public void onClientDisconnected(ClientHandler c) {
            Platform.runLater(() -> log("Client left: #" + c.getClientId()));
            refreshClients();
        }

        @Override
        public void onClientUserChanged(ClientHandler c) {
            // Nothing here: the list is refreshed in onRequestHandled
            // only when the request was LOGIN / REGISTER / LOGOUT.
        }

        public void onRequestHandled(ClientHandler c, String line) {
            String action = extractAction(line);
            if (SESSION_ACTIONS.contains(action)) {
                refreshClients();
            }
        }
    };

    @FXML
    private void initialize() {
        // Items cards: redraw whenever the list or the sort order changes
        itemSortBox.getItems().setAll(SORT_BY_ID, SORT_BY_NAME, SORT_PRICE_LOW, SORT_PRICE_HIGH);
        itemSortBox.setValue(SORT_BY_ID);
        itemSortBox.valueProperty().addListener((obs, oldValue, newValue) -> renderItems());
        items.addListener((ListChangeListener<Item>) change -> renderItems());

        // Selecting a card loads it into the form (for Update / Delete)
        selectedItem.addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                fillItemForm(selected);
            } else {
                itemFormTitle.setText(FORM_TITLE_ADD);
            }
        });
        updateItemButton.disableProperty().bind(selectedItem.isNull());
        deleteItemButton.disableProperty().bind(selectedItem.isNull());

        // Clients table (all users: Online / Offline)
        clientIdCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(String.valueOf(c.getValue().getId())));
        clientUserCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getUserName()));
        clientAddressCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAddress()));
        clientConnectedAtCol.setCellValueFactory(c -> {
            LocalDateTime t = c.getValue().getConnectedAt();
            return new ReadOnlyObjectWrapper<>(t == null ? "-" : t.format(DATE_TIME));
        });
        clientStatusCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStatus()));
        clientsTable.setItems(clients);

        // Disconnect only works on a row that is selected AND online
        disconnectClientButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            ClientInfo sel = clientsTable.getSelectionModel().getSelectedItem();
            return sel == null || !"Online".equals(sel.getStatus());
        }, clientsTable.getSelectionModel().selectedItemProperty()));

        clientsCountLabel.setText("Connected clients: 0");

        portField.setText(String.valueOf(Server.PORT));

        refreshItems();
        refreshClients();
    }

    //  Start / Stop

    @FXML
    private void onStart() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showWarning("Enter a valid port number (1 to 65535).");
            return;
        }
        final int serverPort = port;
        startButton.setDisable(true);
        // The server only starts if the database is reachable.
        runAsync(() -> {
                    try (Connection ignored = DatabaseConnection.getConnection()) {
                        return Boolean.TRUE;
                    }
                },
                ok -> {
                    setDbStatus(true);
                    try {
                        server.start(serverPort, msg -> Platform.runLater(() -> log(msg)), serverListener);
                    } catch (IOException e) {
                        startButton.setDisable(false);
                        log("Could not start server: " + e.getMessage());
                        showWarning("Could not start server on port " + serverPort + ": " + e.getMessage());
                        return;
                    }
                    // Close the server when the window is closed
                    startButton.getScene().getWindow().setOnHidden(e -> server.stop());
                    setRunning(true);
                    refreshItems();
                    refreshClients();
                },
                t -> {
                    startButton.setDisable(false);
                    onDbError(t);
                });
    }

    @FXML
    private void onStop() {
        server.stop();
        for (ClientHandler c : ClientHandler.getClients()) {
            c.disconnect();
        }
        setRunning(false);
        log("Server stopped");
        // Everyone is offline now, so the list shows all users as Offline.
        refreshClients();
    }

    private void setRunning(boolean running) {
        statusLabel.setText(running ? "● Running" : "● Stopped");
        statusLabel.setStyle(running
                ? "-fx-text-fill: #27ae60; -fx-font-weight: bold;"
                : "-fx-text-fill: #c0392b; -fx-font-weight: bold;");
        startButton.setDisable(running);
        stopButton.setDisable(!running);
        portField.setDisable(running);
    }

    // Items (admin: add / edit / delete)

    private void refreshItems() {
        runAsync(itemDAO::getAllItems, list -> {
            items.setAll(list);
            setDbStatus(true);
        }, this::onDbError);
    }

    @FXML
    private void onRefreshItems() {
        refreshItems();
    }

    /** Rebuilds the cards from the items list, in the chosen order. */
    private void renderItems() {
        // Sorting keeps the selected card; a reload from the database clears it.
        Item current = selectedItem.get();
        if (items.stream().noneMatch(i -> i == current)) {
            selectedItem.set(null);
        }
        itemsGrid.getChildren().clear();

        List<Item> sorted = new ArrayList<>(items);
        sorted.sort(currentItemOrder());
        for (Item item : sorted) {
            itemsGrid.getChildren().add(createItemCard(item));
        }
    }

    private Comparator<Item> currentItemOrder() {
        Comparator<Item> byId = Comparator.comparingInt(i -> i.getItemId());
        Comparator<Item> byName = Comparator.comparing(i -> nullToEmpty(i.getName()), String.CASE_INSENSITIVE_ORDER);
        Comparator<Item> byPrice = Comparator.comparingDouble(i -> i.getPrice());

        String sort = itemSortBox.getValue();
        if (SORT_BY_NAME.equals(sort)) return byName;
        if (SORT_PRICE_LOW.equals(sort)) return byPrice;
        if (SORT_PRICE_HIGH.equals(sort)) return byPrice.reversed();
        return byId;
    }

    private Node createItemCard(Item item) {
        StackPane imageBox = new StackPane();
        imageBox.setMinSize(166, 110);
        imageBox.setMaxSize(166, 110);

        Image image = loadItemImage(item.getImagePath(), 166, 110);
        imageBox.getChildren().add(image != null ? new ImageView(image) : new Label("No image"));

        Label name = new Label(nullToEmpty(item.getName()));
        name.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #3c2f52;");

        Label price = new Label(String.format(Locale.ROOT, "EGP %.2f   #%d", item.getPrice(), item.getItemId()));
        price.setStyle("-fx-font-weight: bold; -fx-text-fill: #a14f6a;");

        Label description = new Label(nullToEmpty(item.getDescription()));
        description.setWrapText(true);
        description.setMinHeight(34);
        description.setMaxHeight(34);
        description.setStyle("-fx-font-size: 12px; -fx-text-fill: #7e6f96;");

        VBox card = new VBox(6, imageBox, name, price, description);
        card.setAlignment(Pos.TOP_LEFT);
        card.setPadding(new Insets(10));
        card.setMinWidth(190);
        card.setPrefWidth(190);
        card.setMaxWidth(190);
        card.setStyle(item == selectedItem.get() ? CARD_SELECTED_STYLE : CARD_STYLE);
        card.setOnMouseClicked(e -> {
            clearCardSelection();
            card.setStyle(CARD_SELECTED_STYLE);
            selectedItem.set(item);
        });
        return card;
    }

    private void clearCardSelection() {
        itemsGrid.getChildren().forEach(node -> node.setStyle(CARD_STYLE));
    }

    @FXML
    private void onAddItem() {
        Item item = readItemForm();
        if (item == null) return;
        File imageToUpload = pendingItemImageFile;

        // createdBy stays null: the item is added by the admin, not by a user.
        runAsync(() -> addItemWithImage(item, imageToUpload), newId -> {
            log("Item added: " + item.getName() + " (#" + newId + ")");
            onClearItemForm();
            refreshItems();
        }, this::onItemSaveError);
    }

    @FXML
    private void onUpdateItem() {
        Item selected = selectedItem.get();
        if (selected == null) return;

        Item item = readItemForm();
        if (item == null) return;
        item.setItemId(selected.getItemId());
        File imageToUpload = pendingItemImageFile;

        runAsync(() -> updateItemWithImage(item, selected.getImagePath(), imageToUpload), updated -> {
            if (updated) {
                log("Item updated: " + item.getName() + " (#" + item.getItemId() + ")");
                onClearItemForm();
                refreshItems();
            } else {
                showWarning("Item #" + item.getItemId() + " no longer exists.");
                refreshItems();
            }
        }, this::onItemSaveError);
    }

    @FXML
    private void onDeleteItem() {
        Item selected = selectedItem.get();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + selected.getName() + "\"?", ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        confirm.initOwner(itemsGrid.getScene().getWindow());
        if (confirm.showAndWait().filter(b -> b == ButtonType.OK).isEmpty()) return;

        int id = selected.getItemId();
        String name = selected.getName();
        runAsync(() -> itemDAO.deleteItem(id), deleted -> {
            if (deleted) {
                log("Item deleted: " + name + " (#" + id + ")");
                onClearItemForm();
            } else {
                // ItemDAO refuses to delete an item that is already in somebody's wish list
                showWarning("Can't delete \"" + name + "\": it is used in a user's wish list.");
            }
            refreshItems();
        }, this::onDbError);
    }

    @FXML
    private void onClearItemForm() {
        selectedItem.set(null);
        clearCardSelection();
        itemNameField.clear();
        itemPriceField.clear();
        itemImageField.clear();
        pendingItemImageFile = null;
        itemImagePreview.setImage(null);
        itemUrlField.clear();
        itemDescriptionArea.clear();
        itemFormTitle.setText(FORM_TITLE_ADD);
    }

    @FXML
    private void onBrowseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose item image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(itemsGrid.getScene().getWindow());
        if (file != null) {
            pendingItemImageFile = file;
            itemImageField.setText(file.getName() + " (uploads when saved)");
            itemImagePreview.setImage(new Image(file.toURI().toString(), 72, 72, true, true));
        }
    }

    private void fillItemForm(Item item) {
        itemFormTitle.setText("Editing item #" + item.getItemId());
        itemNameField.setText(nullToEmpty(item.getName()));
        itemPriceField.setText(String.format(Locale.ROOT, "%.2f", item.getPrice()));
        pendingItemImageFile = null;
        itemImageField.setText(nullToEmpty(item.getImagePath()));
        showStoredItemImage(item.getImagePath());
        itemUrlField.setText(nullToEmpty(item.getProductUrl()));
        itemDescriptionArea.setText(nullToEmpty(item.getDescription()));
    }

    /** Reads and validates the form. Returns null (after showing a warning) if something is wrong. */
    private Item readItemForm() {
        String name = itemNameField.getText().trim();
        if (name.isEmpty()) {
            showWarning("Item name is required.");
            itemNameField.requestFocus();
            return null;
        }

        double price;
        try {
            price = Double.parseDouble(itemPriceField.getText().trim().replace(',', '.'));
            if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            showWarning("Enter a valid price (0 or more).");
            itemPriceField.requestFocus();
            return null;
        }

        Item item = new Item();
        item.setName(name);
        item.setPrice(price);
        item.setDescription(itemDescriptionArea.getText().trim());
        String imagePath = itemImageField.getText().trim();
        if (pendingItemImageFile == null && !isAllowedCatalogImageReference(imagePath)) {
            showWarning("Catalog images must be selected for upload or use an existing server image path.");
            return null;
        }
        item.setImagePath(pendingItemImageFile == null ? imagePath : null);
        item.setProductUrl(itemUrlField.getText().trim());
        return item;
    }

    private int addItemWithImage(Item item, File selectedImage) throws Exception {
        String uploadedPath = uploadSelectedImage(item, selectedImage);
        try {
            return itemDAO.addItem(item);
        } catch (Exception ex) {
            cleanupUnreferencedUpload(uploadedPath);
            throw ex;
        }
    }

    private boolean updateItemWithImage(Item item, String oldImagePath, File selectedImage) throws Exception {
        String uploadedPath = uploadSelectedImage(item, selectedImage);
        try {
            boolean updated = itemDAO.updateItem(item);
            if (!updated) {
                cleanupUnreferencedUpload(uploadedPath);
            } else if (uploadedPath != null && oldImagePath != null && !oldImagePath.equals(uploadedPath)
                    && fileStorageService.resolveSafeExistingPath(oldImagePath) != null) {
                cleanupUnreferencedUpload(oldImagePath);
            }
            return updated;
        } catch (Exception ex) {
            cleanupUnreferencedUpload(uploadedPath);
            throw ex;
        }
    }

    private String uploadSelectedImage(Item item, File selectedImage) throws IOException {
        if (selectedImage == null) {
            return null;
        }
        String storedPath = fileStorageService.storeCatalogImage(selectedImage.toPath());
        item.setImagePath(storedPath);
        return storedPath;
    }

    private boolean isAllowedCatalogImageReference(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return true;
        }
        if (imagePath.startsWith("/imgs/") || imagePath.startsWith("imgs/")) {
            return !imagePath.contains("..") && !imagePath.contains(":");
        }
        FileStorageService.SafePathResolution stored = fileStorageService.resolveSafeExistingPath(imagePath);
        return stored != null
                && "wishlist".equals(stored.category.getFolderName())
                && !Files.isSymbolicLink(stored.absolutePath)
                && Files.isRegularFile(stored.absolutePath);
    }

    private void showStoredItemImage(String imagePath) {
        itemImagePreview.setImage(loadItemImage(imagePath, 72, 72));
    }

    /** Looks in the server storage first, then in the resources. Returns null if not found. */
    private Image loadItemImage(String imagePath, double width, double height) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return null;
        }
        FileStorageService.SafePathResolution stored = fileStorageService.resolveSafeExistingPath(imagePath);
        if (stored != null && !Files.isSymbolicLink(stored.absolutePath)
                && Files.isRegularFile(stored.absolutePath)) {
            return new Image(stored.absolutePath.toUri().toString(), width, height, true, true, true);
        }
        String resourcePath = imagePath.startsWith("/") ? imagePath : "/" + imagePath;
        java.net.URL resource = getClass().getResource(resourcePath);
        return resource == null ? null
                : new Image(resource.toExternalForm(), width, height, true, true, true);
    }

    private void cleanupUnreferencedUpload(String path) {
        if (path != null && !fileStorageService.deleteIfUnreferenced(path)) {
            LOG.log(System.Logger.Level.WARNING,
                    "Uploaded image was retained because it is referenced or safe cleanup could not be verified: {0}", path);
        }
    }

    private void onItemSaveError(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        log("Catalog item save failed: " + cause.getMessage());
        showWarning("Could not save the catalog item: "
                + (cause.getMessage() == null ? "An unexpected error occurred." : cause.getMessage()));
    }

    // ================= Clients (all users + live connections) =================

    @FXML
    private void onDisconnectClient() {
        ClientInfo selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        // Closing the socket ends the client's thread, which calls onClientDisconnected and refreshes the list.
        selected.disconnect();
        log("Client disconnected by admin: " + selected.getUserName());
    }

    /** Rebuilds the table: every user from the DB (Online if connected, else Offline) + guests. */
    private void refreshClients() {
        refresher.execute(() -> {
            try {
                List<ClientInfo> rows = ClientListBuilder.build();
                int connected = ClientHandler.getClients().size();
                Platform.runLater(() -> {
                    clients.setAll(rows);
                    clientsCountLabel.setText("Connected clients: " + connected);
                });
            } catch (SQLException e) {
                e.printStackTrace();
                Platform.runLater(() -> log("Could not load users: " + e.getMessage()));
            }
        });
    }

    /** Only the action name is logged, never the whole line (it contains passwords on LOGIN/REGISTER). */
    private static String extractAction(String line) {
        try {
            return JsonParser.parseString(line).getAsJsonObject().get("action").getAsString();
        } catch (RuntimeException e) {
            return "(invalid request)";
        }
    }

    /** Called by the socket server for every handled request. Safe to call from any thread. */
//    public void requestHandled(String description) {
//        int n = requestCount.incrementAndGet();
//        Platform.runLater(() -> {
//            requestsCountLabel.setText("Requests handled: " + n);
//            log(description);
//        });
//    }

    // Log

    @FXML
    private void onClearLog() {
        logArea.clear();
    }

    private void log(String text) {
        double scroll = logArea.getScrollTop();
        logArea.appendText("[" + LocalTime.now().format(TIME) + "] " + text + "\n");
        logArea.setScrollTop(autoScrollCheck.isSelected() ? Double.MAX_VALUE : scroll);
        messageLabel.setText(text);
    }

    // Helpers

    private <T> void runAsync(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        dbExecutor.execute(task);
    }

    private void setDbStatus(boolean connected) {
        dbStatusLabel.setText(connected ? "Database: connected" : "Database: not connected");
    }

    private void onDbError(Throwable t) {
        setDbStatus(false);
        log("Database error: " + t.getMessage());
        t.printStackTrace();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.initOwner(itemsGrid.getScene().getWindow());
        alert.showAndWait();
    }
}