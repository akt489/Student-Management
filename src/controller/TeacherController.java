package com.sms.controller;

import com.sms.model.Teacher;
import com.sms.service.TeacherService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

/**
 * Controller for Teacher Management
 */
public class TeacherController {

    @FXML
    private TextField txtSearch;
    @FXML
    private TableView<Teacher> tableTeachers;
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
    private TextField txtDepartment;
    @FXML
    private TextField txtSpecialization;
    @FXML
    private TextField txtMaxLoad;
    @FXML
    private Label lblError;

    private TeacherService teacherService;
    private ObservableList<Teacher> teacherList;
    private Teacher selectedTeacher;
    private boolean isEditMode = false;

    @FXML
    private TableColumn<Teacher, Void> colActions;

    @FXML
    public void initialize() {
        teacherService = new TeacherService();
        teacherList = FXCollections.observableArrayList();
        tableTeachers.setItems(teacherList);

        // Set placeholder text
        tableTeachers.setPlaceholder(new Label("No teachers found. Click '+ Add Teacher' to add a new teacher."));

        // Setup actions column
        colActions.setCellFactory(createActionColumn());

        // Load teachers
        loadTeachers();
    }

    /**
     * Factory method for action column
     */
    public Callback<TableColumn<Teacher, Void>, TableCell<Teacher, Void>> createActionColumn() {
        return param -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnDelete = new Button("Delete");
            private final HBox buttons = new HBox(8, btnEdit, btnDelete);

            {
                // Use theme classes for buttons
                btnEdit.getStyleClass().addAll("button-primary", "item-button");
                btnDelete.getStyleClass().addAll("button-error", "item-button");

                btnEdit.setOnAction(event -> {
                    Teacher teacher = getTableView().getItems().get(getIndex());
                    handleEdit(teacher);
                });

                btnDelete.setOnAction(event -> {
                    Teacher teacher = getTableView().getItems().get(getIndex());
                    handleDelete(teacher);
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
    public void loadTeachers() {
        try {
            teacherList.clear();
            teacherList.addAll(teacherService.getAllTeachers());
        } catch (Exception e) {
            showError("Error loading teachers: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        try {
            String keyword = txtSearch.getText();
            teacherList.clear();
            teacherList.addAll(teacherService.searchTeachers(keyword));
        } catch (Exception e) {
            showError("Error searching teachers: " + e.getMessage());
        }
    }

    @FXML
    private void handleAdd() {
        isEditMode = false;
        selectedTeacher = null;
        lblFormTitle.setText("Add New Teacher");
        clearForm();
        showForm(true);
    }

    private void handleEdit(Teacher teacher) {
        isEditMode = true;
        selectedTeacher = teacher;
        lblFormTitle.setText("Edit Teacher");

        // Populate form
        txtName.setText(teacher.getName());
        txtEmail.setText(teacher.getEmail());
        txtPhone.setText(teacher.getPhone());
        txtDepartment.setText(teacher.getDepartment());
        txtSpecialization.setText(teacher.getSpecialization());
        txtMaxLoad.setText(String.valueOf(teacher.getMaxLoad()));

        showForm(true);
    }

    private void handleDelete(Teacher teacher) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText("Delete Teacher");
        confirmAlert.setContentText("Are you sure you want to delete " + teacher.getName() + "?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    if (teacherService.deleteTeacher(teacher.getTeacherId())) {
                        showSuccess("Teacher deleted successfully");
                        loadTeachers();
                    } else {
                        showError("Failed to delete teacher");
                    }
                } catch (Exception e) {
                    showError("Error deleting teacher: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleSave() {
        try {
            // Validate input
            if (txtName.getText().trim().isEmpty() || txtEmail.getText().trim().isEmpty() ||
                    txtDepartment.getText().trim().isEmpty()) {
                showFormError("Name, Email and Department are required");
                return;
            }

            // Create or update teacher
            Teacher teacher;
            if (isEditMode && selectedTeacher != null) {
                teacher = selectedTeacher;
            } else {
                teacher = new Teacher();
            }

            teacher.setName(txtName.getText().trim());
            teacher.setEmail(txtEmail.getText().trim());
            teacher.setPhone(txtPhone.getText().trim());
            teacher.setDepartment(txtDepartment.getText().trim());
            teacher.setSpecialization(txtSpecialization.getText().trim());
            int maxLoad = 3;
            try {
                maxLoad = Integer.parseInt(txtMaxLoad.getText().trim());
            } catch (NumberFormatException e) {
                // Default to 3 if invalid
            }
            teacher.setMaxLoad(maxLoad);

            // Save
            boolean success = false;
            com.sms.model.User createdUser = null;

            if (isEditMode) {
                success = teacherService.updateTeacher(teacher);
            } else {
                createdUser = teacherService.registerTeacher(teacher);
                success = createdUser != null;
            }

            if (success) {
                if (createdUser != null) {
                    showCredentials(createdUser);
                } else {
                    showSuccess("Teacher updated successfully");
                }
                showForm(false);
                loadTeachers();
            } else {
                showFormError("Failed to save teacher");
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
        tableTeachers.setManaged(!show);
        tableTeachers.setVisible(!show);
        hideFormError();
    }

    private void clearForm() {
        txtName.clear();
        txtEmail.clear();
        txtPhone.clear();
        txtDepartment.clear();
        txtSpecialization.clear();
        txtMaxLoad.setText("3");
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
        alert.setTitle("Teacher Registered");
        alert.setHeaderText("Teacher Account Created Successfully");

        TextArea textArea = new TextArea(
                "Please share these credentials with the teacher:\n\n" +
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
