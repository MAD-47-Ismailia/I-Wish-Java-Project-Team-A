/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dashboard;



import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;


public class AddFriendDialogController {

    private static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    private static final String ERROR_BORDER = "-fx-border-color: -iwish-accent;";

    @FXML private StackPane root;
    @FXML private TextField emailField;
    @FXML private Label errorLabel;

    private Consumer<String> onSend;

   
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
