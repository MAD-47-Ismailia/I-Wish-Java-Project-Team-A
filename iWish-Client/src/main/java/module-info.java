module com.mycompany.iwish.client {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.mycompany.iwish.client to javafx.fxml;
    exports com.mycompany.iwish.client;
}
