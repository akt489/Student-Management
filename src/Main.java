package com.sms;

import com.sms.dao.DatabaseConnection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Main Application Class
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Initialize database
            DatabaseConnection.getInstance();

            // Load landing screen
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/landing.fxml"));
            Parent root = loader.load();

            // Create scene
            Scene scene = new Scene(root, 1280, 800);

            // Add stylesheet
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

            // Configure stage
            primaryStage.setTitle("Student Management System");
            primaryStage.setScene(scene);

            // Center on screen
            primaryStage.centerOnScreen();

            primaryStage.show();

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error loading application: " + e.getMessage());
        }
    }

    @Override
    public void stop() {
        // Close database connection on application exit
        DatabaseConnection.getInstance().closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
