package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.utils.MediaLoader;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Rectangle;

public class WishlistCatalogItemController {

    @FXML
    private HBox row;
    @FXML
    private ImageView imageView;
    @FXML
    private Label nameLabel;
    @FXML
    private Label priceLabel;
    @FXML
    private Label descriptionLabel;
    @FXML
    private Label productUrlLabel;
    @FXML
    private Button chooseButton;

    private WishlistItemModel item;
    private Consumer<WishlistItemModel> onSelect;

    @FXML
    private void initialize() {
        Rectangle clip = new Rectangle(64, 64);
        clip.setArcWidth(10);
        clip.setArcHeight(10);
        imageView.setClip(clip);
    }

    public void setItem(WishlistItemModel item, Consumer<WishlistItemModel> onSelect) {
        this.item = item;
        this.onSelect = onSelect;
        imageView.setImage(null);
        MediaLoader.loadImageAsync(item.getImagePath(), imageView);
        nameLabel.setText(item.title == null ? "" : item.title);
        priceLabel.setText(item.getPrice());
        descriptionLabel.setText(item.description == null ? "" : item.description);
        productUrlLabel.setText(item.link == null || item.link.isBlank() ? "" : item.link);
    }

    @FXML
    private void onChoose() {
        selectItem();
    }

    @FXML
    private void onRowClicked(MouseEvent event) {
        Node target = event.getTarget() instanceof Node ? (Node) event.getTarget() : null;

        for (Node node = target; node != null && node != row; node = node.getParent()) {
            if (node == chooseButton) {
                return;
            }
        }
        selectItem();
    }

    private void selectItem() {
        if (item != null && onSelect != null) {
            onSelect.accept(item);
        }
    }
}
