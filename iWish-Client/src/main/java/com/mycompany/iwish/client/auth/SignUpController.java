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
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import java.util.LinkedHashMap;
import java.util.Map;

public class SignUpController {

    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField visiblePasswordField;
    @FXML private TextField visibleConfirmPasswordField;
    @FXML private DatePicker birthdayPicker;
    @FXML private Label errorLabel;
    @FXML private Button createAccountButton;

    @FXML
    private void initialize() {
        // Keep each hidden/visible pair in sync so toggling never loses what was typed.
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        visibleConfirmPasswordField.textProperty().bindBidirectional(confirmPasswordField.textProperty());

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
    private void onTogglePassword() {
        toggle(passwordField, visiblePasswordField);
    }

    @FXML
    private void onToggleConfirmPassword() {
        toggle(confirmPasswordField, visibleConfirmPasswordField);
    }

    /** Swaps between the dotted field and the plain text field. */
    private void toggle(PasswordField hidden, TextField visible) {
        boolean show = !visible.isVisible();

        visible.setVisible(show);
        visible.setManaged(show);
        hidden.setVisible(!show);
        hidden.setManaged(!show);

        // Put the cursor back in whichever field is now showing.
        TextField active = show ? visible : hidden;
        active.requestFocus();
        active.positionCaret(active.getText().length());
    }

    @FXML
private void onCreateAccount() {
    String error = validate();
    if (error != null) {
        showError(error);
        return;
    }
    hideError();

    String fullName = fullNameField.getText().trim();
    String email = emailField.getText().trim();
    String password = passwordField.getText();
    LocalDate birthday = birthdayPicker.getValue();

    createAccountButton.setDisable(true);

    try {
        SocketManager.getInstance().connect();
        RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fullName", fullName);
        data.put("email", email);
        data.put("password", password);
        data.put("birthdate", birthday.toString()); // yyyy-MM-dd, matches RequestRouter

        String responseJson = requestHandler.sendRequest("REGISTER", data);
        JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();

        boolean success = response.get("success").getAsBoolean();
        if (!success) {
            showError(response.get("message").getAsString());
            return;
        }

        JsonObject userData = response.getAsJsonObject("data");
        String bio = userData.has("bio") && !userData.get("bio").isJsonNull()
                ? userData.get("bio").getAsString() : null;
        String profilePicture = userData.has("profilePicture") && !userData.get("profilePicture").isJsonNull()
                ? userData.get("profilePicture").getAsString() : null;
        Session.set(
                userData.get("userId").getAsInt(),
                userData.get("fullName").getAsString(),
                userData.get("email").getAsString(),
                bio,
                profilePicture);

        App.setRoot("home");

    } catch (Exception e) {
        showError("Could not connect to the server. Please try again.");
        e.printStackTrace();
    } finally {
        createAccountButton.setDisable(false);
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