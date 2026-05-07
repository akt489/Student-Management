package com.sms.controller;

import com.sms.dao.SectionDAO;
import com.sms.dao.StudentDAO;
import com.sms.dao.TeacherDAO;
import com.sms.dao.CourseDAO;
import com.sms.model.Section;
import com.sms.model.Student;
import com.sms.model.Teacher;
import com.sms.model.Course;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.util.List;

public class AllocateSectionController {

    @FXML
    private ComboBox<com.sms.model.Course> cmbCourse;
    @FXML
    private ComboBox<Section> cmbSection;
    @FXML
    private ComboBox<Teacher> cmbTeacher;
    @FXML
    private TextField txtStudentSearch;
    @FXML
    private ListView<Student> listStudents;
    @FXML
    private Button btnAllocate;

    // New UI elements
    @FXML
    private Label lblSelectionCount;
    @FXML
    private VBox recommendationFeedbackArea;
    @FXML
    private Label lblMatchReason;

    private SectionDAO sectionDAO = new SectionDAO();
    private StudentDAO studentDAO = new StudentDAO();
    private TeacherDAO teacherDAO = new TeacherDAO();
    private com.sms.service.IntelligentRegistrarService intelligentService = new com.sms.service.IntelligentRegistrarService();
    private ObservableList<Student> allStudentsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Load courses using CourseDAO
        CourseDAO courseDAO = new CourseDAO();
        cmbCourse.setItems(FXCollections.observableArrayList(courseDAO.getAllCourses()));

        // Setup custom list cell for students
        setupStudentListCell();

        // When a course is selected, auto-suggest and auto-identify pending students
        cmbCourse.setOnAction(e -> {
            loadSectionsForCourse();
            handleSuggestTeacher(); // Auto-suggest teacher
            handleSmartSelect(); // Auto-identify unassigned students
        });

        // When a section is selected, load its students
        cmbSection.setOnAction(e -> loadStudentsForSection());

        // Load all teachers
        cmbTeacher.setItems(FXCollections.observableArrayList(teacherDAO.getAllTeachers()));

        // Load all students
        allStudentsList.setAll(studentDAO.getAllStudents());
        listStudents.setItems(allStudentsList);
        listStudents.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        // Track selection count
        listStudents.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            int count = listStudents.getSelectionModel().getSelectedItems().size();
            lblSelectionCount.setText("(" + count + " selected)");
        });

        // Setup search/filter
        txtStudentSearch.textProperty().addListener((obs, oldVal, newVal) -> {
            filterStudents(newVal);
        });
    }

    private void setupStudentListCell() {
        listStudents.setCellFactory(lv -> new ListCell<Student>() {
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);
                if (empty || student == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    VBox container = new VBox(2);
                    Label nameLabel = new Label(student.getName());
                    nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: white;");

                    Label infoLabel = new Label(student.getProgram() + " • " + student.getEmail());
                    infoLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: -fx-text-muted;");

                    container.getChildren().addAll(nameLabel, infoLabel);
                    setGraphic(container);
                }
            }
        });
    }

    private void filterStudents(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            listStudents.setItems(allStudentsList);
        } else {
            String lowerMark = keyword.toLowerCase().trim();
            ObservableList<Student> filtered = allStudentsList
                    .filtered(s -> s.getName().toLowerCase().contains(lowerMark) ||
                            s.getEmail().toLowerCase().contains(lowerMark));
            listStudents.setItems(filtered);
        }
    }

    @FXML
    public void handleSuggestTeacher() {
        Course selectedCourse = cmbCourse.getValue();
        if (selectedCourse == null) {
            recommendationFeedbackArea.setVisible(false);
            recommendationFeedbackArea.setOpacity(0);
            return;
        }

        Teacher suggested = intelligentService.suggestTeacherForCourse(selectedCourse);
        if (suggested != null) {
            // Select in combo
            cmbTeacher.getSelectionModel().select(suggested);

            // Calculate breakdown for transparency
            int score = intelligentService.calculateTeacherScore(suggested, selectedCourse);

            // Build a believable reason string
            StringBuilder reason = new StringBuilder();
            reason.append("Match Found! ").append(suggested.getName()).append(" (Score: ").append(score).append(")\n");

            String dept = suggested.getDepartment() != null ? suggested.getDepartment() : "General";
            reason.append("• Department: ").append(dept);

            int load = teacherDAO.getTeacherLoad(suggested.getTeacherId());
            reason.append("\n• Current Load: ").append(load).append(" sections");

            if (score > 100)
                reason.append("\n• Strong Department Alignment (+100)");
            if (suggested.getSpecialization() != null
                    && selectedCourse.getName().contains(suggested.getSpecialization()))
                reason.append("\n• Specialized Expertise Match (+50)");

            lblMatchReason.setText(reason.toString());
            recommendationFeedbackArea.setVisible(true);
            recommendationFeedbackArea.setOpacity(1.0);
        } else {
            lblMatchReason.setText("No ideal match found. Consider reviewing teacher workloads.");
            recommendationFeedbackArea.setVisible(true);
            recommendationFeedbackArea.setOpacity(1.0);
        }
    }

    @FXML
    public void handleSmartSelect() {
        Course selectedCourse = cmbCourse.getValue();
        if (selectedCourse == null)
            return;

        List<Student> pending = intelligentService.getPendingStudents(selectedCourse.getCourseId());

        // Highlight in list
        listStudents.getSelectionModel().clearSelection();
        for (Student p : pending) {
            for (Student item : listStudents.getItems()) {
                if (item.getStudentId() == p.getStudentId()) {
                    listStudents.getSelectionModel().select(item);
                    break;
                }
            }
        }
    }

    @FXML
    public void handleClearSelection() {
        listStudents.getSelectionModel().clearSelection();
    }

    private void loadSectionsForCourse() {
        if (cmbCourse.getValue() != null) {
            int courseId = cmbCourse.getValue().getCourseId();
            List<Section> sections = sectionDAO.getSectionsByCourse(courseId);
            cmbSection.setItems(FXCollections.observableArrayList(sections));
        }
    }

    private void loadStudentsForSection() {
        Section selectedSection = cmbSection.getValue();
        if (selectedSection != null) {
            List<Student> studentsInSection = sectionDAO.getStudentsInSection(selectedSection.getSectionId());
            listStudents.getSelectionModel().clearSelection();

            for (Student s : studentsInSection) {
                for (Student item : listStudents.getItems()) {
                    if (item.getStudentId() == s.getStudentId()) {
                        listStudents.getSelectionModel().select(item);
                        break;
                    }
                }
            }
        }
    }

    @FXML
    public void handleAllocate() {
        Section selectedSection = cmbSection.getValue();
        Teacher selectedTeacher = cmbTeacher.getValue();
        List<Student> selectedStudents = listStudents.getSelectionModel().getSelectedItems();
        if (selectedSection == null || selectedTeacher == null) {
            showAlert("Please select a section and a teacher.");
            return;
        }
        // Assign teacher to section
        selectedSection.setTeacherId(selectedTeacher.getTeacherId());
        try {
            sectionDAO.updateSection(selectedSection);
        } catch (java.sql.SQLException e) {
            showAlert("Error updating section: " + e.getMessage());
            return;
        }
        // Remove existing students from section
        List<Student> currentStudents = sectionDAO.getStudentsInSection(selectedSection.getSectionId());
        for (Student s : currentStudents) {
            sectionDAO.removeStudentFromSection(s.getStudentId(), selectedSection.getSectionId());
        }
        // Add selected students to section
        for (Student s : selectedStudents) {
            sectionDAO.addStudentToSection(s.getStudentId(), selectedSection.getSectionId());
        }
        showAlert("Section allocation successful.");
    }

    @FXML
    public void handleBalanceSections() {
        com.sms.model.Course selectedCourse = cmbCourse.getValue();
        if (selectedCourse == null) {
            showAlert("Please select a course first to balance its sections.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Balancing");
        confirm.setHeaderText("Balance Sections for " + selectedCourse.getName());
        confirm.setContentText(
                "This will redistribute students across all sections of this course to ensure an even load. Continue?");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    intelligentService.balanceSections(selectedCourse.getCourseId());
                    showAlert("Sections balanced successfully. Reloading view...");
                    loadStudentsForSection(); // Refresh the list
                } catch (Exception e) {
                    showAlert("Error balancing sections: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleCancel() {
        // Clear selections
        cmbCourse.getSelectionModel().clearSelection();
        cmbSection.getItems().clear();
        cmbTeacher.getSelectionModel().clearSelection();
        listStudents.getSelectionModel().clearSelection();
        recommendationFeedbackArea.setVisible(false);
        recommendationFeedbackArea.setOpacity(0);
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
