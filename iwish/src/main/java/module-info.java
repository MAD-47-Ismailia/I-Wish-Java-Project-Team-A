module com.mycompany.iwish {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    
    opens com.mycompany.iwish to javafx.fxml;
    exports com.mycompany.iwish;
    requires com.google.gson;
    
}
