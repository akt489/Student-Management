package com.sms.controller;

import com.sms.dao.*;
import com.sms.model.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.time.LocalDate;

public class EnrollmentController {

    @FXML
    private TableView<Enrollment> tableEnrollments;
    @FXML
    private VBox formContainer;
    @FXML
    private ComboBox<Student> cmbStudent;
    @FXML
    private ComboBox<Course> cmbCourse;
    @FXML
    private Label lblError;
    @FXML
    private TableColumn<Enrollment, Void> colActions;

    private EnrollmentDAO enrollmentDAO;
    private StudentDAO studentDAO;
    private CourseDAO courseDAO;
    private TeacherDAO teacherDAO;
    private ObservableList<Enrollment> enrollmentList;

    @FXML
    public void initialize() {
        enrollmentDAO = new EnrollmentDAO();
        studentDAO = new StudentDAO();
        courseDAO = new CourseDAO();
        teacherDAO = new TeacherDAO();
        enrollmentList = FXCollections.observableArrayList();
        tableEnrollments.setItems(enrollmentList);
        tableEnrollments.setPlaceholder(new Label("No enrollments found."));

        // Setup actions column
        colActions.setCellFactory(createActionColumn());

        // Setup combo boxes
        cmbStudent.setConverter(new javafx.util.StringConverter<Student>() {
            @Override
            public String toString(Student student) {
                return student == null ? "" : student.getName() + " (" + student.getEmail() + ")";
            }

            @Override
            public Student fromString(String string) {
                return null;
            }
        });

        cmbCourse.setConverter(new javafx.util.StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "" : course.getCode() + " - " + course.getName();
            }

            @Override
            public Course fromString(String string) {
                return null;
            }
        });

        loadEnrollments();
    }

    public Callback<TableColumn<Enrollment, Void>, TableCell<Enrollment, Void>> createActionColumn() {
        return param -> new TableCell<>() {
            private final Button btnDrop = new Button("Drop");

            {
                btnDrop.getStyleClass().addAll("button-warning", "item-button");
                btnDrop.setPrefWidth(70);
                btnDrop.setOnAction(event -> handleDrop(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnDrop);
            }
        };
    }

    @FXML
    public void loadEnrollments() {
        try {
            enrollmentList.clear();
            enrollmentList.addAll(enrollmentDAO.getAllEnrollments());
        } catch (Exception e) {
            showError("Error loading enrollments: " + e.getMessage());
        }
    }

    @FXML
    private void handleEnroll() {
        // Load students and courses
        cmbStudent.setItems(FXCollections.observableArrayList(studentDAO.getAllStudents()));
        cmbCourse.setItems(FXCollections.observableArrayList(courseDAO.getAllCourses()));
        showForm(true);
    }

    private void handleDrop(Enrollment enrollment) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Drop");
        confirmAlert
                .setContentText("Drop " + enrollment.getStudentName() + " from " + enrollment.getCourseName() + "?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    if (enrollmentDAO.updateEnrollmentStatus(enrollment.getEnrollmentId(), "DROPPED")) {
                        showSuccess("Student dropped from course");
                        loadEnrollments();
                    }
                } catch (Exception e) {
                    showError("Error: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleSave() {
        try {
            Student student = cmbStudent.getValue();
            Course course = cmbCourse.getValue();

            if (student == null || course == null) {
                showFormError("Please select both student and course");
                return;
            }

            if (enrollmentDAO.isStudentEnrolled(student.getStudentId(), course.getCourseId())) {
                showFormError("Student is already enrolled in this course");
                return;
            }

            Enrollment enrollment = new Enrollment(student.getStudentId(), course.getCourseId(), "ENROLLED");
            enrollment.setEnrollmentDate(LocalDate.now());

            if (enrollmentDAO.addEnrollment(enrollment)) {
                // Auto-assign teacher if course doesn't have one
                if (course.getTeacherId() == null || course.getTeacherId() == 0) {
                    assignTeacherToCourse(course);
                }

                showSuccess("Student enrolled successfully");
                showForm(false);
                loadEnrollments();
            } else {
                showFormError("Failed to enroll student");
            }
        } catch (Exception e) {
            showFormError(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        showForm(false);
    }

    private void showForm(boolean show) {
        formContainer.setManaged(show);
        formContainer.setVisible(show);
        tableEnrollments.setManaged(!show);
        tableEnrollments.setVisible(!show);
        hideFormError();
    }

    private void showFormError(String message) {
        lblError.setText(message);
        lblError.setManaged(true);
        lblError.setVisible(true);
    }

    private void hideFormError() {
        lblError.setManaged(false);
        lblError.setVisible(false);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void assignTeacherToCourse(Course course) {
        try {
            java.util.List<Teacher> teachers = teacherDAO.getAllTeachers();
            Teacher bestMatch = null;

            for (Teacher t : teachers) {
                if (t.getDepartment() != null && !t.getDepartment().isEmpty()) {
                    String dept = t.getDepartment().toLowerCase();
                    String courseName = course.getName().toLowerCase();
                    String courseCode = course.getCode().toLowerCase();

                    if (courseName.contains(dept) || dept.contains(courseName) || courseCode.contains(dept)) {
                        bestMatch = t;
                        break;
                    }
                }
            }

            if (bestMatch != null) {
                course.setTeacherId(bestMatch.getTeacherId());
                if (courseDAO.updateCourse(course)) {
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Auto-Assignment");
                    alert.setHeaderText("Teacher Automatically Assigned");
                    alert.setContentText("Teacher " + bestMatch.getName() + " (" + bestMatch.getDepartment() +
                            ") has been automatically assigned to " + course.getName() + ".");
                    alert.show();
                }
            }
        } catch (Exception e) {
            System.err.println("Error in auto-assignment: " + e.getMessage());
        }
    }
}
