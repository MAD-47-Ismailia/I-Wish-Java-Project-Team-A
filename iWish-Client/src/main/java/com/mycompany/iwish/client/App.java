package com.mycompany.iwish.client;

import com.mycompany.iwish.client.auth.AuthController;
import com.mycompany.iwish.client.notifications.GiftRevealController;
import com.mycompany.iwish.client.utils.ClientCacheManager;
import com.mycompany.iwish.client.utils.SocketManager;
import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.net.URL;
import javafx.scene.control.Alert;
import javafx.application.Platform;

public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {

        ClientCacheManager.getInstance().ensureDirectories();

        try {
            SocketManager.getInstance().connect();

        } catch (IOException ex) {

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Connection Error");
            alert.setHeaderText("Unable to connect to the server");
            alert.setContentText(
                    "The server is currently unavailable.\n"
                    + "Please make sure the server is running and try again."
            );

            alert.showAndWait();

            Platform.exit();
            return;
        }

        scene = new Scene(
                loadResource("/com/mycompany/iwish/client/auth/Auth.fxml"),
                1280,
                800
        );

        scene.getStylesheets().add(
                App.class.getResource("/css/style.css").toExternalForm()
        );

        stage.setTitle("i-Wish");
        stage.setScene(scene);
        stage.setMinWidth(820);
        stage.setMinHeight(620);
        stage.setResizable(true);
        stage.show();
    }

    public static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    public static void setRootResource(String resourcePath) throws IOException {
        if ("/com/mycompany/iwish/client/auth/Login.fxml".equals(resourcePath)
                || "/com/mycompany/iwish/client/auth/SignUp.fxml".equals(resourcePath)) {
            URL resource = App.class.getResource("/com/mycompany/iwish/client/auth/Auth.fxml");
            if (resource == null) {
                throw new IOException("FXML resource not found: /com/mycompany/iwish/client/auth/Auth.fxml");
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            AuthController controller = loader.getController();
            if (resourcePath.endsWith("SignUp.fxml")) {
                controller.showSignUp(false);
            }
            scene.setRoot(root);
            return;
        }
        scene.setRoot(loadResource(resourcePath));
    }

    private static Parent loadResource(String resourcePath) throws IOException {
        URL resource = App.class.getResource(resourcePath);
        if (resource == null) {
            throw new IOException("FXML resource not found: " + resourcePath);
        }
        return new FXMLLoader(resource).load();
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(
                App.class.getResource("/dashboard/" + fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        launch();
    }

    @Override
    public void stop() throws Exception {
        GiftRevealController.disposeActivePlayer();
        SocketManager.getInstance().disconnect();
        super.stop();
    }

}