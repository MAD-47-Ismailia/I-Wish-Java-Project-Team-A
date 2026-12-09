package com.mycompany.iwish;

import com.mycompany.iwish.database.DatabaseConnection;
import com.mycompany.iwish.item.Item;
import com.mycompany.iwish.item.ItemDAO;
import com.mycompany.iwish.server.ClientInfo;
import java.sql.Connection;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/**
 * Controller for ServerView.fxml.
 *
 * Items tab   : read-only list of items, loaded with ItemDAO (written by the other team).
 * Clients tab : live socket connections, filled by the socket server through
 *               addClient / removeClient.
 * Log tab     : one line per event, filled through log / requestHandled.
 */
public class ServerController {

    // ===== Top bar =====
    @FXML private Label statusLabel;
    @FXML private TextField portField;
    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Label dbStatusLabel;
    @FXML private Label clientsCountLabel;
    @FXML private Label requestsCountLabel;

    // ===== Items tab =====
    @FXML private TableView<Item> itemsTable;
    @FXML private TableColumn<Item, String> itemIdCol;
    @FXML private TableColumn<Item, String> itemNameCol;
    @FXML private TableColumn<Item, String> itemPriceCol;
    @FXML private TableColumn<Item, String> itemDescriptionCol;

    // ===== Clients tab =====
    @FXML private TableView<ClientInfo> clientsTable;
    @FXML private TableColumn<ClientInfo, String> clientIdCol;
    @FXML private TableColumn<ClientInfo, String> clientUserCol;
    @FXML private TableColumn<ClientInfo, String> clientAddressCol;
    @FXML private TableColumn<ClientInfo, String> clientConnectedAtCol;
    @FXML private TableColumn<ClientInfo, String> clientStatusCol;
    @FXML private Button disconnectClientButton;

    // ===== Log tab =====
    @FXML private CheckBox autoScrollCheck;
    @FXML private TextArea logArea;

    // ===== Status bar =====
    @FXML private Label messageLabel;

    // ===== Data =====
    private final ItemDAO itemDAO = new ItemDAO();
    private final ObservableList<Item> items = FXCollections.observableArrayList();
    private final ObservableList<ClientInfo> clients = FXCollections.observableArrayList();

    private final AtomicInteger requestCount = new AtomicInteger();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Database calls run on this background thread so the window never freezes. */
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "db-worker");
        t.setDaemon(true);
        return t;
    });

    @FXML
    private void initialize() {
        // Items table (Item and ItemDAO are written by the other team)
        itemIdCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(String.valueOf(c.getValue().getItemId())));
        itemNameCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(nullToEmpty(c.getValue().getName())));
        itemPriceCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(String.format(Locale.ROOT, "%.2f", c.getValue().getPrice())));
        itemDescriptionCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(nullToEmpty(c.getValue().getDescription())));
        itemsTable.setItems(items);

        // Clients table
        clientIdCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(String.valueOf(c.getValue().getId())));
        clientUserCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getUserName()));
        clientAddressCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAddress()));
        clientConnectedAtCol.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getConnectedAt().format(DATE_TIME)));
        clientStatusCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getStatus()));
        clientsTable.setItems(clients);
        clientsCountLabel.textProperty().bind(Bindings.size(clients).asString("Connected clients: %d"));
        disconnectClientButton.disableProperty()
                .bind(clientsTable.getSelectionModel().selectedItemProperty().isNull());

        refreshItems();
    }

    // ================= Start / Stop =================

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
                    setRunning(true);
                    log("Server started on port " + serverPort);
                    refreshItems();
                    // TODO: open ServerSocket(serverPort) and accept clients in a background thread
                },
                t -> {
                    startButton.setDisable(false);
                    onDbError(t);
                });
    }

    @FXML
    private void onStop() {
        for (ClientInfo c : new ArrayList<>(clients)) {
            c.disconnect();
        }
        clients.clear();
        setRunning(false);
        log("Server stopped");
        // TODO: close the ServerSocket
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

    // ================= Items (read-only) =================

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

    // ================= Clients (live connections) =================

    @FXML
    private void onDisconnectClient() {
        ClientInfo selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        selected.disconnect();
        clients.remove(selected);
        log("Client disconnected by admin: " + selected.getUserName());
    }

    /** Called by the socket server when a client logs in. Safe to call from any thread. */
    public void addClient(ClientInfo client) {
        Platform.runLater(() -> {
            clients.add(client);
            log("Client connected: " + client.getUserName() + " (" + client.getAddress() + ")");
        });
    }

    /** Called by the socket server when a client leaves. Safe to call from any thread. */
    public void removeClient(int clientId) {
        Platform.runLater(() -> {
            clients.removeIf(c -> c.getId() == clientId);
            log("Client left: #" + clientId);
        });
    }

    /** Called by the socket server for every handled request. Safe to call from any thread. */
    public void requestHandled(String description) {
        int n = requestCount.incrementAndGet();
        Platform.runLater(() -> {
            requestsCountLabel.setText("Requests handled: " + n);
            log(description);
        });
    }

    // ================= Log =================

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

    // ================= Helpers =================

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
        alert.showAndWait();
    }
}