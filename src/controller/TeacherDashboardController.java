package com.sms.controller;
// Re-compilation trigger: Stale class fix

import com.sms.model.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.io.IOException;

public class TeacherDashboardController {

    @FXML
    private Label lblTeacherName;
    @FXML
    private Label lblPageTitle;
    @FXML
    private StackPane contentArea;
    @FXML
    private Circle profileImageCircle;

    @FXML
    private Button btnProfile;
    @FXML
    private Button btnStudents;
    @FXML
    private Button btnAttendance;
    @FXML
    private Button btnGrades;
    @FXML
    private Button btnNotifications;

    private User currentUser;
    private com.sms.model.Teacher currentTeacher;
    private com.sms.dao.TeacherDAO teacherDAO = new com.sms.dao.TeacherDAO();

    public void setUser(User user) {
        this.currentUser = user;
        if (user != null) {
            lblTeacherName.setText(user.getUsername());
            this.currentTeacher = teacherDAO.getTeacherByUserId(user.getUserId());
        }
        showProfile();
    }

    @FXML
    private void showProfile() {
        updateNavButtons(btnProfile);
        lblPageTitle.setText("Dashboard Overview");
        contentArea.getChildren().clear();

        // User requested removal of all insight widgets
        Label welcome = new Label("Welcome, " + (currentTeacher != null ? currentTeacher.getName() : "Teacher"));
        welcome.setStyle("-fx-text-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");
        contentArea.getChildren().add(new StackPane(welcome));
    }

    @FXML
    private void showStudents() {
        updateNavButtons(btnStudents);
        lblPageTitle.setText("My Students");
        StudentController controller = loadView("/view/students.fxml");
        if (controller != null) {
            controller.setTeacherMode(true);
            if (currentTeacher != null) {
                controller.filterByTeacher(currentTeacher);
            }
        }
    }

    @FXML
    private void showAttendance() {
        updateNavButtons(btnAttendance);
        lblPageTitle.setText("Attendance Report");
        AttendanceController controller = loadView("/view/attendance.fxml");
        if (controller != null && currentTeacher != null) {
            controller.filterByTeacher(currentTeacher);
        }
    }

    @FXML
    private void showGrades() {
        updateNavButtons(btnGrades);
        lblPageTitle.setText("Grade Input");
        GradeController controller = loadView("/view/grades.fxml");
        if (controller != null && currentTeacher != null) {
            controller.filterByTeacher(currentTeacher);
        }
    }

    private <T> T loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
            return loader.getController();
        } catch (IOException e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("Error loading view: " + e.getMessage());
            alert.show();
            return null;
        }
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) contentArea.getScene().getWindow();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
            stage.setScene(scene);
            // Removed setFullScreen(true)
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void updateNavButtons(Button activeButton) {
        if (btnProfile != null)
            btnProfile.getStyleClass().remove("nav-button-active");
        if (btnStudents != null)
            btnStudents.getStyleClass().remove("nav-button-active");
        if (btnAttendance != null)
            btnAttendance.getStyleClass().remove("nav-button-active");
        if (btnGrades != null)
            btnGrades.getStyleClass().remove("nav-button-active");

        if (activeButton != null)
            activeButton.getStyleClass().add("nav-button-active");
    }
}
