/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dashboard;



import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

/**
 * Controller of AddFriendDialog.fxml.
 * The parent screen (FriendsController) calls show(); this class handles
 * validation and closing. When the email is valid it calls the handler
 * given in setOnSend(...).
 */
public class AddFriendDialogController {

    private static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    private static final String ERROR_BORDER = "-fx-border-color: -iwish-accent;";

    @FXML private StackPane root;
    @FXML private TextField emailField;
    @FXML private Label errorLabel;

    private Consumer<String> onSend;

    /** What to do with the email once it is valid (e.g. send it to the server). */
    public void setOnSend(Consumer<String> handler) {
        this.onSend = handler;
    }

    public void show() {
        emailField.clear();
        emailField.setStyle("");
        setShown(errorLabel, false);
        setShown(root, true);
        emailField.requestFocus();
    }

    public void hide() {
        setShown(root, false);
    }

    @FXML
    private void onCancel() {
        hide();
    }

    @FXML
    private void onSendRequest() {
        String email = emailField.getText().trim();
        if (!email.matches(EMAIL_REGEX)) {
            errorLabel.setText("Please enter a valid email address.");
            setShown(errorLabel, true);
            emailField.setStyle(ERROR_BORDER);
            return;
        }
        // TODO (next week): send the friend request to the server
        if (onSend != null) {
            onSend.accept(email);
        }
        hide();
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
