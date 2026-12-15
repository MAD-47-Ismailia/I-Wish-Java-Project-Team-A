module com.mycompany.iwish {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires com.google.gson;
    requires mysql.connector.j;
    requires jbcrypt;

    opens com.mycompany.iwish to javafx.fxml;
    opens com.mycompany.iwish.database.wishlist to com.google.gson;
    opens com.mycompany.iwish.database.contributions to com.google.gson;
    opens com.mycompany.iwish.database.item to com.google.gson;
    opens com.mycompany.iwish.database.chat to com.google.gson;
    exports com.mycompany.iwish;
}