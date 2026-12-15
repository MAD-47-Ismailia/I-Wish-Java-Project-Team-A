package com.mycompany.iwish.client.auth;

import com.mycompany.iwish.client.App;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import com.google.gson.JsonObject;
import com.mycompany.iwish.client.utils.Session;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.scene.Parent;

public class SignUpController {

    private static final int MAX_NAME_LENGTH = 100;
    private static final LocalDate OLDEST_BIRTHDAY = LocalDate.of(1900, 1, 1);

    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField visiblePasswordField;
    @FXML private TextField visibleConfirmPasswordField;
    @FXML private DatePicker birthdayPicker;
    @FXML private Label errorLabel;
    @FXML private Button createAccountButton;

    private Runnable onGoToLogin;

    @FXML
    private void initialize() {
        // Keep each hidden/visible pair in sync so toggling never loses what was typed.
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        visibleConfirmPasswordField.textProperty().bindBidirectional(confirmPasswordField.textProperty());

        // Only dates from 1900 up to yesterday can be picked.
        birthdayPicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || !date.isBefore(LocalDate.now()) || date.isBefore(OLDEST_BIRTHDAY));
            }
        });
    }

    public void setOnGoToLogin(Runnable onGoToLogin) {
        this.onGoToLogin = onGoToLogin;
    }

    public void setDefaultButtonActive(boolean active) {
        createAccountButton.setDefaultButton(active);
    }

    public void clearError() {
        hideError();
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
        if (!readTypedBirthday()) {
            showError("Please enter a valid date, or pick it from the calendar.");
            return;
        }
        String error = validate();
        if (error != null) {
            showError(error);
            return;
        }
        hideError();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fullName", fullNameField.getText().trim());
        data.put("email", emailField.getText().trim());
        data.put("password", passwordField.getText());
        data.put("birthdate", birthdayPicker.getValue().toString()); // yyyy-MM-dd, matches RequestRouter

        // Block the whole page while waiting, so nothing is clicked twice.
        Parent page = createAccountButton.getScene().getRoot();
        page.setDisable(true);

        AuthRequest.send("REGISTER", data, userData -> {
            page.setDisable(false);
            openHome(userData);
        }, message -> {
            page.setDisable(false);
            showError(message);
        });
    }

    /** Copies a date typed by hand into the picker. Returns false if it isn't a date. */
    private boolean readTypedBirthday() {
        String typed = birthdayPicker.getEditor().getText();
        if (typed == null || typed.trim().isEmpty()) {
            birthdayPicker.setValue(null);
            return true;
        }
        try {
            birthdayPicker.setValue(birthdayPicker.getConverter().fromString(typed.trim()));
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private void openHome(JsonObject userData) {
        try {
            Session.set(
                    userData.get("userId").getAsInt(),
                    userData.get("fullName").getAsString(),
                    userData.get("email").getAsString(),
                    AuthRequest.text(userData, "bio", ""),
                    AuthRequest.text(userData, "profilePicture", null));
            App.setRoot("home");
        } catch (Exception e) {
            showError("Your account was created, but the home page could not be opened.");
            e.printStackTrace();
        }
    }

    @FXML
    private void onGoToLogin() {
        if (onGoToLogin != null) {
            onGoToLogin.run();
            return;
        }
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
        if (name.length() > MAX_NAME_LENGTH) {
            return "Your name can't be longer than " + MAX_NAME_LENGTH + " characters.";
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "Please enter a valid email address.";
        }
        if (password.length() < 8 || password.length() > 72) {
            return "Password must be 8 to 72 characters.";
        }
        if (password.trim().isEmpty()) {
            return "Password can't be only spaces.";
        }
        // Password hashing such as BCrypt only reads the first 72 bytes (Arabic letters take 2).
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "Password is too long. Please use a shorter one.";
        }
        if (!password.equals(confirm)) {
            return "Passwords don't match.";
        }
        if (birthday == null) {
            return "Please choose your birthday.";
        }
        if (!birthday.isBefore(LocalDate.now())) {
            return "Birthday must be before today.";
        }
        if (birthday.isBefore(OLDEST_BIRTHDAY)) {
            return "Please check the year of your birthday.";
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