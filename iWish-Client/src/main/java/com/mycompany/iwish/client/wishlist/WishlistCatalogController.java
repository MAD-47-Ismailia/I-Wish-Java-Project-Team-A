/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
/**
 * FXML Controller class
 *
 * @author engmg
 */
public class WishlistCatalogController implements Initializable {


    @FXML
    private TextField searchField;
    @FXML
    private StackPane resultsArea;
    @FXML
    private ScrollPane resultsScrollPane;
    @FXML
    private VBox resultsList;
    @FXML
    private VBox noResultsBox;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Label errorLabel;
    
    private WishlistDialogSupport.ModalDialog pickerDialog;
    private WishlistItemModel selectedItem;
    private final AtomicInteger requestNumber = new AtomicInteger();
    private PauseTransition searchDelay;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        searchDelay = new PauseTransition(Duration.millis(180));
        searchDelay.setOnFinished(event -> search());
        load(WishlistApi.getCatalogItems());
    }    

    public void setPickerDialog(WishlistDialogSupport.ModalDialog pickerDialog) {
        this.pickerDialog = pickerDialog;
    }

    public WishlistItemModel getSelectedItem() {
        return selectedItem;
    }

    @FXML 
    private void onClearSearch() {
        searchField.clear();
        searchField.requestFocus();
        load(WishlistApi.getCatalogItems());
    }

    @FXML 
    private void onBack() {
        pickerDialog.close();
    }

    @FXML
    private void onSearchFieldKeyReleased() {
        searchDelay.playFromStart();
    }

    private void search() {
        String keyword = searchField.getText() == null ? "" : searchField.getText().trim();
        load(keyword.isEmpty() ? WishlistApi.getCatalogItems() : WishlistApi.searchCatalog(keyword));
    }

    private void load(CompletableFuture<List<WishlistItemModel>> request) {
        int currentRequest = requestNumber.incrementAndGet();
        setLoading(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        request.whenComplete((items, error) -> Platform.runLater(() -> {
            if (currentRequest != requestNumber.get()) return;
            setLoading(false);
            if (error != null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause() : error;
                System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR,
                        "Could not load catalog items", cause);
                resultsList.getChildren().clear();
                resultsScrollPane.setVisible(false);
                resultsScrollPane.setManaged(false);
                noResultsBox.setVisible(false);
                noResultsBox.setManaged(false);
                errorLabel.setText(cause instanceof WishlistApiException
                        ? ((WishlistApiException) cause).getUserMessage("catalog")
                        : "Could not load the catalog. Check your connection and try again.");
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
                return;
            }
            renderResults(items);
        }));
    }

    private void setLoading(boolean loading) {
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }

    private void renderResults(List<WishlistItemModel> items) {
        resultsList.getChildren().clear();
        for (WishlistItemModel item : items) {
            HBox row = loadItemRow(item);
            if (row != null) resultsList.getChildren().add(row);
        }

        boolean empty = resultsList.getChildren().isEmpty();
        resultsScrollPane.setVisible(!empty);
        resultsScrollPane.setManaged(!empty);
        noResultsBox.setVisible(empty);
        noResultsBox.setManaged(empty);
    }

    private HBox loadItemRow(WishlistItemModel item) {
        try {
            URL rowResource = getClass().getResource("/com/mycompany/iwish/client/wishlist/wishlist_catalog_item.fxml");
            
            FXMLLoader loader = new FXMLLoader(rowResource);
            HBox row = loader.load();
            WishlistCatalogItemController rowController = loader.getController();
            rowController.setItem(item, this::select);
            return row;
        } catch (IOException ex) {
            System.getLogger(WishlistCatalogController.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
        return null;
    }

    private void select(WishlistItemModel item) {
        selectedItem = item;
        pickerDialog.close();
    }
}

