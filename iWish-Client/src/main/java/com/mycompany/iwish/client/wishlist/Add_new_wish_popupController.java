package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.utils.FileTransferService;
import com.mycompany.iwish.client.utils.MediaCategory;
import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * FXML Controller class for adding or editing a wishlist item.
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
    private ProgressIndicator uploadProgress;
    @FXML
    private Button addToWishlistBtn;
    @FXML
    private Button clearCatalogSelectionBtn;
    @FXML
    private Label popupEyebrow;
    @FXML
    private Label popupTitle;

    private File selectedImageFile = null;
    private String selectedImagePath;
    private WishlistItemModel newWish;
    private WishlistItemModel itemBeingEdited;
    private Integer selectedCatalogItemId;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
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
                        "*.png", "*.jpg", "*.jpeg", "*.gif"
                )
        );

        File file = fileChooser.showOpenDialog(
                productImgArea.getScene().getWindow()
        );

        if (file != null) {
            String validationError = MediaCategory.WISHLIST.validateLocalFile(file);
            if (validationError != null) {
                errorMsg.setText(validationError);
                errorMsg.setVisible(true);
                return;
            }
            errorMsg.setVisible(false);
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
            MediaLoader.loadImageAsync(selectedImagePath, productImg, loaded -> {
                boolean hasImage = loaded != null;
                productImg.setVisible(hasImage);
                addProductText.setVisible(!hasImage);
                addProductTextDescription.setVisible(!hasImage);
            });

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

        if (selectedCatalogItemId != null && itemBeingEdited == null) {
            String catalogImg = selectedImagePath != null ? selectedImagePath : "/imgs/Instax Mini 12 Camera.png";
            finishAndClose(name, description, price, link, catalogImg);
            return;
        }

        if (selectedImageFile != null) {
            setUploading(true);
            File fileToUpload = selectedImageFile;
            FileTransferService.uploadFile(MediaCategory.WISHLIST, fileToUpload).whenComplete((serverPath, error) -> Platform.runLater(() -> {
                setUploading(false);
                if (error != null) {
                    Throwable cause = error instanceof CompletionException && error.getCause() != null
                            ? error.getCause()
                            : error;
                    errorMsg.setText(cause.getMessage() == null || cause.getMessage().isBlank()
                            ? "Could not upload the product image. Please try again."
                            : cause.getMessage());
                    errorMsg.setVisible(true);
                    return;
                }
                selectedImageFile = null;
                selectedImagePath = serverPath;
                finishAndClose(name, description, price, link, serverPath);
            }));
            return;
        }

        String imagePath = selectedImagePath != null
                ? selectedImagePath
                : itemBeingEdited != null ? itemBeingEdited.getImagePath() : "/imgs/Instax Mini 12 Camera.png";
        finishAndClose(name, description, price, link, imagePath);
    }

    private void finishAndClose(String name, String description, double price, String link, String imagePath) {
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

    private void setUploading(boolean uploading) {
        addToWishlistBtn.setDisable(uploading);
        cancelBtn.setDisable(uploading);
        closeBtn.setDisable(uploading);
        addToWishlistBtn.setText(uploading
                ? "Uploading..."
                : (itemBeingEdited != null ? "Save changes" : "Add to wishlist"));
        if (uploadProgress != null) {
            uploadProgress.setVisible(uploading);
            uploadProgress.setManaged(uploading);
        }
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

        MediaLoader.loadImageAsync(selectedImagePath, productImg, loaded -> {
            boolean hasImage = loaded != null;
            productImg.setVisible(hasImage);
            addProductText.setVisible(!hasImage);
            addProductTextDescription.setVisible(!hasImage);
        });

        addToWishlistBtn.setText("Save changes");
        clearCatalogSelectionBtn.setVisible(false);
        clearCatalogSelectionBtn.setManaged(false);
        popupEyebrow.setText("MAKE IT A LITTLE MORE YOU");
        popupTitle.setText("Edit your wish");
    }
}
