package com.sms.controller;

import com.sms.dao.*;
import com.sms.service.*;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.io.IOException;

/**
 * Controller for the main dashboard
 */
public class DashboardController {

    @FXML
    private Label lblPageTitle;
    @FXML
    private VBox contentArea;

    // Stats labels
    @FXML
    private Label lblTotalStudents;
    @FXML
    private Label lblTotalCourses;
    @FXML
    private Label lblTotalEnrollments;
    @FXML
    private Label lblAvgAttendance;

    // Navigation buttons
    @FXML
    private Button btnDashboard;
    @FXML
    private Button btnStudents;
    @FXML
    private Button btnCourses;
    @FXML
    private Button btnEnrollment;
    @FXML
    private Button btnAttendance;
    @FXML
    private Button btnGrades;
    @FXML
    private Button btnReports;

    private StudentDAO studentDAO;
    private CourseDAO courseDAO;
    private EnrollmentDAO enrollmentDAO;
    private AttendanceDAO attendanceDAO;
    private com.sms.model.User currentUser;

    public void setUser(com.sms.model.User user) {
        this.currentUser = user;
        if (user != null) {
            lblPageTitle.setText("Dashboard - Welcome, " + user.getUsername());
        }
    }

    @FXML
    public void initialize() {
        // Initialize DAOs
        studentDAO = new StudentDAO();
        courseDAO = new CourseDAO();
        enrollmentDAO = new EnrollmentDAO();
        attendanceDAO = new AttendanceDAO();

        // Load dashboard stats
        loadDashboardStats();
    }

    /**
     * Load and display dashboard statistics
     */
    private void loadDashboardStats() {
        try {
            // Get counts
            int studentCount = studentDAO.getStudentCount();
            int courseCount = courseDAO.getCourseCount();
            int enrollmentCount = enrollmentDAO.getAllEnrollments().size();

            // Update labels
            lblTotalStudents.setText(String.valueOf(studentCount));
            lblTotalCourses.setText(String.valueOf(courseCount));
            lblTotalEnrollments.setText(String.valueOf(enrollmentCount));
            lblAvgAttendance.setText("85%"); // Placeholder

        } catch (Exception e) {
            showError("Error loading dashboard statistics: " + e.getMessage());
        }
    }

    /**
     * Update nav button styles
     */
    private void updateNavButtons(Button activeButton) {
        // Remove active class from all
        btnDashboard.getStyleClass().remove("nav-button-active");
        btnStudents.getStyleClass().remove("nav-button-active");
        btnCourses.getStyleClass().remove("nav-button-active");
        btnEnrollment.getStyleClass().remove("nav-button-active");
        btnAttendance.getStyleClass().remove("nav-button-active");
        btnGrades.getStyleClass().remove("nav-button-active");
        btnReports.getStyleClass().remove("nav-button-active");

        // Add active class to the clicked button
        if (!activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }

    @FXML
    private void showDashboard() {
        updateNavButtons(btnDashboard);
        lblPageTitle.setText("Dashboard");
        loadDashboardStats();
        // Content is already in dashboard.fxml
    }

    @FXML
    private void showStudents() {
        updateNavButtons(btnStudents);
        lblPageTitle.setText("Student Management");
        loadView("/view/students.fxml");
    }

    @FXML
    private void showCourses() {
        updateNavButtons(btnCourses);
        lblPageTitle.setText("Course Management");
        loadView("/view/courses.fxml");
    }

    @FXML
    private void showEnrollment() {
        updateNavButtons(btnEnrollment);
        lblPageTitle.setText("Enrollment Management");
        loadView("/view/enrollment.fxml");
    }

    @FXML
    private void showAttendance() {
        updateNavButtons(btnAttendance);
        lblPageTitle.setText("Attendance Management");
        loadView("/view/attendance.fxml");
    }

    @FXML
    private void showGrades() {
        updateNavButtons(btnGrades);
        lblPageTitle.setText("Grade Management");
        loadView("/view/grades.fxml");
    }

    @FXML
    private void showReports() {
        updateNavButtons(btnReports);
        lblPageTitle.setText("Reports");
        loadView("/view/reports.fxml");
    }

    /**
     * Load a view into the content area
     */
    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();

            // Clear and set new content
            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);

        } catch (IOException e) {
            showError("Error loading view: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Show error alert
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
