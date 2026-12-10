module com.mycompany.iwish {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires com.google.gson;
    requires mysql.connector.j;
    requires jbcrypt;

    opens com.mycompany.iwish to javafx.fxml;
    exports com.mycompany.iwish;
}