module com.mycompany.iwish.client {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.mycompany.iwish.client to javafx.fxml;
    opens com.mycompany.iwish.client.auth to javafx.fxml;
    opens css;
    exports com.mycompany.iwish.client;
}
