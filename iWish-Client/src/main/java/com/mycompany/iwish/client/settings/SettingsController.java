package com.mycompany.iwish.client.settings;

import com.mycompany.iwish.client.App;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import dashboard.SidebarController;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;

/**
 * The look of the screen lives in Settings.fxml (tabs, panels, styles).
 * This class only handles: dialogs, validation, and the photo/initials switch.
 */
public class SettingsController {

    private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
    private static final String ERROR_BORDER = "-fx-border-color: -iwish-accent;";

    // menu (the panels switch inside the FXML itself)
    @FXML private ToggleGroup menuGroup;
    // profile panel
    @FXML private ImageView avatarImage;
    @FXML private Label initialsLabel;
    @FXML private TextField nameField;
    @FXML private TextArea bioField;
    // account panel
    @FXML private Label emailLabel;
    // edit-profile dialog
    @FXML private StackPane profileOverlay;
    @FXML private Label profileSuccessLabel, photoErrorLabel;
    @FXML private TextField photoField, editNameField;
    @FXML private TextArea editBioField;
    // password dialog
    @FXML private StackPane passwordOverlay;
    @FXML private PasswordField currentPassField, newPassField, confirmPassField;
    @FXML private Label currentPassError, confirmPassError, newPassHint, passwordSuccessLabel;
    @FXML private Button cancelPassButton, updatePassButton;

    @FXML private SidebarController sidebarController;

    // fullName and email come from Session, set after login. bio is not sent by
    // LOGIN/REGISTER yet, so it stays blank until a real profile endpoint exists.
    private String fullName;
    private String bio = "";
    private String email;
    private File savedPhoto;                        // TODO: later this comes from the database
    private File chosenPhoto;                       // picked inside the dialog, not saved yet

    @FXML
    private void initialize() {
        sidebarController.setActive("settings");

        fullName = Session.getFullName();
        email = Session.getEmail();
        bio = Session.getBio() == null ? "" : Session.getBio();

        nameField.setText(fullName);
        bioField.setText(bio);
        emailLabel.setText(email);
        updateAvatar();

        // Don't let a tab be un-selected by clicking it twice
        menuGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
        });

        loadUnreadCount();
    }

    // Fetches the real unread notifications count from the server
    private void loadUnreadCount() {
        try {
            RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();
            String responseJson = requestHandler.sendRequest("GET_UNREAD_COUNT", null);
            JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();

            if (response.get("success").getAsBoolean()) {
                int count = response.getAsJsonObject("data").get("unreadCount").getAsInt();
                sidebarController.setNotificationCount(count);
            }
        } catch (Exception e) {
            e.printStackTrace();
            // Keep the sidebar as it was rather than show a wrong number
        }
    }

    // ---------- Sign out ----------

    @FXML
    private void onSignOut() {
        Alert confirm = new Alert(AlertType.CONFIRMATION);
        confirm.setTitle("Sign out");
        confirm.setHeaderText("Sign out of i-Wish?");
        confirm.setContentText("You'll need to sign in again to see your wishes and notifications.");

        ButtonType signOutButton = new ButtonType("Sign out");
        ButtonType cancelButton = new ButtonType("Cancel", ButtonType.CANCEL.getButtonData());
        confirm.getButtonTypes().setAll(signOutButton, cancelButton);

        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isEmpty() || choice.get() != signOutButton) {
            return; // user cancelled, stay on the settings screen
        }

        // Tell the server to forget this connection's session
        try {
            if (SocketManager.getInstance().isConnected()) {
                SocketManager.getInstance().getRequestHandler().sendRequest("LOGOUT", null);
            }
        } catch (Exception e) {
            // Even if this fails, we still close the connection below and go to the login screen
            e.printStackTrace();
        }

        // Close the connection and clear local session data
        SocketManager.getInstance().disconnect();
        Session.clear();

        try {
            App.setRootResource("/com/mycompany/iwish/client/auth/Login.fxml");
        } catch (Exception e) {
            System.out.println("Login screen not ready yet");
        }
    }

    // ---------- Edit profile dialog ----------
    @FXML
    private void onOpenEditProfile() {
        editNameField.setText(fullName);
        editBioField.setText(bio);
        photoField.clear();
        chosenPhoto = null;
        setShown(photoErrorLabel, false);
        setShown(profileSuccessLabel, false);
        setError(photoField, false);
        setShown(profileOverlay, true);
    }

    @FXML
    private void onCloseProfile() {
        setShown(profileOverlay, false);
    }

    @FXML
    private void onChoosePhoto() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a profile photo");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All files", "*.*"));
        File file = chooser.showOpenDialog(profileOverlay.getScene().getWindow());
        if (file == null) {
            return;
        }
        photoField.setText(file.getName());
        if (isValidPhoto(file)) {
            chosenPhoto = file;
            setShown(photoErrorLabel, false);
            setError(photoField, false);
        } else {
            chosenPhoto = null;   // keep the current photo
            photoErrorLabel.setText("Choose a PNG or JPG up to 5 MB. Your current photo is unchanged.");
            setShown(photoErrorLabel, true);
            setError(photoField, true);
        }
    }

    private boolean isValidPhoto(File f) {
        String n = f.getName().toLowerCase();
        boolean typeOk = n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
        return typeOk && f.length() <= MAX_PHOTO_BYTES;
    }

    
    @FXML
    private void onSaveProfile() {
        String newName = editNameField.getText().trim();
        String newBio = editBioField.getText().trim();

        // Validate the name
        if (newName.isEmpty()) {
            profileSuccessLabel.setText("Please enter your full name.");
            setShown(profileSuccessLabel, true);
            return;
        }

        if (newName.length() > 100) {
            profileSuccessLabel.setText("Name is too long (100 characters max).");
            setShown(profileSuccessLabel, true);
            return;
        }

        // Profile photo upload is not implemented yet.
        if (chosenPhoto != null) {
            photoErrorLabel.setText(
                    "Profile photo saving is not available yet. Your current photo is unchanged."
            );
            setShown(photoErrorLabel, true);
            return;
        }

        try {
            RequestHandler requestHandler =
                    SocketManager.getInstance().getRequestHandler();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("fullName", newName);
            data.put("bio", newBio);

            String responseJson =
                    requestHandler.sendRequest("UPDATE_PROFILE", data);

            JsonObject response =
                    JsonParser.parseString(responseJson).getAsJsonObject();

            if (!response.get("success").getAsBoolean()) {
                profileSuccessLabel.setText(
                        response.get("message").getAsString()
                );
                setShown(profileSuccessLabel, true);
                return;
            }
            // Update local profile data after server confirmation.
            fullName = newName;
            bio = newBio;
            // Update the Session as well.
            Session.setFullName(newName);
            Session.setBio(newBio);
            
            nameField.setText(fullName);
            bioField.setText(bio);
            updateAvatar();

            profileSuccessLabel.setText("Your profile details were saved.");
            setShown(profileSuccessLabel, true);
            setShown(profileOverlay, false);

        } catch (Exception e) {
            e.printStackTrace();

            profileSuccessLabel.setText(
                    "Could not reach the server. Please try again."
            );
            setShown(profileSuccessLabel, true);
        }
    }

    // Photo if there is one, otherwise the initials
    private void updateAvatar() {
        if (savedPhoto != null) {
            Image img = new Image(savedPhoto.toURI().toString());
            double s = Math.min(img.getWidth(), img.getHeight());   // crop to a square
            avatarImage.setImage(img);
            avatarImage.setViewport(new Rectangle2D(
                    (img.getWidth() - s) / 2, (img.getHeight() - s) / 2, s, s));
            setShown(avatarImage, true);
            setShown(initialsLabel, false);
        } else {
            StringBuilder sb = new StringBuilder();
            for (String part : fullName.trim().split("\\s+")) {
                if (!part.isEmpty() && sb.length() < 2) {
                    sb.append(Character.toUpperCase(part.charAt(0)));
                }
            }
            initialsLabel.setText(sb.toString());
            setShown(avatarImage, false);
            setShown(initialsLabel, true);
        }
    }

    // ---------- Password dialog ----------
    @FXML
    private void onOpenPassword() {
        currentPassField.clear();
        newPassField.clear();
        confirmPassField.clear();
        setShown(currentPassError, false);
        setShown(confirmPassError, false);
        setShown(passwordSuccessLabel, false);
        setError(currentPassField, false);
        setError(confirmPassField, false);
        newPassHint.setStyle("");
        cancelPassButton.setText("Cancel");
        updatePassButton.setDisable(false);
        setShown(passwordOverlay, true);
    }

    @FXML
    private void onClosePassword() {
        setShown(passwordOverlay, false);
    }

    @FXML
    private void onSavePassword() {
        setShown(currentPassError, false);
        setShown(confirmPassError, false);
        setShown(passwordSuccessLabel, false);
        setError(currentPassField, false);
        setError(confirmPassField, false);
        newPassHint.setStyle("");

        String currentPassword = currentPassField.getText();
        String newPassword = newPassField.getText();
        String confirmPassword = confirmPassField.getText();

        // Basic client-side checks only. The real "is the current password correct"
        // check happens on the server, against the stored BCrypt hash.
        boolean ok = true;
        if (currentPassword.isEmpty()) {
            currentPassError.setText("Please enter your current password.");
            setShown(currentPassError, true);
            setError(currentPassField, true);
            ok = false;
        }
        if (newPassword.length() < 8) {
            newPassHint.setStyle("-fx-text-fill: -iwish-accent;");
            ok = false;
        }
        if (!newPassword.equals(confirmPassword)) {
            confirmPassError.setText("The passwords don’t match.");
            setShown(confirmPassError, true);
            setError(confirmPassField, true);
            ok = false;
        }
        if (!ok) {
            return;
        }

        updatePassButton.setDisable(true);

        try {
            RequestHandler requestHandler = SocketManager.getInstance().getRequestHandler();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("currentPassword", currentPassword);
            data.put("newPassword", newPassword);

            String responseJson = requestHandler.sendRequest("CHANGE_PASSWORD", data);
            JsonObject response = JsonParser.parseString(responseJson).getAsJsonObject();

            boolean success = response.get("success").getAsBoolean();
            if (!success) {
                // Most likely "Your current password isn't correct." from the server
                currentPassError.setText(response.get("message").getAsString());
                setShown(currentPassError, true);
                setError(currentPassField, true);
                updatePassButton.setDisable(false);
                return;
            }

            // Success: stay open, show the message, clear the fields
            currentPassField.clear();
            newPassField.clear();
            confirmPassField.clear();
            setShown(passwordSuccessLabel, true);
            cancelPassButton.setText("Done");

        } catch (Exception e) {
            e.printStackTrace();
            currentPassError.setText("Could not reach the server. Please try again.");
            setShown(currentPassError, true);
            updatePassButton.setDisable(false);
        }
    }

    // helpers 
    private void setError(Node field, boolean error) {
        field.setStyle(error ? ERROR_BORDER : "");
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}