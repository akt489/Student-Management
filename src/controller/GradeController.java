package com.sms.controller;

import com.sms.dao.CourseDAO;
import com.sms.dao.GradeDAO;
import com.sms.dao.StudentDAO;
import com.sms.model.Course;
import com.sms.model.Grade;
import com.sms.model.Student;
import com.sms.service.GradeService;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

public class GradeController {
    @FXML
    private ComboBox<Student> cmbStudent;
    @FXML
    private ComboBox<Course> cmbCourse;
    @FXML
    private ComboBox<String> cmbGrade;
    @FXML
    private TableView<Grade> tableGrades;

    private StudentDAO studentDAO;
    private CourseDAO courseDAO;
    private GradeDAO gradeDAO;
    private GradeService gradeService;
    private com.sms.dao.AuditDAO auditDAO;
    private ObservableList<Grade> gradeList;
    private com.sms.model.Teacher currentTeacher;

    @FXML
    @SuppressWarnings("unchecked")
    public void initialize() {
        studentDAO = new StudentDAO();
        courseDAO = new CourseDAO();
        gradeDAO = new GradeDAO();
        gradeService = new GradeService();
        auditDAO = new com.sms.dao.AuditDAO();
        gradeList = FXCollections.observableArrayList();

        // Setup Student ComboBox
        cmbStudent.setConverter(new StringConverter<Student>() {
            @Override
            public String toString(Student student) {
                return student == null ? "" : student.getName() + " (" + student.getEmail() + ")";
            }

            @Override
            public Student fromString(String string) {
                return null;
            }
        });

        // Setup Course ComboBox
        cmbCourse.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "" : course.getCode() + " - " + course.getName();
            }

            @Override
            public Course fromString(String string) {
                return null;
            }
        });

        // Setup Grade ComboBox
        cmbGrade.setItems(FXCollections.observableArrayList(gradeService.getAvailableGrades()));

        // Load data
        loadData();

        // Setup Table Columns
        TableColumn<Grade, Number> idCol = (TableColumn<Grade, Number>) tableGrades.getColumns().get(0);
        idCol.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().getGradeId()));

        TableColumn<Grade, String> studentCol = (TableColumn<Grade, String>) tableGrades.getColumns().get(1);
        studentCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStudentName()));

        TableColumn<Grade, String> courseCol = (TableColumn<Grade, String>) tableGrades.getColumns().get(2);
        courseCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCourseCode()));

        TableColumn<Grade, String> gradeCol = (TableColumn<Grade, String>) tableGrades.getColumns().get(3);
        gradeCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getGradeValue()));

        TableColumn<Grade, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
        statusCol.setCellFactory(column -> new TableCell<Grade, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("APPROVED".equals(item))
                        setStyle("-fx-text-fill: -fx-success; -fx-font-weight: bold;");
                    else if ("PENDING".equals(item))
                        setStyle("-fx-text-fill: -fx-warning;");
                    else
                        setStyle("-fx-text-fill: -fx-error;");
                }
            }
        });

        TableColumn<Grade, Number> pointsCol = (TableColumn<Grade, Number>) tableGrades.getColumns().get(4);
        pointsCol.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().getGradePoints()));

        tableGrades.getColumns().add(4, statusCol);
        tableGrades.setItems(gradeList);
        tableGrades.setPlaceholder(new Label("No grades recorded."));
    }

    public void filterByTeacher(com.sms.model.Teacher teacher) {
        this.currentTeacher = teacher;
        if (teacher != null) {
            loadData();
        }
    }

    private void loadData() {
        try {
            if (currentTeacher != null) {
                cmbStudent.setItems(FXCollections
                        .observableArrayList(studentDAO.getStudentsByTeacher(currentTeacher.getTeacherId())));
                cmbCourse.setItems(FXCollections
                        .observableArrayList(courseDAO.getCoursesByTeacher(currentTeacher.getTeacherId())));
            } else {
                cmbStudent.setItems(FXCollections.observableArrayList(studentDAO.getAllStudents()));
                cmbCourse.setItems(FXCollections.observableArrayList(courseDAO.getAllCourses()));
            }
            loadGrades();
        } catch (Exception e) {
            showError("Error loading data: " + e.getMessage());
        }
    }

    private void loadGrades() {
        try {
            gradeList.clear();
            if (currentTeacher != null) {
                gradeList.addAll(gradeDAO.getGradesByTeacher(currentTeacher.getTeacherId()));
            } else {
                gradeList.addAll(gradeDAO.getAllGrades());
            }
        } catch (Exception e) {
            showError("Error loading grades: " + e.getMessage());
        }
    }

    @FXML
    private void handleSaveGrade() {
        Student student = cmbStudent.getValue();
        Course course = cmbCourse.getValue();
        String gradeValue = cmbGrade.getValue();

        if (student == null || course == null || gradeValue == null) {
            showError("Please select student, course, and grade");
            return;
        }

        try {
            Grade grade = new Grade();
            grade.setStudentId(student.getStudentId());
            grade.setCourseId(course.getCourseId());
            grade.setGradeValue(gradeValue);
            grade.setGradePoints(gradeService.getGradePoints(gradeValue));

            if (gradeDAO.saveGrade(grade)) {
                if (currentTeacher != null) {
                    auditDAO.logAction(currentTeacher.getUserId(), "GRADE_SUBMISSION",
                            "Submitted " + gradeValue + " for Student: " + student.getName());
                }
                showSuccess("Grade saved successfully.");
                loadGrades();
                // Clear selection but keep lists
                cmbGrade.getSelectionModel().clearSelection();
            } else {
                showError("Failed to save grade");
            }
        } catch (Exception e) {
            showError("Error saving grade: " + e.getMessage());
        }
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
}
