/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.IOException;
import java.net.URL;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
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
    
    private Stage pickerStage;
    private WishlistItemModel selectedItem;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        Platform.runLater(() -> {
            renderResults();
        });
    }    

    public void setPickerStage(Stage pickerStage) {
        this.pickerStage = pickerStage;
    }

    public WishlistItemModel getSelectedItem() {
        return selectedItem;
    }

    @FXML 
    private void onClearSearch() {
        searchField.clear();
        searchField.requestFocus();
    }

    @FXML 
    private void onBack() {
        pickerStage.close();
    }

    @FXML
    private void onSearchFieldKeyPressed(KeyEvent event) {
        renderResults();
    }
    
    private void renderResults() {
        resultsList.getChildren().clear();
        String query = searchField.getText() == null
            ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        for (WishlistItemModel item : WishlistMockData.CATALOG) {
            String name = item.title == null ? "" : item.title.toLowerCase(Locale.ROOT);
            String description = item.description == null ? "" : item.description.toLowerCase(Locale.ROOT);
            if (!name.contains(query) && !description.contains(query)) continue;
            resultsList.getChildren().add(loadItemRow(item));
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
        pickerStage.close();
    }
}

