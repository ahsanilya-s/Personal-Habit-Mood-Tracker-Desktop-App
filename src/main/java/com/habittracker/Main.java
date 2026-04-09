package com.habittracker;

import com.habittracker.dao.DatabaseManager;
import com.habittracker.ui.MainDashboard;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        // Initialize DB (SQLite - zero config for user)
        DatabaseManager.getInstance().initializeDatabase();
        
        MainDashboard dashboard = new MainDashboard(primaryStage);
        dashboard.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
