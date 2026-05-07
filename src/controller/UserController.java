package com.sms.controller;

import com.sms.model.User;
import com.sms.service.UserService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.sql.SQLException;
import java.util.stream.Collectors;

/**
 * Controller for User Management (Registrar use only)
 */
public class UserController {

    @FXML
    private TextField txtSearch;
    @FXML
    private TableView<User> tableUsers;
    @FXML
    private TableColumn<User, Void> colActions;

    @FXML
    private VBox formContainer;
    @FXML
    private Label lblFormTitle;
    @FXML
    private TextField txtUsername;
    @FXML
    private ComboBox<String> comboRole;
    @FXML
    private PasswordField txtPassword;
    @FXML
    private VBox passwordFieldBox;
    @FXML
    private Label lblError;

    private UserService userService;
    private ObservableList<User> userList;
    private User selectedUser;
    private boolean isEditMode = false;

    @FXML
    public void initialize() {
        userService = new UserService();
        userList = FXCollections.observableArrayList();
        tableUsers.setItems(userList);

        // Setup Roles
        comboRole.getItems().addAll("STUDENT", "TEACHER", "REGISTRAR");

        // Setup Actions Column
        colActions.setCellFactory(createActionColumn());

        loadUsers();
    }

    @FXML
    public void loadUsers() {
        try {
            userList.clear();
            userList.addAll(userService.getAllUsers());
        } catch (SQLException e) {
            showError("Database error loading users: " + e.getMessage());
        }
    }

    private Callback<TableColumn<User, Void>, TableCell<User, Void>> createActionColumn() {
        return param -> new TableCell<>() {
            private final Button btnReset = new Button("Reset Pwd");
            private final Button btnDelete = new Button("Delete");
            private final HBox buttons = new HBox(10, btnReset, btnDelete);

            {
                btnReset.getStyleClass().addAll("button-primary", "item-button");
                btnDelete.getStyleClass().addAll("button-error", "item-button");

                btnReset.setOnAction(event -> {
                    User user = getTableView().getItems().get(getIndex());
                    handlePasswordReset(user);
                });

                btnDelete.setOnAction(event -> {
                    User user = getTableView().getItems().get(getIndex());
                    handleDeleteUser(user);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(buttons);
                }
            }
        };
    }

    @FXML
    private void handleSearch() {
        String keyword = txtSearch.getText().toLowerCase().trim();
        if (keyword.isEmpty()) {
            loadUsers();
            return;
        }

        ObservableList<User> filtered = userList.stream()
                .filter(u -> u.getUsername().toLowerCase().contains(keyword)
                        || u.getRole().toLowerCase().contains(keyword))
                .collect(Collectors.toCollection(FXCollections::observableArrayList));
        tableUsers.setItems(filtered);
    }

    @FXML
    private void handleCreateUser() {
        isEditMode = false;
        selectedUser = null;
        lblFormTitle.setText("Create New System Account");
        txtUsername.setDisable(false);
        passwordFieldBox.setVisible(true);
        passwordFieldBox.setManaged(true);
        clearForm();
        showForm(true);
    }

    private void handlePasswordReset(User user) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Password Reset");
        dialog.setHeaderText("Reset password for user: " + user.getUsername());
        dialog.setContentText("Enter new password:");

        dialog.showAndWait().ifPresent(newPwd -> {
            try {
                if (userService.resetPassword(user.getUserId(), newPwd)) {
                    showSuccess("Password reset successfully.");
                } else {
                    showError("Failed to reset password.");
                }
            } catch (SQLException e) {
                showError("Database error: " + e.getMessage());
            }
        });
    }

    private void handleDeleteUser(User user) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Account");
        alert.setHeaderText("Delete account for: " + user.getUsername());
        alert.setContentText("Are you sure? This action cannot be undone.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    if (userService.deleteUser(user.getUserId())) {
                        showSuccess("User deleted successfully.");
                        loadUsers();
                    }
                } catch (SQLException e) {
                    showError("Error deleting user: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleSave() {
        String username = txtUsername.getText().trim();
        String role = comboRole.getValue();
        String password = txtPassword.getText();

        if (username.isEmpty() || role == null || (password.isEmpty() && !isEditMode)) {
            showFormError("Please fill in all required fields.");
            return;
        }

        try {
            if (!isEditMode) {
                if (userService.registerUser(username, password, role)) {
                    showSuccess("Account created successfully.");
                    showForm(false);
                    loadUsers();
                } else {
                    showFormError("Failed to create account. Username might be taken.");
                }
            }
        } catch (SQLException e) {
            showFormError("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        showForm(false);
    }

    private void showForm(boolean show) {
        formContainer.setVisible(show);
        formContainer.setManaged(show);
        tableUsers.setVisible(!show);
        tableUsers.setManaged(!show);
    }

    private void clearForm() {
        txtUsername.clear();
        txtPassword.clear();
        comboRole.getSelectionModel().clearSelection();
        lblError.setVisible(false);
        lblError.setManaged(false);
    }

    private void showFormError(String msg) {
        lblError.setText(msg);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showSuccess(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
