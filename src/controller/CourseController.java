package com.sms.controller;

import com.sms.model.Course;
import com.sms.service.CourseService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

public class CourseController {

    @FXML
    private TextField txtSearch;
    @FXML
    private TableView<Course> tableCourses;
    @FXML
    private VBox formContainer;
    @FXML
    private Label lblFormTitle;
    @FXML
    private TextField txtCode;
    @FXML
    private TextField txtName;
    @FXML
    private TextField txtCredits;
    @FXML
    private TextField txtSchedule;
    @FXML
    private ComboBox<com.sms.model.Teacher> cmbTeacher;
    @FXML
    private Label lblError;
    @FXML
    private TableColumn<Course, Void> colActions;
    @FXML
    private Button btnAdd;

    private CourseService courseService;
    private com.sms.service.IntelligentRegistrarService intelligentService;
    private com.sms.dao.TeacherDAO teacherDAO;
    private ObservableList<Course> courseList;
    private Course selectedCourse;
    private boolean isEditMode = false;
    private com.sms.model.Teacher currentTeacher;

    @FXML
    public void initialize() {
        courseService = new CourseService();
        intelligentService = new com.sms.service.IntelligentRegistrarService();
        teacherDAO = new com.sms.dao.TeacherDAO();
        courseList = FXCollections.observableArrayList();
        tableCourses.setItems(courseList);
        tableCourses.setPlaceholder(new Label("No courses found. Click '+ Add Course' to add a new course."));

        // Setup actions column
        colActions.setCellFactory(createActionColumn());

        // Setup Teacher ComboBox
        cmbTeacher.setConverter(new javafx.util.StringConverter<com.sms.model.Teacher>() {
            @Override
            public String toString(com.sms.model.Teacher teacher) {
                return teacher == null ? "" : teacher.getName();
            }

            @Override
            public com.sms.model.Teacher fromString(String string) {
                return null;
            }
        });

        loadCourses();
    }

    public void filterByTeacher(com.sms.model.Teacher teacher) {
        this.currentTeacher = teacher;
        if (teacher != null) {
            // Hide admin controls
            if (btnAdd != null) {
                btnAdd.setVisible(false);
                btnAdd.setManaged(false);
            }
            colActions.setVisible(false);
            loadCourses();
        }
    }

    @FXML
    public void loadCourses() {
        try {
            courseList.clear();
            if (currentTeacher != null) {
                courseList.addAll(courseService.getCoursesByTeacher(currentTeacher.getTeacherId()));
            } else {
                courseList.addAll(courseService.getAllCourses());
            }
        } catch (Exception e) {
            showError("Error loading courses: " + e.getMessage());
        }
    }

    public Callback<TableColumn<Course, Void>, TableCell<Course, Void>> createActionColumn() {
        return param -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnDelete = new Button("Delete");
            private final HBox buttons = new HBox(8, btnEdit, btnDelete);

            {
                // Use theme colors for buttons
                btnEdit.setStyle(
                        "-fx-background-color: #00f3ff; -fx-text-fill: black; -fx-font-size: 11px; -fx-padding: 5 10; -fx-font-weight: bold;");
                btnDelete.setStyle(
                        "-fx-background-color: #ff3333; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 5 10; -fx-font-weight: bold;");

                btnEdit.setOnAction(event -> handleEdit(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(event -> handleDelete(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttons);
            }
        };
    }

    @FXML
    private void handleSearch() {
        try {
            courseList.clear();
            courseList.addAll(courseService.searchCourses(txtSearch.getText()));
        } catch (Exception e) {
            showError("Error searching courses: " + e.getMessage());
        }
    }

    @FXML
    private void handleAdd() {
        isEditMode = false;
        selectedCourse = null;
        lblFormTitle.setText("Add New Course");
        clearForm();
        loadTeachers();
        showForm(true);
    }

    private void loadTeachers() {
        try {
            cmbTeacher.setItems(FXCollections.observableArrayList(teacherDAO.getAllTeachers()));
        } catch (Exception e) {
            showError("Error loading teachers: " + e.getMessage());
        }
    }

    private void handleEdit(Course course) {
        isEditMode = true;
        selectedCourse = course;
        lblFormTitle.setText("Edit Course");
        txtCode.setText(course.getCode());
        txtName.setText(course.getName());
        txtCredits.setText(String.valueOf(course.getCredits()));
        txtSchedule.setText(course.getSchedule());

        loadTeachers();
        if (course.getTeacherId() != null) {
            for (com.sms.model.Teacher t : cmbTeacher.getItems()) {
                if (t.getTeacherId() == course.getTeacherId()) {
                    cmbTeacher.setValue(t);
                    break;
                }
            }
        }

        showForm(true);
    }

    private void handleDelete(Course course) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText("Delete Course");
        confirmAlert.setContentText("Are you sure you want to delete " + course.getName() + "?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    if (courseService.deleteCourse(course.getCourseId())) {
                        showSuccess("Course deleted successfully");
                        loadCourses();
                    } else {
                        showError("Failed to delete course");
                    }
                } catch (Exception e) {
                    showError("Error deleting course: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleSave() {
        try {
            if (txtCode.getText().trim().isEmpty() || txtName.getText().trim().isEmpty() ||
                    txtCredits.getText().trim().isEmpty()) {
                showFormError("Code, Name, and Credits are required");
                return;
            }

            int credits = Integer.parseInt(txtCredits.getText().trim());

            Course course = isEditMode ? selectedCourse : new Course();
            course.setCode(txtCode.getText().trim());
            course.setName(txtName.getText().trim());
            course.setCredits(credits);
            course.setSchedule(txtSchedule.getText().trim());

            if (cmbTeacher.getValue() != null) {
                course.setTeacherId(cmbTeacher.getValue().getTeacherId());
            } else if (!isEditMode) {
                // Try to auto-suggest a teacher
                com.sms.model.Teacher suggested = intelligentService.suggestTeacherForCourse(course);
                if (suggested != null) {
                    course.setTeacherId(suggested.getTeacherId());
                    System.out.println("Auto-suggested teacher " + suggested.getName() + " for " + course.getName());
                }
            } else {
                course.setTeacherId(null);
            }

            boolean success = isEditMode ? courseService.updateCourse(course) : courseService.addCourse(course);

            if (success) {
                // If new course and has a teacher, initialize setup (section)
                if (!isEditMode && course.getTeacherId() != null) {
                    try {
                        com.sms.model.Teacher teacher = teacherDAO.getTeacher(course.getTeacherId());
                        intelligentService.initializeCourseSetup(course, teacher);
                    } catch (Exception e) {
                        System.err.println("Failed to initialize course setup: " + e.getMessage());
                    }
                }
                showSuccess(isEditMode ? "Course updated successfully" : "Course added successfully");
                showForm(false);
                loadCourses();
            } else {
                showFormError("Failed to save course");
            }
        } catch (NumberFormatException e) {
            showFormError("Invalid credits format");
        } catch (Exception e) {
            showFormError(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        showForm(false);
        clearForm();
    }

    private void showForm(boolean show) {
        formContainer.setManaged(show);
        formContainer.setVisible(show);
        tableCourses.setManaged(!show);
        tableCourses.setVisible(!show);
        hideFormError();
    }

    private void clearForm() {
        txtCode.clear();
        txtName.clear();
        txtCredits.clear();
        txtSchedule.clear();
        cmbTeacher.setValue(null);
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
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
