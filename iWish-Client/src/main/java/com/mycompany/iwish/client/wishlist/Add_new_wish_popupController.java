/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * FXML Controller class
 *
 * @author engmg
 */
public class Add_new_wish_popupController implements Initializable {

    @FXML
    private Button closeBtn;
    @FXML
    private StackPane productImgArea;
    @FXML
    private ImageView productImg;
    @FXML
    private Label addProductText;
    @FXML
    private Label addProductTextDescription;
    @FXML
    private TextField productNameTextField;
    @FXML
    private TextField productPriceTextField;
    @FXML
    private TextField productLinkTextField;
    @FXML
    private TextArea productDescriptionTextField;
    @FXML
    private Label errorMsg;
    @FXML
    private Button cancelBtn;
    @FXML
    private Button addToWishlistBtn;
    @FXML
    private Button clearCatalogSelectionBtn;
    @FXML
    private Label popupEyebrow;
    @FXML
    private Label popupTitle;
    /**
     * Initializes the controller class.
     */

    private File selectedImageFile = null;
    private String selectedImagePath;
    private WishlistItemModel newWish;
    private WishlistItemModel itemBeingEdited;
    private Integer selectedCatalogItemId;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // TODO
    }

    @FXML
    private void onCloseBtn(ActionEvent event) {
        Stage stage = (Stage) closeBtn.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void onProductImgAreaMouseClicked(MouseEvent event) {
        if (selectedCatalogItemId != null) {
            return;
        }
        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Choose Product Image");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Image Files",
                        "*.png", "*.jpg", "*.jpeg"
                )
        );

        File file = fileChooser.showOpenDialog(
                productImgArea.getScene().getWindow()
        );

        if (file != null) {
            selectedImageFile = file;

            productImg.setImage(new Image(file.toURI().toString()));
            addProductText.setVisible(false);
            addProductTextDescription.setVisible(false);
            productImg.setVisible(true);
        }
    }

    @FXML
    private void onCancelBtn(ActionEvent event) {
        Stage stage = (Stage) closeBtn.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void onBrowseCatalog(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/mycompany/iwish/client/wishlist/wishlist_catalog.fxml"));
            Parent catalogView = loader.load();
            WishlistCatalogController catalogController = loader.getController();

            Stage picker = new Stage();
            picker.initOwner(closeBtn.getScene().getWindow());
            picker.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            picker.initStyle(javafx.stage.StageStyle.UNDECORATED);
            picker.setScene(new Scene(catalogView));
            picker.setResizable(false);

            catalogController.setPickerStage(picker);
            picker.showAndWait();

            WishlistItemModel catalogItem = catalogController.getSelectedItem();
            if (catalogItem == null) {
                return;
            }

            productNameTextField.setText(catalogItem.title);
            productPriceTextField.setText(String.valueOf(catalogItem.getNumericPrice()));
            productDescriptionTextField.setText(catalogItem.description);
            productLinkTextField.setText(catalogItem.link == null ? "" : catalogItem.link);
            selectedCatalogItemId = catalogItem.getCatalogItemId();
            selectedImageFile = null;
            selectedImagePath = catalogItem.getImagePath();
            productImg.setImage(catalogItem.getImage());

            productImg.setVisible(true);
            addProductText.setVisible(false);
            addProductTextDescription.setVisible(false);
            setCatalogFieldsEditable(false);
            clearCatalogSelectionBtn.setVisible(true);
            clearCatalogSelectionBtn.setManaged(true);
        } catch (java.io.IOException ex) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.ERROR,
                    "Could not open the Wishlist catalog.", ex);
        }
    }

    @FXML
    private void onUseCustomItem() {
        selectedCatalogItemId = null;
        setCatalogFieldsEditable(true);
        clearCatalogSelectionBtn.setVisible(false);
        clearCatalogSelectionBtn.setManaged(false);
    }

    private void setCatalogFieldsEditable(boolean editable) {
        productNameTextField.setEditable(editable);
        productPriceTextField.setEditable(editable);
        productLinkTextField.setEditable(editable);
        productDescriptionTextField.setEditable(editable);
    }

    @FXML
    private void onaddToWishlistBtn(ActionEvent event) {
        String name = productNameTextField.getText().trim();
        String priceText = productPriceTextField.getText().trim();
        String link = productLinkTextField.getText().trim();
        String description = productDescriptionTextField.getText().trim();

        if (name.isEmpty() || priceText.isEmpty() || description.isEmpty()) {
            errorMsg.setText("Please enter a name, price, and description.");
            errorMsg.setVisible(true);
            return;
        }

        final double price;
        try {
            price = Double.parseDouble(priceText.replace(",", "").replace("EGP", "").trim());
        } catch (NumberFormatException ex) {
            errorMsg.setText("Please enter a valid price, using numbers only.");
            errorMsg.setVisible(true);
            return;
        }

        if (!Double.isFinite(price) || price < 0) {
            errorMsg.setText("Please enter a valid non-negative price.");
            errorMsg.setVisible(true);
            return;
        }

        errorMsg.setVisible(false);
        String imagePath = selectedImageFile != null ? selectedImageFile.toURI().toString()
                : selectedImagePath != null ? selectedImagePath
                        : itemBeingEdited != null ? itemBeingEdited.getImagePath() : "/imgs/Instax Mini 12 Camera.png";
        newWish = itemBeingEdited == null ? new WishlistItemModel(imagePath, name, description, price) : itemBeingEdited;
        newWish.title = name;
        newWish.description = description;
        newWish.setPrice(price);
        newWish.setImgPath(imagePath);
        newWish.link = link;
        if (selectedCatalogItemId != null && itemBeingEdited == null) {
            newWish.setCatalogItemId(selectedCatalogItemId);
        }

        Stage stage = (Stage) closeBtn.getScene().getWindow();
        stage.close();
    }

    public WishlistItemModel getNewWish() {
        return newWish;
    }

    public void setWishToEdit(WishlistItemModel item) {
        itemBeingEdited = item;
        selectedImagePath = item.getImagePath();
        productNameTextField.setText(item.title);
        productPriceTextField.setText(String.valueOf(item.getNumericPrice()));
        productLinkTextField.setText(item.link == null ? "" : item.link);
        productDescriptionTextField.setText(item.description);

        if (item.getImage() != null) {
            productImg.setImage(item.getImage());
            productImg.setVisible(true);
            addProductText.setVisible(false);
            addProductTextDescription.setVisible(false);
        }

        addToWishlistBtn.setText("Save changes");
        clearCatalogSelectionBtn.setVisible(false);
        clearCatalogSelectionBtn.setManaged(false);
        popupEyebrow.setText("MAKE IT A LITTLE MORE YOU");
        popupTitle.setText("Edit your wish");
    }
}
