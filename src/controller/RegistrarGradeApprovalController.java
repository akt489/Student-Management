package com.sms.controller;

import com.sms.dao.GradeDAO;
import com.sms.model.Grade;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import java.sql.SQLException;

public class RegistrarGradeApprovalController {
    @FXML
    private TableView<Grade> tablePendingGrades;
    @FXML
    private TableColumn<Grade, String> colStudent;
    @FXML
    private TableColumn<Grade, String> colCourse;
    @FXML
    private TableColumn<Grade, String> colGrade;
    @FXML
    private TableColumn<Grade, String> colPoints;
    @FXML
    private TableColumn<Grade, Void> colActions;

    private GradeDAO gradeDAO;
    private com.sms.dao.AuditDAO auditDAO;
    private int currentUserId;

    @FXML
    public void initialize() {
        gradeDAO = new GradeDAO();
        auditDAO = new com.sms.dao.AuditDAO();
        setupTable();
        loadPendingGrades();
    }

    public void setCurrentUserId(int userId) {
        this.currentUserId = userId;
    }

    private void setupTable() {
        colStudent.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStudentName()));
        colCourse.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getCourseCode() + " - " + data.getValue().getCourseName()));
        colGrade.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getGradeValue()));
        colPoints.setCellValueFactory(
                data -> new SimpleStringProperty(String.valueOf(data.getValue().getGradePoints())));

        colActions.setCellFactory(param -> new TableCell<Grade, Void>() {
            private final Button btnApprove = new Button("Approve");
            private final Button btnReject = new Button("Reject");
            private final HBox container = new HBox(10, btnApprove, btnReject);

            {
                btnApprove.getStyleClass().add("button-success");
                btnReject.getStyleClass().add("button-error");

                btnApprove.setOnAction(event -> handleApprove(getTableView().getItems().get(getIndex())));
                btnReject.setOnAction(event -> handleReject(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : container);
            }
        });
    }

    @FXML
    public void loadPendingGrades() {
        tablePendingGrades.setItems(FXCollections.observableArrayList(gradeDAO.getPendingGrades()));
        if (tablePendingGrades.getItems().isEmpty()) {
            tablePendingGrades.setPlaceholder(new Label("No pending grades for review."));
        }
    }

    private void handleApprove(Grade grade) {
        try {
            if (gradeDAO.updateGradeStatus(grade.getGradeId(), "APPROVED")) {
                auditDAO.logAction(currentUserId, "GRADE_APPROVAL",
                        "Approved grade " + grade.getGradeValue() + " for Student ID: " + grade.getStudentId());
                showSuccess("Grade Approved Successfully");
                loadPendingGrades();
            }
        } catch (SQLException e) {
            showError("Approval failed: " + e.getMessage());
        }
    }

    private void handleReject(Grade grade) {
        try {
            if (gradeDAO.updateGradeStatus(grade.getGradeId(), "REJECTED")) {
                auditDAO.logAction(currentUserId, "GRADE_REJECTION",
                        "Rejected grade for Student ID: " + grade.getStudentId() + " Course: " + grade.getCourseId());
                showSuccess("Grade Rejected. Teacher will need to resubmit.");
                loadPendingGrades();
            }
        } catch (SQLException e) {
            showError("Rejection failed: " + e.getMessage());
        }
    }

    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
