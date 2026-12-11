
package com.mycompany.iwish.client.settings;

import com.mycompany.iwish.client.App;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mycompany.iwish.client.utils.RequestHandler;
import com.mycompany.iwish.client.utils.Session;
import com.mycompany.iwish.client.utils.SocketManager;
import dashboard.SidebarController;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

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
 * Handles settings dialogs, validation, and profile photo upload/download.
 */
public class SettingsController {

    private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
    private static final String ERROR_BORDER = "-fx-border-color: -iwish-accent;";

    // Menu
    @FXML private ToggleGroup menuGroup;

    // Profile panel
    @FXML private ImageView avatarImage;
    @FXML private Label initialsLabel;
    @FXML private TextField nameField;
    @FXML private TextArea bioField;

    // Account panel
    @FXML private Label emailLabel;

    // Edit-profile dialog
    @FXML private StackPane profileOverlay;
    @FXML private Label profileSuccessLabel, photoErrorLabel;
    @FXML private TextField photoField, editNameField;
    @FXML private TextArea editBioField;

    // Password dialog
    @FXML private StackPane passwordOverlay;
    @FXML private PasswordField currentPassField, newPassField, confirmPassField;
    @FXML private Label currentPassError, confirmPassError, newPassHint, passwordSuccessLabel;
    @FXML private Button cancelPassButton, updatePassButton;

    @FXML private StackPane signOutOverlay;

    @FXML private SidebarController sidebarController;

    // Profile data
    private String fullName;
    private String bio = "";
    private String email;
    private String profilePicturePath;
    private File chosenPhoto;

    @FXML
    private void initialize() {
        sidebarController.setActive("settings");

        fullName = Session.getFullName();
        email = Session.getEmail();
        bio = Session.getBio() == null ? "" : Session.getBio();
        profilePicturePath = Session.getProfilePicture();

        nameField.setText(fullName);
        bioField.setText(bio);
        emailLabel.setText(email);

        updateAvatar();

        // Don't let a tab be un-selected by clicking it twice.
        menuGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
        });

        loadUnreadCount();
    }

    // Fetches the real unread notifications count from the server.
    private void loadUnreadCount() {
        try {
            RequestHandler requestHandler =
                    SocketManager.getInstance().getRequestHandler();

            String responseJson =
                    requestHandler.sendRequest("GET_UNREAD_COUNT", null);

            JsonObject response =
                    JsonParser.parseString(responseJson).getAsJsonObject();

            if (response.get("success").getAsBoolean()) {
                int count = response.getAsJsonObject("data")
                        .get("unreadCount").getAsInt();

                sidebarController.setNotificationCount(count);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ---------- Sign out ----------

    @FXML
    private void onSignOut() {
        setShown(signOutOverlay, true);
    }

    @FXML
    private void onCloseSignOut() {
        setShown(signOutOverlay, false);
    }

    @FXML
    private void onConfirmSignOut() {
        setShown(signOutOverlay, false);

        try {
            if (SocketManager.getInstance().isConnected()) {
                SocketManager.getInstance()
                        .getRequestHandler()
                        .sendRequest("LOGOUT", null);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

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

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Images", "*.png", "*.jpg", "*.jpeg"
                )
        );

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
            chosenPhoto = null;

            photoErrorLabel.setText(
                    "Choose a PNG or JPG up to 5 MB. Your current photo is unchanged."
            );

            setShown(photoErrorLabel, true);
            setError(photoField, true);
        }
    }

    private boolean isValidPhoto(File file) {
        String name = file.getName().toLowerCase();

        boolean typeOk = name.endsWith(".png")
                || name.endsWith(".jpg")
                || name.endsWith(".jpeg");

        return typeOk && file.length() > 0
                && file.length() <= MAX_PHOTO_BYTES;
    }

    @FXML
    private void onSaveProfile() {
        String newName = editNameField.getText().trim();
        String newBio = editBioField.getText().trim();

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

        try {
            RequestHandler requestHandler =
                    SocketManager.getInstance().getRequestHandler();

            String uploadedPicturePath = null;

            // Upload the selected picture first.
            if (chosenPhoto != null) {
                JsonObject uploadMetadata = new JsonObject();
                uploadMetadata.addProperty("category", "PROFILE_PICTURE");
                uploadMetadata.addProperty(
                        "originalFilename",
                        chosenPhoto.getName()
                );

                String uploadResponseJson = requestHandler.uploadFile(
                        uploadMetadata.toString(),
                        chosenPhoto.toPath()
                );

                JsonObject uploadResponse =
                        JsonParser.parseString(uploadResponseJson).getAsJsonObject();

                if (!uploadResponse.get("success").getAsBoolean()) {
                    photoErrorLabel.setText(
                            uploadResponse.get("message").getAsString()
                    );
                    setShown(photoErrorLabel, true);
                    return;
                }

                uploadedPicturePath =
                        uploadResponse.get("path").getAsString();
            }

            // Update profile details and send the uploaded picture path if available.
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("fullName", newName);
            data.put("bio", newBio);

            if (uploadedPicturePath != null) {
                data.put("profilePicture", uploadedPicturePath);
            }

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

            if (uploadedPicturePath != null) {
                profilePicturePath = uploadedPicturePath;
                Session.setProfilePicture(uploadedPicturePath);
            }

            Session.setFullName(newName);
            Session.setBio(newBio);

            nameField.setText(fullName);
            bioField.setText(bio);

            // Load the saved picture from the server.
            updateAvatar();

            profileSuccessLabel.setText("Your profile details were saved.");
            setShown(profileSuccessLabel, true);
            setShown(profileOverlay, false);

            chosenPhoto = null;

        } catch (Exception e) {
            e.printStackTrace();

            profileSuccessLabel.setText(
                    "Could not reach the server. Please try again."
            );
            setShown(profileSuccessLabel, true);
        }
    }

    // ---------- Profile picture ----------

    private void updateAvatar() {
        if (profilePicturePath != null && !profilePicturePath.trim().isEmpty()) {
            try {
                RequestHandler requestHandler =
                        SocketManager.getInstance().getRequestHandler();

                JsonObject downloadMetadata = new JsonObject();
                downloadMetadata.addProperty("path", profilePicturePath);

                ByteArrayOutputStream outputStream =
                        new ByteArrayOutputStream();

                var downloadFrame = requestHandler.downloadFile(
                        downloadMetadata.toString(),
                        outputStream
                );

                JsonObject downloadResponse =
                        JsonParser.parseString(
                                downloadFrame.getMetadataJson()
                        ).getAsJsonObject();

                if (downloadResponse.get("success").getAsBoolean()
                        && outputStream.size() > 0) {

                    Image image = new Image(
                            new ByteArrayInputStream(outputStream.toByteArray())
                    );

                    if (!image.isError()) {
                        showAvatarImage(image);
                        return;
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        showInitials();
    }

    private void showAvatarImage(Image image) {
        double size = Math.min(image.getWidth(), image.getHeight());

        avatarImage.setImage(image);

        avatarImage.setViewport(new Rectangle2D(
                (image.getWidth() - size) / 2,
                (image.getHeight() - size) / 2,
                size,
                size
        ));

        setShown(avatarImage, true);
        setShown(initialsLabel, false);
    }

    private void showInitials() {
        StringBuilder initials = new StringBuilder();

        if (fullName != null && !fullName.trim().isEmpty()) {
            for (String part : fullName.trim().split("\\s+")) {
                if (!part.isEmpty() && initials.length() < 2) {
                    initials.append(
                            Character.toUpperCase(part.charAt(0))
                    );
                }
            }
        }

        initialsLabel.setText(initials.toString());

        setShown(avatarImage, false);
        setShown(initialsLabel, true);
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
            RequestHandler requestHandler =
                    SocketManager.getInstance().getRequestHandler();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("currentPassword", currentPassword);
            data.put("newPassword", newPassword);

            String responseJson =
                    requestHandler.sendRequest("CHANGE_PASSWORD", data);

            JsonObject response =
                    JsonParser.parseString(responseJson).getAsJsonObject();

            boolean success = response.get("success").getAsBoolean();

            if (!success) {
                currentPassError.setText(
                        response.get("message").getAsString()
                );

                setShown(currentPassError, true);
                setError(currentPassField, true);
                updatePassButton.setDisable(false);
                return;
            }

            currentPassField.clear();
            newPassField.clear();
            confirmPassField.clear();

            setShown(passwordSuccessLabel, true);
            cancelPassButton.setText("Done");

        } catch (Exception e) {
            e.printStackTrace();

            currentPassError.setText(
                    "Could not reach the server. Please try again."
            );

            setShown(currentPassError, true);
            updatePassButton.setDisable(false);
        }
    }

    // ---------- Helpers ----------

    private void setError(Node field, boolean error) {
        field.setStyle(error ? ERROR_BORDER : "");
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
