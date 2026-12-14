/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.utils;

/**
 *
 * @author ghadaabdelrahman
 */

import com.mycompany.iwish.client.App;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.application.Platform;


/**
 * One popup, shared by every screen in the app, shown whenever a request to
 * the server fails because the connection was lost (server stopped, network
 * dropped, etc). Replaces each feature's own "connection error" alert so the
 * message and the action are the same everywhere.
 */
public final class ConnectionAlert {

    private static volatile boolean showing;

    private ConnectionAlert() {
    }

    /**
     * Shows the shared "connection lost" popup. Safe to call from any
     * controller's catch block. Does nothing if the popup is already open
     * (so a page with several failed requests at once does not stack several
     * copies of it).
     *
     * @param onSignOut runs after the person presses "Sign out" (clear the
     *                  session and return to the login screen).
     */
    public static void show(Runnable onSignOut) {
        if (showing) {
            return;
        }
        showing = true;

        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);
        Window.getWindows().stream()
                .filter(Window::isFocused)
                .findFirst()
                .ifPresent(stage::initOwner);

        Label icon = new Label("!");
        icon.setMinSize(52, 52);
        icon.setAlignment(Pos.CENTER);
        icon.setStyle("-fx-background-color: #FFEEF0; -fx-background-radius: 999px; "
                + "-fx-text-fill: #FF8F9C; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label heading = new Label("Connection lost");
        heading.setStyle("-fx-font-family: 'DM Serif Display', 'Georgia', serif; "
                + "-fx-font-size: 22px; -fx-text-fill: #3C2F52;");

        Label body = new Label(
                "We couldn't reach the server. Please sign out and sign in again to connect.");
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 12px; -fx-text-fill: #7E6F96; -fx-text-alignment: center;");

        Button signOut = new Button("Sign out to connect again");
        signOut.setDefaultButton(true);
        signOut.setStyle("-fx-background-color: #FF8F9C; -fx-background-radius: 999px; -fx-text-fill: white; "
                + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 10 24 10 24; -fx-cursor: hand;");
        signOut.setOnAction(e -> {
            stage.close();
            showing = false;
            if (onSignOut != null) {
                onSignOut.run();
            }
        });

        VBox card = new VBox(12, icon, heading, body, signOut);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(360);
        card.setStyle("-fx-background-color: #FFFDFA; -fx-background-radius: 24px; "
                + "-fx-border-color: #F0E9FB; -fx-border-radius: 24px; -fx-padding: 28; "
                + "-fx-effect: dropshadow(gaussian, rgba(60,47,82,0.25), 24, 0, 0, 6);");

        StackPane root = new StackPane(card);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: transparent;");

        Scene scene = new Scene(root, Color.TRANSPARENT);
        stage.setScene(scene);

        stage.setOnHidden(e -> showing = false);
        stage.showAndWait();
    }


    /**
     * Shows an informational popup using the same custom design as the
     * connection-lost dialog.
     */
    public static void showMessage(String headingText, String bodyText, String buttonText) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showMessage(headingText, bodyText, buttonText));
            return;
        }
        if (showing) {
            return;
        }
        showing = true;

        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);
        Window.getWindows().stream()
                .filter(Window::isFocused)
                .findFirst()
                .ifPresent(stage::initOwner);

        Label icon = new Label("!");
        icon.setMinSize(52, 52);
        icon.setAlignment(Pos.CENTER);
        icon.setStyle("-fx-background-color: #FFEEF0; -fx-background-radius: 999px; "
                + "-fx-text-fill: #FF8F9C; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label heading = new Label(headingText == null ? "Notice" : headingText);
        heading.setWrapText(true);
        heading.setStyle("-fx-font-family: 'DM Serif Display', 'Georgia', serif; "
                + "-fx-font-size: 22px; -fx-text-fill: #3C2F52;");

        Label body = new Label(bodyText == null ? "" : bodyText);
        body.setWrapText(true);
        body.setMaxWidth(300);
        body.setStyle("-fx-font-size: 12px; -fx-text-fill: #7E6F96; -fx-text-alignment: center;");

        Button closeButton = new Button(buttonText == null || buttonText.isBlank() ? "Got it" : buttonText);
        closeButton.setDefaultButton(true);
        closeButton.setStyle("-fx-background-color: #FF8F9C; -fx-background-radius: 999px; "
                + "-fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; "
                + "-fx-padding: 10 24 10 24; -fx-cursor: hand;");
        closeButton.setOnAction(e -> stage.close());

        VBox card = new VBox(12, icon, heading, body, closeButton);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(360);
        card.setMaxWidth(360);
        card.setStyle("-fx-background-color: #FFFDFA; -fx-background-radius: 24px; "
                + "-fx-border-color: #F0E9FB; -fx-border-radius: 24px; -fx-padding: 28; "
                + "-fx-effect: dropshadow(gaussian, rgba(60,47,82,0.25), 24, 0, 0, 6);");

        StackPane root = new StackPane(card);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: transparent;");

        stage.setScene(new Scene(root, Color.TRANSPARENT));
        stage.setOnHidden(e -> showing = false);
        stage.showAndWait();
    }

    /**
     * The shared sign-out action: closes the socket, clears the session, and
     * sends the person back to the login screen. Controllers pass this as
     * the Runnable to {@link #show(Runnable)} unless they need something
     * extra.
     */
    
public static void signOutAndReturnToLogin() {

    System.out.println("Sign out clicked");

    try {
        SocketManager.getInstance().disconnect();
        System.out.println("Socket disconnected");
    } catch (Exception e) {
        e.printStackTrace();
    }

    Session.clear();
    System.out.println("Session cleared");

    Platform.runLater(() -> {
        try {
            App.setRootResource(
                "/com/mycompany/iwish/client/auth/Login.fxml"
            );
            System.out.println("Returned to Login successfully");

        } catch (Exception e) {
            System.err.println("Failed to return to Login");
            e.printStackTrace();
        }
    });
}

}