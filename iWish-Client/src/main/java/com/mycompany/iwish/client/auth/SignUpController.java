package com.mycompany.iwish.client.auth;

import com.mycompany.iwish.client.App;
import java.io.IOException;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class SignUpController {

    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private DatePicker birthdayPicker;
    @FXML private Label errorLabel;
    @FXML private Button createAccountButton;

    @FXML
    private void initialize() {
        // "Future dates aren't available": disable every date after today.
        birthdayPicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isAfter(LocalDate.now()));
            }
        });
    }

    @FXML
    private void onCreateAccount() {
        String error = validate();
        if (error != null) {
            showError(error);
            return;
        }
        hideError();

        // TODO (next week): send REGISTER request to the server.
        System.out.println("Sign up OK: " + fullNameField.getText().trim()
                + " / " + emailField.getText().trim());
        try {
            App.setRoot("home");
        } catch (IOException e) {
            showError("Could not open the dashboard.");
            e.printStackTrace();
        }
    }

    @FXML
    private void onGoToLogin() {
        try {
            App.setRootResource("/com/mycompany/iwish/client/auth/Login.fxml");
        } catch (IOException e) {
            showError("Could not open the sign-in screen.");
            e.printStackTrace();
        }
    }

    /** Returns an error message, or null if everything is valid. */
    private String validate() {
        String name = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();
        LocalDate birthday = birthdayPicker.getValue();

        if (name.isEmpty()) {
            return "Please enter your full name.";
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "Please enter a valid email address.";
        }
        if (password.length() < 8 || password.length() > 72) {
            return "Password must be 8 to 72 characters.";
        }
        if (!password.equals(confirm)) {
            return "Passwords don't match.";
        }
        if (birthday == null) {
            return "Please choose your birthday.";
        }
        if (birthday.isAfter(LocalDate.now())) {
            return "Birthday can't be in the future.";
        }
        return null;
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
