package com.mycompany.iwish.client.settings;

import com.mycompany.iwish.client.App;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import dashboard.SidebarController;
import java.io.File;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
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
    private String currentPassword;   // only used locally by the dialog below; the server checks the real one
    private File savedPhoto;                        // TODO: later this comes from the database
    private File chosenPhoto;                       // picked inside the dialog, not saved yet

    @FXML
    private void initialize() {
        sidebarController.setActive("settings");

        fullName = Session.getFullName();
        email = Session.getEmail();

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

    @FXML
    private void onSignOut() {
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
        if (newName.isEmpty()) {
            return;   // TODO: show a "name is required" message
        }
        fullName = newName;
        bio = editBioField.getText().trim();
        if (chosenPhoto != null) {
            savedPhoto = chosenPhoto;   // TODO (next week): upload to the server/database
        }
        // TODO (next week): send name + bio (+ photo) to the server
        nameField.setText(fullName);
        bioField.setText(bio);
        updateAvatar();

        if (photoErrorLabel.isVisible()) {
            // Photo was rejected: stay open to show both messages (Figma screen 2)
            setShown(profileSuccessLabel, true);
        } else {
            setShown(profileOverlay, false);   // everything fine: close the dialog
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
        boolean ok = true;
        setShown(currentPassError, false);
        setShown(confirmPassError, false);
        setShown(passwordSuccessLabel, false);
        setError(currentPassField, false);
        setError(confirmPassField, false);

        // TODO (next week): the server verifies the current password
        if (!currentPassField.getText().equals(currentPassword)) {
            currentPassError.setText("That current password isn’t correct.");
            setShown(currentPassError, true);
            setError(currentPassField, true);
            ok = false;
        }
        if (newPassField.getText().length() < 8) {
            newPassHint.setStyle("-fx-text-fill: -iwish-accent;");
            ok = false;
        } else {
            newPassHint.setStyle("");
        }
        if (!newPassField.getText().equals(confirmPassField.getText())) {
            confirmPassError.setText("The passwords don’t match.");
            setShown(confirmPassError, true);
            setError(confirmPassField, true);
            ok = false;
        }
        if (!ok) {
            return;
        }

        currentPassword = newPassField.getText();   // TODO (next week): send to the server

        // Success: stay open, show the message, clear the fields
        currentPassField.clear();
        newPassField.clear();
        confirmPassField.clear();
        setShown(passwordSuccessLabel, true);
        cancelPassButton.setText("Done");
        updatePassButton.setDisable(true);
    }

    // ---------- helpers ----------
    private void setError(Node field, boolean error) {
        field.setStyle(error ? ERROR_BORDER : "");
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}