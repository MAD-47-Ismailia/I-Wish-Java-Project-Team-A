package com.mycompany.iwish.client.auth;

import com.mycompany.iwish.client.App;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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

public class LoginController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private Button togglePasswordButton;
    @FXML private CheckBox rememberMeCheck;
    @FXML private Label errorLabel;
    @FXML private Button signInButton;

    @FXML
    private void initialize() {
        // Keep both password fields in sync so toggling never loses what was typed.
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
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

    String email = emailField.getText().trim();
    String password = passwordField.getText();

    signInButton.setDisable(true);

    try {
        SocketManager.getInstance().connect();
        RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", email);
        data.put("password", password);

        String responseJson = requestHandler.sendRequest("LOGIN", data);
        JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();

        boolean success = response.get("success").getAsBoolean();
        if (!success) {
            showError(response.get("message").getAsString());
            return;
        }

        // Save the logged-in user's data for the UI. The server keeps its own
        // session on this connection, so no userId is sent on later requests.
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
        signInButton.setDisable(false);
    }
}

    /** Navigate to the Sign Up screen. */
    @FXML
    private void onGoToSignUp() {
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
