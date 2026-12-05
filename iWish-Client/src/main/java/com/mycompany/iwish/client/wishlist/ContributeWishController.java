package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

public class ContributeWishController {
    @FXML 
    private Label dialogTitle;
    @FXML 
    private Label itemName;
    @FXML 
    private ImageView itemImage;
    @FXML 
    private Label friendName;
    @FXML 
    private Label itemPrice;
    @FXML 
    private Label contributedAmount;
    @FXML 
    private Label remainingAmount;
    @FXML 
    private TextField amountField;
    @FXML 
    private Label errorMessage;

    private Consumer<Double> onContribute;
    private double maxContribution;

    public void setData(WishlistItemModel item, FriendModel friend, Consumer<Double> onContribute) {
        dialogTitle.setText("Chip in for " + friend.name);
        itemName.setText(item.title);
        itemImage.setImage(item.getImage());
        friendName.setText("For " + friend.name);
        itemPrice.setText(item.getPrice());
        contributedAmount.setText(String.format(java.util.Locale.US, "EGP %.2f raised", item.getContributedAmount()));
        remainingAmount.setText(String.format(java.util.Locale.US, "Still to go · EGP %.2f", item.getRemainingAmount()));
        
        this.onContribute = onContribute;
        maxContribution = item.getRemainingAmount();
        amountField.setText(String.format(java.util.Locale.US, "%.2f", Math.min(25, item.getRemainingAmount())));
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
    private void onAddContribution() {
        double amount = Double.parseDouble(amountField.getText().trim());
        if (!Double.isFinite(amount) || amount <= 0) {
            errorMessage.setText("Enter a valid contribution amount.");
            errorMessage.setVisible(true);
            errorMessage.setManaged(true);
         }
            
         if (amount > maxContribution) {
            errorMessage.setText(String.format(java.util.Locale.US, "Enter an amount up to EGP %.2f.", maxContribution));
            errorMessage.setVisible(true);
            errorMessage.setManaged(true);
            return;
        }
            
        if (onContribute != null) 
            onContribute.accept(amount);
        close();
    }

    private void close() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
