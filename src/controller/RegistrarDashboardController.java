package com.sms.controller;

import com.sms.dao.StudentDAO;
import com.sms.dao.CourseDAO;
import com.sms.model.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public class RegistrarDashboardController {

    @FXML
    private Label lblUsername;
    @FXML
    private Label lblPageTitle;
    @FXML
    private StackPane contentArea;

    @FXML
    private VBox sidebarNav;
    @FXML
    private Button btnDashboard;
    @FXML
    private Button btnSettings;

    private User currentUser;
    private com.sms.model.Registrar currentRegistrar;
    private StudentDAO studentDAO = new StudentDAO();
    private CourseDAO courseDAO = new CourseDAO();
    private com.sms.dao.EnrollmentDAO enrollmentDAO = new com.sms.dao.EnrollmentDAO();
    private com.sms.dao.TeacherDAO teacherDAO = new com.sms.dao.TeacherDAO();
    private com.sms.dao.SectionDAO sectionDAO = new com.sms.dao.SectionDAO();
    private com.sms.dao.RegistrarDAO registrarDAO = new com.sms.dao.RegistrarDAO();
    private com.sms.dao.GradeDAO gradeDAO = new com.sms.dao.GradeDAO();
    private com.sms.dao.AttendanceDAO attendanceDAO = new com.sms.dao.AttendanceDAO();
    private com.sms.service.IntelligentRegistrarService intelligentService = new com.sms.service.IntelligentRegistrarService();

    public void setUser(User user) {
        this.currentUser = user;
        if (user != null) {
            this.currentRegistrar = registrarDAO.getRegistrarByUserId(user.getUserId());
            if (this.currentRegistrar != null) {
                lblUsername.setText(currentRegistrar.getName());
            } else {
                lblUsername.setText(user.getUsername());
            }
        }
        showDashboard();
    }

    @FXML
    private void showDashboard() {
        updateNavButtons(btnDashboard);
        lblPageTitle.setText("Registrar Dashboard");
        contentArea.getChildren().clear();

        // Dashboard Stats View
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(20);
        grid.setStyle("-fx-padding: 10;");

        // Stats Cards with Glass/Modern Style
        grid.add(createStatCard("Total Students", String.valueOf(studentDAO.getStudentCount()), "-fx-primary"), 0, 0);
        grid.add(createStatCard("Total Courses", String.valueOf(courseDAO.getCourseCount()), "-fx-success"), 1, 0);

        java.util.List<com.sms.model.Teacher> teachers = teacherDAO.getAllTeachers();
        grid.add(createStatCard("Active Teachers", String.valueOf(teachers.size()), "-fx-secondary"), 2, 0);

        // Integrated Logic: System Health & Capacity Alerts
        long highLoadTeachers = teachers.stream()
                .filter(t -> teacherDAO.getTeacherLoad(t.getTeacherId()) >= t.getMaxLoad() * 0.9)
                .count();

        java.util.List<com.sms.model.Section> sections = sectionDAO.getAllSections();
        long balancedSections = sections.stream()
                .filter(s -> s.getStudentCount() > 0 && s.getStudentCount() < 30) // Assuming 30 is a soft cap
                .count();
        double balancePct = sections.isEmpty() ? 0 : (double) balancedSections / sections.size() * 100;

        grid.add(createStatCard("System Health", String.format("%.1f%% Balanced", balancePct), "-fx-success"), 0, 1);
        grid.add(createStatCard("Teacher Load", highLoadTeachers + " Near Max",
                highLoadTeachers > 0 ? "-fx-error" : "-fx-primary"), 1, 1);

        // Daily Attendance Stat
        int markedToday = attendanceDAO.getMarkedCourseCountToday();
        int totalCourses = courseDAO.getCourseCount();
        double attendancePct = totalCourses > 0 ? (double) markedToday / totalCourses * 100 : 0;
        grid.add(createStatCard("Daily Attendance", String.format("%.0f%% Reported", attendancePct),
                attendancePct < 50 ? "-fx-error" : "-fx-success"), 2, 1);

        VBox combinedBox = new VBox(20, grid);

        // Add a "Registrar Intelligence" list
        Label lblIntel = new Label("Cross-Functional Insights");
        lblIntel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 16px;");

        ListView<String> intelList = new ListView<>();
        intelList.setStyle("-fx-background-color: transparent; -fx-text-fill: white;");
        intelList.setPrefHeight(120);

        if (highLoadTeachers > 0) {
            intelList.getItems().add(
                    "⚠️ Capacity Alert: " + highLoadTeachers + " teachers are at >90% load. Consider reallocating.");
        }

        // --- SMART INTEGRATION ALERTS ---
        List<com.sms.model.Student> orphaned = intelligentService.getOrphanedEnrollments();
        if (!orphaned.isEmpty()) {
            intelList.getItems()
                    .add("🔴 Critical: " + orphaned.size() + " students missing from teacher dashboards (No Section).");
        }

        List<String> syncIssues = intelligentService.getTeacherSyncIssues();
        for (String issue : syncIssues) {
            intelList.getItems().add("⚠️ " + issue);
        }
        // --------------------------------

        // Bottleneck Logic: Courses with high enrollment
        java.util.List<com.sms.model.Course> allCourses = courseDAO.getAllCourses();
        for (com.sms.model.Course c : allCourses) {
            int students = enrollmentDAO.getEnrollmentsByCourse(c.getCourseId()).size();
            if (students > 50) { // Large course bottleneck
                intelList.getItems()
                        .add("🔴 Bottleneck: " + c.getCode() + " has " + students + " students. Needs section split.");
            }
        }

        if (balancePct < 60 && !sections.isEmpty()) {
            intelList.getItems().add("⚠️ Logic Check: " + String.format("%.0f%%", (100 - balancePct))
                    + " of sections skewed. Trigger 'Balance Sections'.");
        }

        // Grade Moderation Alert
        List<com.sms.model.Grade> pendingGrades = gradeDAO.getPendingGrades();
        if (!pendingGrades.isEmpty()) {
            intelList.getItems()
                    .add("🔔 Action Required: " + pendingGrades.size() + " grades pending registrar approval.");
        }

        if (attendancePct < 50) {
            intelList.getItems().add("⚠️ Low Attendance Reporting: Only " + markedToday + " / " + totalCourses
                    + " courses marked today.");
        }

        intelList.getItems().add("ℹ️ System Health: Auto-enrollment covering all new students.");

        if (intelList.getItems().isEmpty()) {
            intelList.getItems().add("✅ All integrated systems operating within normal parameters.");
        }

        Button btnSmartFix = new Button("Run Smart Auto-Fix");
        btnSmartFix.getStyleClass().addAll("button-primary", "item-button");
        btnSmartFix.setOnAction(e -> handleSmartFix());
        btnSmartFix.setVisible(!orphaned.isEmpty());
        btnSmartFix.setManaged(!orphaned.isEmpty());

        combinedBox.getChildren().addAll(lblIntel, intelList, btnSmartFix);
        contentArea.getChildren().add(combinedBox);
    }

    private void handleSmartFix() {
        int fixed = intelligentService.autoSyncSystemIntegrity();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Smart Fix Complete");
        alert.setHeaderText(null);
        alert.setContentText("Successfully synced " + fixed
                + " students into appropriate sections.\nThey will now appear in Teacher dashboards.");
        alert.showAndWait();
        showDashboard(); // Refresh
    }

    private VBox createStatCard(String title, String value, String colorStyleParam) {
        VBox card = new VBox(10);
        card.getStyleClass().add("glass-card");
        card.setStyle("-fx-padding: 20; -fx-min-width: 220;");

        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-text-fill: -fx-text-muted; -fx-font-size: 14px; -fx-font-weight: bold;");

        Label lblValue = new Label(value);
        // Use lookup for color or direct style
        String textFill = "-fx-text-fill: white;";
        if (colorStyleParam.equals("-fx-primary"))
            textFill = "-fx-text-fill: -fx-primary-light;";
        if (colorStyleParam.equals("-fx-success"))
            textFill = "-fx-text-fill: -fx-success;";
        if (colorStyleParam.equals("-fx-secondary"))
            textFill = "-fx-text-fill: -fx-secondary;";

        lblValue.setStyle(textFill + " -fx-font-size: 32px; -fx-font-weight: 900;");

        card.getChildren().addAll(lblTitle, lblValue);
        return card;
    }

    @FXML
    private void showStudents(javafx.event.ActionEvent event) {
        loadView("/view/students.fxml", "Student Management", (Button) event.getSource());
    }

    @FXML
    private void showTeachers(javafx.event.ActionEvent event) {
        loadView("/view/teachers.fxml", "Teacher Management", (Button) event.getSource());
    }

    @FXML
    private void showCourses(javafx.event.ActionEvent event) {
        loadView("/view/courses.fxml", "Course Management", (Button) event.getSource());
    }

    @FXML
    private void handleAllocation(javafx.event.ActionEvent event) {
        loadView("/view/allocate_section.fxml", "Section Allocation", (Button) event.getSource());
    }

    @FXML
    private void handleSections(javafx.event.ActionEvent event) {
        loadView("/view/sections.fxml", "Section Management", (Button) event.getSource());
    }

    @FXML
    private void showEnrollments(javafx.event.ActionEvent event) {
        loadView("/view/enrollment.fxml", "Enrollment Management", (Button) event.getSource());
    }

    @FXML
    private void showReports(javafx.event.ActionEvent event) {
        loadView("/view/reports.fxml", "System Reports", (Button) event.getSource());
    }

    @FXML
    private void showUsers(javafx.event.ActionEvent event) {
        loadView("/view/users.fxml", "User Management", (Button) event.getSource());
    }

    @FXML
    private void handleGradeApproval(javafx.event.ActionEvent event) {
        loadView("/view/grade_approval.fxml", "Grade Moderation & Approval", (Button) event.getSource());
    }

    @FXML
    private void showSettings() {
        updateNavButtons(btnSettings);
        lblPageTitle.setText("System Configuration");
        contentArea.getChildren().clear();
        Label placeholder = new Label("System Configuration - Coming Soon");
        placeholder.setStyle("-fx-text-fill: white; -fx-font-size: 18px;");
        contentArea.getChildren().add(placeholder);
    }

    private void loadView(String fxmlPath, String title, Button activeButton) {
        try {
            updateNavButtons(activeButton);
            lblPageTitle.setText(title);
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();

            // Pass User Context to specific controllers if needed
            Object controller = loader.getController();
            if (controller instanceof RegistrarGradeApprovalController && currentUser != null) {
                ((RegistrarGradeApprovalController) controller).setCurrentUserId(currentUser.getUserId());
            }

            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
        } catch (IOException e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Load Error");
            alert.setHeaderText("View Loading Failed");
            alert.setContentText("Could not load view: " + fxmlPath + "\nError: " + e.getMessage());
            alert.show();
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
            // setFullScreen(true) removed
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void updateNavButtons(Button activeButton) {
        if (sidebarNav == null)
            return;

        sidebarNav.getChildren().forEach(node -> {
            if (node instanceof Button) {
                node.getStyleClass().remove("nav-button-active");
            }
        });

        if (activeButton != null) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}
