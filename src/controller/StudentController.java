package com.sms.controller;

import com.sms.model.Student;
import com.sms.service.StudentService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.time.Year;

/**
 * Controller for Student Management
 */
public class StudentController {

    @FXML
    private TextField txtSearch;
    @FXML
    private TableView<Student> tableStudents;
    @FXML
    private VBox formContainer;
    @FXML
    private Label lblFormTitle;
    @FXML
    private TextField txtName;
    @FXML
    private TextField txtEmail;
    @FXML
    private TextField txtPhone;
    @FXML
    private TextField txtProgram;
    @FXML
    private TextField txtYear;
    @FXML
    private TextField txtSection;
    @FXML
    private Button btnAdd;

    private StudentService studentService;
    private com.sms.service.IntelligentRegistrarService intelligentService;
    private ObservableList<Student> studentList;
    private Student selectedStudent;
    private boolean isEditMode = false;
    private com.sms.model.Teacher currentTeacher;

    @FXML
    private TableColumn<Student, Void> colActions;

    @FXML
    public void initialize() {
        studentService = new StudentService();
        intelligentService = new com.sms.service.IntelligentRegistrarService();
        studentList = FXCollections.observableArrayList();
        tableStudents.setItems(studentList);

        // Set placeholder text
        tableStudents.setPlaceholder(new Label("No students found. Click '+ Add Student' to add a new student."));

        // Setup actions column
        colActions.setCellFactory(createActionColumn());

        // Load students
        loadStudents();
    }

    private boolean isTeacherMode = false;

    public void setTeacherMode(boolean isTeacherMode) {
        this.isTeacherMode = isTeacherMode;
        if (isTeacherMode) {
            if (btnAdd != null) {
                btnAdd.setVisible(false);
                btnAdd.setManaged(false);
            }
            colActions.setVisible(false);
            tableStudents.setPlaceholder(new javafx.scene.control.Label("No students assigned to you."));

            // If we are in teacher mode but have no specific teacher set, clear the list
            if (currentTeacher == null) {
                studentList.clear();
            }
        }
    }

    public void filterByTeacher(com.sms.model.Teacher teacher) {
        this.currentTeacher = teacher;
        setTeacherMode(true);
        loadStudents();
    }

    @FXML
    private Label lblError;

    @FXML
    public void loadStudents() {
        try {
            studentList.clear();
            if (isTeacherMode) {
                if (currentTeacher != null) {
                    studentList.addAll(studentService.getStudentsByTeacher(currentTeacher.getTeacherId()));
                }
                // If teacher mode but currentTeacher is null, list remains empty (prevent
                // showing all students)
            } else {
                studentList.addAll(studentService.getAllStudents());
            }
        } catch (Exception e) {
            showError("Error loading students: " + e.getMessage());
        }
    }

    /**
     * Factory method for action column
     */
    public Callback<TableColumn<Student, Void>, TableCell<Student, Void>> createActionColumn() {
        return param -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnDelete = new Button("Delete");
            private final HBox buttons = new HBox(8, btnEdit, btnDelete);

            {
                // Use theme classes for buttons
                btnEdit.getStyleClass().addAll("button-primary", "item-button");
                btnDelete.getStyleClass().addAll("button-error", "item-button");

                btnEdit.setOnAction(event -> {
                    Student student = getTableView().getItems().get(getIndex());
                    handleEdit(student);
                });

                btnDelete.setOnAction(event -> {
                    Student student = getTableView().getItems().get(getIndex());
                    handleDelete(student);
                });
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
            String keyword = txtSearch.getText();
            studentList.clear();
            studentList.addAll(studentService.searchStudents(keyword));
        } catch (Exception e) {
            showError("Error searching students: " + e.getMessage());
        }
    }

    @FXML
    private void handleAdd() {
        isEditMode = false;
        selectedStudent = null;
        lblFormTitle.setText("Add New Student");
        clearForm();
        showForm(true);
    }

    private void handleEdit(Student student) {
        isEditMode = true;
        selectedStudent = student;
        lblFormTitle.setText("Edit Student");

        // Populate form
        txtName.setText(student.getName());
        txtEmail.setText(student.getEmail());
        txtPhone.setText(student.getPhone());
        txtProgram.setText(student.getProgram());
        txtYear.setText(String.valueOf(student.getEnrollmentYear()));
        txtSection.setText(student.getSection());

        showForm(true);
    }

    private void handleDelete(Student student) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText("Delete Student");
        confirmAlert.setContentText("Are you sure you want to delete " + student.getName()
                + "?\nThis will also remove all enrollments, attendance, and grades.");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    if (studentService.deleteStudent(student.getStudentId())) {
                        showSuccess("Student deleted successfully");
                        loadStudents();
                    } else {
                        showError("Failed to delete student");
                    }
                } catch (Exception e) {
                    showError("Error deleting student: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleSave() {
        try {
            // Validate input
            if (txtName.getText().trim().isEmpty() || txtEmail.getText().trim().isEmpty() ||
                    txtProgram.getText().trim().isEmpty() || txtYear.getText().trim().isEmpty()) {
                showFormError("All fields except phone and section are required");
                return;
            }

            int year;
            try {
                year = Integer.parseInt(txtYear.getText().trim());
            } catch (NumberFormatException e) {
                showFormError("Invalid year format");
                return;
            }

            // Create or update student
            Student student;
            if (isEditMode && selectedStudent != null) {
                student = selectedStudent;
            } else {
                student = new Student();
            }

            student.setName(txtName.getText().trim());
            student.setEmail(txtEmail.getText().trim());
            student.setPhone(txtPhone.getText().trim());
            student.setProgram(txtProgram.getText().trim());
            student.setEnrollmentYear(year);
            student.setSection(txtSection.getText().trim());

            // Save
            boolean success = false;
            com.sms.model.User createdUser = null;

            if (isEditMode) {
                success = studentService.updateStudent(student);
            } else {
                createdUser = studentService.registerStudent(student);
                success = createdUser != null;
            }

            if (success) {
                if (createdUser != null) {
                    try {
                        intelligentService.autoEnrollStudent(student);
                    } catch (Exception e) {
                        System.err.println("Auto-enrollment failed: " + e.getMessage());
                    }
                    showCredentials(createdUser);
                } else {
                    showSuccess("Student updated successfully");
                }
                showForm(false);
                loadStudents();
            } else {
                showFormError("Failed to save student");
            }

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
        tableStudents.setManaged(!show);
        tableStudents.setVisible(!show);
        hideFormError();
    }

    private void clearForm() {
        txtName.clear();
        txtEmail.clear();
        txtPhone.clear();
        txtProgram.clear();
        txtYear.setText(String.valueOf(Year.now().getValue()));
        txtSection.clear();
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

    private void showCredentials(com.sms.model.User user) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Student Registered");
        alert.setHeaderText("Student Account Created Successfully");

        TextArea textArea = new TextArea(
                "Please share these credentials with the student:\n\n" +
                        "Username: " + user.getUsername() + "\n" +
                        "Password: " + user.getPassword());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setMaxWidth(Double.MAX_VALUE);
        textArea.setMaxHeight(Double.MAX_VALUE);

        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }
}
