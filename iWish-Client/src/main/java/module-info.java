module com.mycompany.iwish.client {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires java.base;
    requires java.logging;
    requires com.google.gson;

    opens com.mycompany.iwish.client to javafx.fxml;
    opens com.mycompany.iwish.client.auth to javafx.fxml;
    opens com.mycompany.iwish.client.wishlist to javafx.fxml;
    opens dashboard to javafx.fxml;
    opens com.mycompany.iwish.client.settings to javafx.fxml;
    opens com.mycompany.iwish.client.notifications to javafx.fxml;
    opens css;
    opens com.mycompany.iwish.client.chat to javafx.fxml, com.google.gson;
    exports com.mycompany.iwish.client;
}
