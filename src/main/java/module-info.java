module com.habittracker {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.sql;
    requires org.xerial.sqlitejdbc;

    opens com.habittracker to javafx.fxml;
    opens com.habittracker.ui to javafx.fxml;
    opens com.habittracker.model to javafx.base;

    exports com.habittracker;
    exports com.habittracker.ui;
    exports com.habittracker.model;
    exports com.habittracker.dao;
}
