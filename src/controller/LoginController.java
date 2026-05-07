package com.sms.controller;

import com.sms.dao.UserDAO;
import com.sms.model.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField loginUsernameField;
    @FXML
    private PasswordField loginPasswordField;
    @FXML
    private Label loginErrorLabel;

    private UserDAO userDAO;
    private String preSelectedRole;

    @FXML
    public void initialize() {
        userDAO = new UserDAO();
    }

    public void setRole(String role) {
        this.preSelectedRole = role;
    }

    @FXML
    private void handleBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/landing.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) loginUsernameField.getScene().getWindow();
            Scene scene = new Scene(root); // Use preferred size or existing
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
            stage.setScene(scene);
            // stage.setFullScreen(true); // Removed forced full screen
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLogin() {
        String username = loginUsernameField.getText().trim();
        String password = loginPasswordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            loginErrorLabel.setText("Please enter username and password.");
            return;
        }

        try {
            User user = userDAO.authenticate(username, password);
            if (user != null) {
                // Verify if the user's role matches the pre-selected role (if any)
                if (preSelectedRole != null && !user.getRole().equalsIgnoreCase(preSelectedRole)) {
                    loginErrorLabel.setText("Access denied. You are trying to login as " + preSelectedRole
                            + " but your account is " + user.getRole());
                    return;
                }
                loadDashboard(user);
            } else {
                loginErrorLabel.setText("Invalid username or password.");
            }
        } catch (SQLException e) {
            loginErrorLabel.setText("Database error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadDashboard(User user) {
        try {
            String fxmlPath;
            String role = user.getRole().toUpperCase();

            switch (role) {
                case "STUDENT":
                    fxmlPath = "/view/student_dashboard.fxml";
                    break;
                case "TEACHER":
                    fxmlPath = "/view/teacher_dashboard.fxml";
                    break;
                case "REGISTRAR":
                    fxmlPath = "/view/registrar_dashboard.fxml";
                    break;
                default:
                    // Fallback to student or error
                    fxmlPath = "/view/student_dashboard.fxml";
                    break;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();

            // Pass user to the specific controller
            if (role.equals("STUDENT")) {
                StudentDashboardController controller = loader.getController();
                controller.setUser(user);
            } else if (role.equals("TEACHER")) {
                TeacherDashboardController controller = loader.getController();
                controller.setUser(user);
            } else if (role.equals("REGISTRAR")) {
                RegistrarDashboardController controller = loader.getController();
                controller.setUser(user);
            }

            Stage stage = (Stage) loginUsernameField.getScene().getWindow();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

            stage.setScene(scene);
            // stage.setFullScreen(true); // Removed forced full screen

        } catch (IOException e) {
            loginErrorLabel.setText("Error loading dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
