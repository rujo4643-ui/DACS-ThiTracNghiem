module com.myproject {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens com.myproject to javafx.fxml;
    exports com.myproject;
}
