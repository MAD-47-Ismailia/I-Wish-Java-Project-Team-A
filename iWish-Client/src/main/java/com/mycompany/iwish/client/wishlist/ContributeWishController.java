package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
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
    @FXML
    private Button addButton;
    @FXML
    private Button closeButton;
    @FXML
    private Button cancelButton;
    @FXML
    private javafx.scene.control.ProgressIndicator progressIndicator;

    private Function<BigDecimal, CompletableFuture<ContributionApi.AddResult>> onContribute;
    private BigDecimal maxContribution;

    public void setData(WishlistItemModel item, FriendModel friend,
            Function<BigDecimal, CompletableFuture<ContributionApi.AddResult>> onContribute) {
        dialogTitle.setText("Chip in for " + friend.name);
        itemName.setText(item.title);
        itemImage.setImage(item.getImage());
        friendName.setText("For " + friend.name);
        itemPrice.setText(item.getPrice());
        contributedAmount.setText(String.format(java.util.Locale.US, "EGP %.2f raised", item.getContributedAmount()));
        remainingAmount.setText(String.format(java.util.Locale.US, "Still to go · EGP %.2f", item.getRemainingAmount()));

        this.onContribute = onContribute;
        maxContribution = BigDecimal.valueOf(item.getRemainingAmount()).setScale(2, java.math.RoundingMode.HALF_UP);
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
        final BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            errorMessage.setText("Enter a valid contribution amount.");
            errorMessage.setVisible(true);
            errorMessage.setManaged(true);
            return;
        }
        if (amount.scale() > 2 || amount.compareTo(BigDecimal.ZERO) <= 0) {
            errorMessage.setText("Enter a positive amount with up to two decimal places.");
            errorMessage.setVisible(true);
            errorMessage.setManaged(true);
            return;
        }
        if (amount.compareTo(maxContribution) > 0) {
            errorMessage.setText(String.format(java.util.Locale.US, "Enter an amount up to EGP %.2f.", maxContribution));
            errorMessage.setVisible(true);
            errorMessage.setManaged(true);
            return;
        }
        if (onContribute == null) {
            return;
        }
        setLoading(true);
        onContribute.apply(amount).whenComplete((result, error) -> Platform.runLater(() -> {
            setLoading(false);
            if (error != null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause() : error;
                if (cause instanceof WishlistApiException) {
                    errorMessage.setText(((WishlistApiException) cause).getUserMessage("contribution"));
                } else {
                    // A lost response can mean the server committed the insert. Avoid a duplicate retry.
                    addButton.setDisable(true);
                    amountField.setDisable(true);
                    errorMessage.setText("We couldn’t confirm whether this was saved. Refresh the wishlist before trying again.");
                }
                errorMessage.setVisible(true);
                errorMessage.setManaged(true);
                return;
            }
            if (result.refreshError != null) {
                errorMessage.setText("Contribution saved, but the updated total could not be loaded. Close and refresh the wishlist.");
                errorMessage.setVisible(true);
                errorMessage.setManaged(true);
            }
            close();
        }));
    }

    private void setLoading(boolean loading) {
        addButton.setDisable(loading);
        closeButton.setDisable(loading);
        cancelButton.setDisable(loading);
        amountField.setDisable(loading);
        progressIndicator.setVisible(loading);
        progressIndicator.setManaged(loading);
    }

    private void close() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
