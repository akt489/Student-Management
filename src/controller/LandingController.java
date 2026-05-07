package com.sms.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import java.io.IOException;

public class LandingController {

    @FXML
    private void handleStudentClick(MouseEvent event) {
        navigateToLogin(event, "STUDENT");
    }

    @FXML
    private void handleTeacherClick(MouseEvent event) {
        navigateToLogin(event, "TEACHER");
    }

    @FXML
    private void handleRegistrarClick(MouseEvent event) {
        navigateToLogin(event, "REGISTRAR");
    }

    @FXML
    private void handleExit() {
        // Exit the JavaFX application
        javafx.application.Platform.exit();
    }

    private void navigateToLogin(MouseEvent event, String role) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            Parent root = loader.load();

            // Pass role to LoginController
            LoginController loginController = loader.getController();
            loginController.setRole(role);

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

            stage.setScene(scene);
            // stage.setFullScreen(true); // Removed forced full screen

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
