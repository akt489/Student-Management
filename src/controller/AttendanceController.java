package com.sms.controller;

import com.sms.dao.AttendanceDAO;
import com.sms.dao.CourseDAO;
import com.sms.dao.EnrollmentDAO;
import com.sms.model.Attendance;
import com.sms.model.Course;
import com.sms.model.Enrollment;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.List;

public class AttendanceController {
    @FXML
    private ComboBox<Course> cmbCourse;
    @FXML
    private DatePicker datePicker;
    @FXML
    private TableView<Attendance> tableAttendance;

    private CourseDAO courseDAO;
    private EnrollmentDAO enrollmentDAO;
    private AttendanceDAO attendanceDAO;
    private ObservableList<Attendance> attendanceList;
    private com.sms.model.Teacher currentTeacher;

    @FXML
    @SuppressWarnings("unchecked")
    public void initialize() {
        courseDAO = new CourseDAO();
        enrollmentDAO = new EnrollmentDAO();
        attendanceDAO = new AttendanceDAO();
        attendanceList = FXCollections.observableArrayList();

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

        try {
            cmbCourse.setItems(FXCollections.observableArrayList(courseDAO.getAllCourses()));
        } catch (Exception e) {
            showError("Error loading courses: " + e.getMessage());
        }

        datePicker.setValue(LocalDate.now());

        // Setup Table Columns
        TableColumn<Attendance, String> nameCol = (TableColumn<Attendance, String>) tableAttendance.getColumns().get(0);
        nameCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStudentName()));

        TableColumn<Attendance, String> statusCol = (TableColumn<Attendance, String>) tableAttendance.getColumns()
                .get(1);
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<Attendance, String>() {
            private final ComboBox<String> comboBox = new ComboBox<>(
                    FXCollections.observableArrayList("PRESENT", "ABSENT"));

            {
                comboBox.setOnAction(e -> {
                    Attendance attendance = getTableView().getItems().get(getIndex());
                    attendance.setStatus(comboBox.getValue());
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    comboBox.setValue(item);
                    setGraphic(comboBox);
                }
            }
        });

        tableAttendance.setItems(attendanceList);
        tableAttendance.setPlaceholder(new Label("Select a course and click 'Load Students'"));
    }

    public void filterByTeacher(com.sms.model.Teacher teacher) {
        this.currentTeacher = teacher;
        if (teacher != null) {
            try {
                cmbCourse.setItems(
                        FXCollections.observableArrayList(courseDAO.getCoursesByTeacher(teacher.getTeacherId())));
            } catch (Exception e) {
                showError("Error filtering courses: " + e.getMessage());
            }
        }
    }

    @FXML
    private void loadStudentsForAttendance() {
        Course selectedCourse = cmbCourse.getValue();
        LocalDate selectedDate = datePicker.getValue();

        if (selectedCourse == null || selectedDate == null) {
            showError("Please select a course and date");
            return;
        }

        try {
            attendanceList.clear();

            // Get enrolled students
            List<Enrollment> enrollments;
            if (currentTeacher != null) {
                enrollments = enrollmentDAO.getEnrollmentsByCourseAndTeacher(selectedCourse.getCourseId(),
                        currentTeacher.getTeacherId());
            } else {
                enrollments = enrollmentDAO.getEnrollmentsByCourse(selectedCourse.getCourseId());
            }

            // Get existing attendance for this date
            List<Attendance> existingAttendance = attendanceDAO
                    .getAttendanceByCourseAndDate(selectedCourse.getCourseId(), selectedDate);

            for (Enrollment enrollment : enrollments) {
                // Check if attendance already exists
                Attendance attendance = existingAttendance.stream()
                        .filter(a -> a.getStudentId() == enrollment.getStudentId())
                        .findFirst()
                        .orElse(null);

                if (attendance == null) {
                    // Create new attendance record
                    attendance = new Attendance();
                    attendance.setStudentId(enrollment.getStudentId());
                    attendance.setCourseId(selectedCourse.getCourseId());
                    attendance.setDate(selectedDate);
                    attendance.setStatus("PRESENT"); // Default
                    attendance.setStudentName(enrollment.getStudentName());
                    attendance.setCourseName(enrollment.getCourseName());
                }

                attendanceList.add(attendance);
            }

            if (attendanceList.isEmpty()) {
                tableAttendance.setPlaceholder(new Label("No students enrolled in this course"));
            }

        } catch (Exception e) {
            showError("Error loading students: " + e.getMessage());
        }
    }

    @FXML
    private void handleSave() {
        if (attendanceList.isEmpty()) {
            showError("No attendance records to save");
            return;
        }

        try {
            int successCount = 0;
            for (Attendance attendance : attendanceList) {
                if (attendanceDAO.markAttendance(attendance)) {
                    successCount++;
                }
            }

            if (successCount == attendanceList.size()) {
                showSuccess("Attendance saved successfully for " + successCount + " students");
            } else {
                showError("Saved " + successCount + " out of " + attendanceList.size()
                        + " records. Check logs for details.");
            }

        } catch (Exception e) {
            showError("Error saving attendance: " + e.getMessage());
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
