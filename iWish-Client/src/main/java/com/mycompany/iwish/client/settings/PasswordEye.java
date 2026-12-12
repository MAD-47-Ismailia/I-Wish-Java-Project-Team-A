/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.settings;

/**
 *
 * @author ghadaabdelrahman
 */

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.shape.SVGPath;

/** Eye button that shows or hides a password. Set up entirely from the FXML. */
public class PasswordEye extends Button {

    private static final String ICON = "M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 "
            + "1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0 M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0";

    private PasswordField secretField;
    private TextField plainField;
    private Node overlay;

    public PasswordEye() {
        SVGPath icon = new SVGPath();
        icon.setContent(ICON);
        icon.setScaleX(0.8);
        icon.setScaleY(0.8);
        icon.setStyle("-fx-fill: transparent; -fx-stroke: #7e6f96; -fx-stroke-width: 1.6;"
                + "-fx-stroke-line-cap: round; -fx-stroke-line-join: round;");
        setGraphic(icon);
        setFocusTraversable(false);
        setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 8px 12px;");
        setOnAction(e -> show(!plainField.isVisible(), true));
    }

    public PasswordField getSecretField() {
        return secretField;
    }

    public void setSecretField(PasswordField field) {
        secretField = field;
        bind();
    }

    public TextField getPlainField() {
        return plainField;
    }

    public void setPlainField(TextField field) {
        plainField = field;
        bind();
    }

    public Node getOverlay() {
        return overlay;
    }

    /** When this dialog closes, the password is hidden again. */
    public void setOverlay(Node node) {
        overlay = node;
        node.visibleProperty().addListener((obs, wasVisible, visible) -> {
            if (!visible) {
                show(false, false);
            }
        });
    }

    private void bind() {
        if (secretField != null && plainField != null) {
            // Both fields always hold the same text, so the controller only needs the PasswordField.
            plainField.textProperty().bindBidirectional(secretField.textProperty());
        }
    }

    private void show(boolean plain, boolean focus) {
        plainField.setVisible(plain);
        plainField.setManaged(plain);
        secretField.setVisible(!plain);
        secretField.setManaged(!plain);
        if (focus) {
            TextField active = plain ? plainField : secretField;
            active.requestFocus();
            active.positionCaret(active.getText().length());
        }
    }
}
