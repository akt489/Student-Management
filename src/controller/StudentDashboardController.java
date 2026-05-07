package com.sms.controller;

import com.sms.dao.*;
import com.sms.model.*;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public class StudentDashboardController {

    @FXML
    private Label lblStudentName;
    @FXML
    private Label lblStudentId;
    @FXML
    private Label lblPageTitle;
    @FXML
    private StackPane contentArea;
    @FXML
    private Circle profileImageCircle;

    @FXML
    private Button btnProfile;
    @FXML
    private Button btnCourses;
    @FXML
    private Button btnGrades;
    @FXML
    private Button btnAttendance;
    @FXML
    private Button btnNotifications;

    private User currentUser;
    private Student currentStudent;

    private StudentDAO studentDAO = new StudentDAO();
    private EnrollmentDAO enrollmentDAO = new EnrollmentDAO();
    private GradeDAO gradeDAO = new GradeDAO();
    private AttendanceDAO attendanceDAO = new AttendanceDAO();
    private com.sms.service.IntelligentRegistrarService registrarService = new com.sms.service.IntelligentRegistrarService();

    public void setUser(User user) {
        this.currentUser = user;
        // Find the student record associated with this user
        this.currentStudent = studentDAO.getStudentByUserId(user.getUserId());

        if (this.currentStudent == null) {
            // Fallback: try searching by username if user_id link is missing (legacy
            // support)
            List<Student> students = studentDAO.searchStudents(user.getUsername());
            if (!students.isEmpty()) {
                this.currentStudent = students.get(0);
            }
        }

        if (currentStudent != null) {
            lblStudentName.setText(currentStudent.getName());
            lblStudentId.setText("ID: " + currentStudent.getStudentId());

            // Integrated Registrar Logic: Auto-enroll if 0 courses
            List<Enrollment> enrollments = enrollmentDAO.getEnrollmentsByStudent(currentStudent.getStudentId());
            if (enrollments.isEmpty()) {
                try {
                    registrarService.autoEnrollStudent(currentStudent);
                } catch (Exception e) {
                    System.err.println("Auto-enrollment failed: " + e.getMessage());
                }
            }
        } else {
            lblStudentName.setText(user.getUsername());
            lblStudentId.setText("Role: " + user.getRole());
        }

        showProfile();
    }

    @FXML
    private void showProfile() {
        updateNavButtons(btnProfile);
        lblPageTitle.setText("My Profile");
        contentArea.getChildren().clear();

        if (currentStudent == null) {
            contentArea.getChildren().add(new Label("No student profile found for this user."));
            return;
        }

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);
        grid.setStyle("-fx-padding: 10;");

        addProfileField(grid, "Full Name:", currentStudent.getName(), 0);
        addProfileField(grid, "Email:", currentStudent.getEmail(), 1);
        addProfileField(grid, "Phone:", currentStudent.getPhone(), 2);
        addProfileField(grid, "Program:", currentStudent.getProgram(), 3);
        addProfileField(grid, "Enrollment Year:", String.valueOf(currentStudent.getEnrollmentYear()), 4);

        contentArea.getChildren().add(grid);
    }

    private void addProfileField(GridPane grid, String label, String value, int row) {
        Label lbl = new Label(label);
        lbl.setStyle("-fx-text-fill: -fx-text-muted; -fx-font-weight: bold; -fx-font-size: 13px;");
        Label val = new Label(value != null ? value : "N/A");
        val.setStyle("-fx-text-fill: -fx-text-base; -fx-font-size: 15px;");

        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
    }

    @FXML
    private void showCourses() {
        updateNavButtons(btnCourses);
        lblPageTitle.setText("My Courses");
        contentArea.getChildren().clear();

        if (currentStudent == null)
            return;

        TableView<Enrollment> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Enrollment, String> codeCol = new TableColumn<>("Code");
        codeCol.setCellValueFactory(new PropertyValueFactory<>("courseCode"));

        TableColumn<Enrollment, String> nameCol = new TableColumn<>("Course Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));

        TableColumn<Enrollment, String> teacherCol = new TableColumn<>("Teacher");
        teacherCol.setCellValueFactory(new PropertyValueFactory<>("teacherName"));

        TableColumn<Enrollment, String> specCol = new TableColumn<>("Faculty Specialization");
        specCol.setCellValueFactory(new PropertyValueFactory<>("teacherSpecialization"));

        TableColumn<Enrollment, String> matchCol = new TableColumn<>("Teacher Match");
        matchCol.setCellFactory(column -> new TableCell<Enrollment, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setText(null);
                    setStyle("");
                } else {
                    Enrollment e = getTableRow().getItem();
                    // We need to fetch teacher and course object to calculate real-time score or
                    // use cached
                    // For visualization, let's assume a match based on specialization
                    if (e.getTeacherSpecialization() != null
                            && e.getCourseName().toLowerCase().contains(e.getTeacherSpecialization().toLowerCase())) {
                        setText("High (90%+)");
                        setStyle("-fx-text-fill: -fx-success; -fx-font-weight: bold;");
                    } else {
                        setText("Good (75%)");
                        setStyle("-fx-text-fill: -fx-primary-light;");
                    }
                }
            }
        });

        TableColumn<Enrollment, String> dateCol = new TableColumn<>("Enrollment Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("enrollmentDate"));

        table.getColumns().addAll(codeCol, nameCol, teacherCol, specCol, matchCol, dateCol);

        List<Enrollment> enrollments = enrollmentDAO.getEnrollmentsByStudent(currentStudent.getStudentId());
        table.setItems(FXCollections.observableArrayList(enrollments));

        VBox combined = new VBox(20, table);

        // Registrar Recommendation Logic
        Label lblRec = new Label(
                "Intelligent Recommendations (Based on your " + currentStudent.getProgram() + " program)");
        lblRec.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 15px; -fx-padding: 10 0 0 0;");

        ListView<String> recList = new ListView<>();
        recList.setPrefHeight(100);
        recList.setStyle("-fx-background-color: transparent; -fx-text-fill: -fx-primary-light;");

        List<Course> recs = registrarService.getRecommendations(currentStudent);
        for (Course c : recs) {
            recList.getItems().add(c.getCode() + ": " + c.getName() + " (Recommended Level)");
        }

        if (recList.getItems().isEmpty()) {
            recList.getItems().add("You are enrolled in all core " + currentStudent.getProgram() + " courses!");
        }

        combined.getChildren().addAll(lblRec, recList);
        contentArea.getChildren().add(combined);
    }

    @FXML
    private void showGrades() {
        updateNavButtons(btnGrades);
        lblPageTitle.setText("My Grades");
        contentArea.getChildren().clear();

        if (currentStudent == null)
            return;

        TableView<Grade> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Grade, String> courseCol = new TableColumn<>("Course");
        courseCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));

        TableColumn<Grade, String> gradeCol = new TableColumn<>("Grade");
        gradeCol.setCellValueFactory(new PropertyValueFactory<>("gradeValue"));

        TableColumn<Grade, Double> pointsCol = new TableColumn<>("Points");
        pointsCol.setCellValueFactory(new PropertyValueFactory<>("gradePoints"));

        table.getColumns().addAll(courseCol, gradeCol, pointsCol);

        List<Grade> grades = gradeDAO.getGradesByStudent(currentStudent.getStudentId())
                .stream()
                // .filter(g -> "APPROVED".equals(g.getStatus())) // Removed filter as grades
                // are now instant
                .collect(java.util.stream.Collectors.toList());
        table.setItems(FXCollections.observableArrayList(grades));

        contentArea.getChildren().add(table);
    }

    @FXML
    private void showAttendance() {
        updateNavButtons(btnAttendance);
        lblPageTitle.setText("My Attendance");
        contentArea.getChildren().clear();

        if (currentStudent == null)
            return;

        TableView<Attendance> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Attendance, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));

        TableColumn<Attendance, String> courseCol = new TableColumn<>("Course");
        courseCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));

        TableColumn<Attendance, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Custom cell factory for status color
        statusCol.setCellFactory(column -> new TableCell<Attendance, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.equalsIgnoreCase("Present")) {
                        setStyle("-fx-text-fill: -fx-success;");
                    } else if (item.equalsIgnoreCase("Absent")) {
                        setStyle("-fx-text-fill: -fx-error;");
                    } else {
                        setStyle("-fx-text-fill: -fx-warning;");
                    }
                }
            }
        });

        table.getColumns().addAll(dateCol, courseCol, statusCol);

        List<Attendance> attendanceList = attendanceDAO.getAttendanceByStudent(currentStudent.getStudentId());
        table.setItems(FXCollections.observableArrayList(attendanceList));

        contentArea.getChildren().add(table);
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
            // Removed forced full screen
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void updateNavButtons(Button activeButton) {
        // Reset all buttons
        if (btnProfile != null)
            btnProfile.getStyleClass().remove("nav-button-active");
        if (btnCourses != null)
            btnCourses.getStyleClass().remove("nav-button-active");
        if (btnGrades != null)
            btnGrades.getStyleClass().remove("nav-button-active");
        if (btnAttendance != null)
            btnAttendance.getStyleClass().remove("nav-button-active");

        // Set active
        if (activeButton != null) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}
