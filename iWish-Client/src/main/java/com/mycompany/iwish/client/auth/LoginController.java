package com.mycompany.iwish.client.auth;

import com.mycompany.iwish.client.App;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import com.google.gson.JsonObject;
import com.mycompany.iwish.client.utils.Session;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.scene.Parent;

public class LoginController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private Button togglePasswordButton;
    @FXML private Label errorLabel;
    @FXML private Button signInButton;

    private Runnable onGoToSignUp;

    @FXML
    private void initialize() {
        // Keep both password fields in sync so toggling never loses what was typed.
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        hideError();
    }

    public void setOnGoToSignUp(Runnable onGoToSignUp) {
        this.onGoToSignUp = onGoToSignUp;
    }

    public void setDefaultButtonActive(boolean active) {
        signInButton.setDefaultButton(active);
    }

    public void clearError() {
        hideError();
    }

    @FXML
    private void onTogglePassword() {
        boolean show = !visiblePasswordField.isVisible();

        visiblePasswordField.setVisible(show);
        visiblePasswordField.setManaged(show);
        passwordField.setVisible(!show);
        passwordField.setManaged(!show);

        // Put the cursor back in whichever field is now showing.
        TextField active = show ? visiblePasswordField : passwordField;
        active.requestFocus();
        active.positionCaret(active.getText().length());
    }

    @FXML
    private void onSignIn() {
        String error = validate();
        if (error != null) {
            showError(error);
            return;
        }
        hideError();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", emailField.getText().trim());
        data.put("password", passwordField.getText());

        // Block the whole page while waiting, so nothing is clicked twice.
        Parent page = signInButton.getScene().getRoot();
        page.setDisable(true);

        AuthRequest.send("LOGIN", data, userData -> {
            page.setDisable(false);
            openHome(userData);
        }, message -> {
            page.setDisable(false);
            showError(message);
        });
    }

    private void openHome(JsonObject userData) {
        try {
            // Save the logged-in user's data for the UI. The server keeps its own
            // session on this connection, so no userId is sent on later requests.
            Session.set(
                    userData.get("userId").getAsInt(),
                    userData.get("fullName").getAsString(),
                    userData.get("email").getAsString(),
                    AuthRequest.text(userData, "bio", ""),
                    AuthRequest.text(userData, "profilePicture", null)
            );
            App.setRoot("home");
        } catch (Exception e) {
            showError("You are signed in, but the home page could not be opened.");
            e.printStackTrace();
        }
    }

    /** Navigate to the Sign Up screen. */
    @FXML
    private void onGoToSignUp() {
        if (onGoToSignUp != null) {
            onGoToSignUp.run();
            return;
        }
        try {
            App.setRootResource("/com/mycompany/iwish/client/auth/SignUp.fxml");
        } catch (IOException e) {
            showError("Could not open the sign-up screen.");
            e.printStackTrace();
        }
    }

    /** Returns an error message, or null if everything is valid. */
    private String validate() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "Please enter a valid email address.";
        }
        if (password.isEmpty()) {
            return "Please enter your password.";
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