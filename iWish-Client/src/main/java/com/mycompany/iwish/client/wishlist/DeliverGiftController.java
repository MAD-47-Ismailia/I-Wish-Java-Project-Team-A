package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.io.File;
import java.util.function.BiConsumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class DeliverGiftController {
    @FXML 
    private Label recipientLine;
    @FXML 
    private Label itemName;
    @FXML 
    private ImageView itemImage;
    @FXML 
    private Label itemFunding;
    @FXML 
    private Label videoName;
    @FXML 
    private Label validationMessage;
    @FXML 
    private TextArea personalMessage;

    private File selectedVideo;
    private BiConsumer<File, String> onSend;

    public void setData(WishlistItemModel item, FriendModel friend, BiConsumer<File, String> onSend) {
        itemName.setText(item.title);
        itemImage.setImage(item.getImage());
        itemFunding.setText(item.getPrice() + " · Fully Funded");
        recipientLine.setText("Send a little video and a personal note to " + friend.name + ".");
        personalMessage.setText("Hope this makes you smile! Your wish finally came true!");
        this.onSend = onSend;
    }

    @FXML 
    private void onClose() { 
        close(); 
    }
    
    @FXML 
    private void onCancel() { 
        close(); 
    }

    @FXML 
    private void onBrowseVideo() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a gift video");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Video files", "*.mp4", "*.mov", "*.avi", "*.m4v", "*.webm"));
        selectedVideo = chooser.showOpenDialog(videoName.getScene().getWindow());
        if (selectedVideo != null) {
            videoName.setText(selectedVideo.getName());
            validationMessage.setVisible(false);
            validationMessage.setManaged(false);
        }
    }

    @FXML 
    private void onSendGift() {
        if (selectedVideo == null) {
            validationMessage.setText("Choose a short video before sending the gift.");
            validationMessage.setVisible(true);
            validationMessage.setManaged(true);
            return;
        }
        if (onSend != null) 
            onSend.accept(selectedVideo, personalMessage.getText());
        close();
    }

    private void close() { 
        ((Stage) videoName.getScene().getWindow()).close(); 
    }
}
