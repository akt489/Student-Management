package com.sms.controller;

import com.sms.dao.CourseDAO;
import com.sms.dao.SectionDAO;
import com.sms.dao.StudentDAO;
import com.sms.dao.TeacherDAO;
import com.sms.model.Course;
import com.sms.model.Section;
import com.sms.model.Student;
import com.sms.model.Teacher;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.util.List;
import java.util.Optional;

public class SectionController {

    @FXML
    private ComboBox<Course> cmbCourseFilter;
    @FXML
    private TableView<Section> tableSections;
    @FXML
    private TableColumn<Section, String> colCourse;
    @FXML
    private TableColumn<Section, String> colSectionName;
    @FXML
    private TableColumn<Section, String> colTeacher;
    @FXML
    private TableColumn<Section, Integer> colStudents;
    @FXML
    private TableColumn<Section, Void> colActions;

    @FXML
    private VBox formContainer;
    @FXML
    private Label lblFormTitle;
    @FXML
    private ComboBox<Course> cmbCourse;
    @FXML
    private TextField txtSectionName;
    @FXML
    private ComboBox<Teacher> cmbTeacher;
    @FXML
    private Label lblError;

    private SectionDAO sectionDAO;
    private CourseDAO courseDAO;
    private TeacherDAO teacherDAO;
    private StudentDAO studentDAO;
    private ObservableList<Section> sectionList;
    private Section selectedSection;
    private boolean isEditMode = false;

    @FXML
    public void initialize() {
        sectionDAO = new SectionDAO();
        courseDAO = new CourseDAO();
        teacherDAO = new TeacherDAO();
        studentDAO = new StudentDAO();
        sectionList = FXCollections.observableArrayList();

        setupTable();
        loadCourses();
        loadTeachers();
        loadSections();

        cmbCourseFilter.setOnAction(e -> loadSections());
    }

    private void setupTable() {
        colCourse.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        colSectionName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colTeacher.setCellValueFactory(new PropertyValueFactory<>("teacherName"));
        colStudents.setCellValueFactory(new PropertyValueFactory<>("studentCount"));

        colActions.setCellFactory(createActionColumn());

        tableSections.setItems(sectionList);
        tableSections.setPlaceholder(new Label("No sections found."));
    }

    private void loadCourses() {
        List<Course> courses = courseDAO.getAllCourses();
        ObservableList<Course> courseList = FXCollections.observableArrayList(courses);
        cmbCourseFilter.setItems(courseList);
        cmbCourse.setItems(courseList);

        // Add "All Courses" option to filter
        Course allCourses = new Course();
        allCourses.setName("All Courses");
        allCourses.setCourseId(-1);
        cmbCourseFilter.getItems().add(0, allCourses);
        cmbCourseFilter.getSelectionModel().select(0);
    }

    private void loadTeachers() {
        List<Teacher> teachers = teacherDAO.getAllTeachers();
        cmbTeacher.setItems(FXCollections.observableArrayList(teachers));
    }

    private void loadSections() {
        sectionList.clear();
        Course selectedCourse = cmbCourseFilter.getValue();
        if (selectedCourse != null && selectedCourse.getCourseId() != -1) {
            sectionList.addAll(sectionDAO.getSectionsByCourse(selectedCourse.getCourseId()));
        } else {
            sectionList.addAll(sectionDAO.getAllSections());
        }
    }

    private Callback<TableColumn<Section, Void>, TableCell<Section, Void>> createActionColumn() {
        return param -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnStudents = new Button("Students");
            private final Button btnDelete = new Button("Delete");
            private final javafx.scene.layout.HBox buttons = new javafx.scene.layout.HBox(5, btnEdit, btnStudents,
                    btnDelete);

            {
                btnEdit.setStyle("-fx-background-color: #00f3ff; -fx-text-fill: black; -fx-font-size: 10px;");
                btnStudents.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 10px;");
                btnDelete.setStyle("-fx-background-color: #ff3333; -fx-text-fill: white; -fx-font-size: 10px;");

                btnEdit.setOnAction(event -> handleEdit(getTableView().getItems().get(getIndex())));
                btnStudents.setOnAction(event -> handleManageStudents(getTableView().getItems().get(getIndex())));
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
    private void handleAdd() {
        isEditMode = false;
        selectedSection = null;
        lblFormTitle.setText("Add New Section");
        clearForm();
        showForm(true);
    }

    private void handleEdit(Section section) {
        isEditMode = true;
        selectedSection = section;
        lblFormTitle.setText("Edit Section");

        txtSectionName.setText(section.getName());

        // Select course
        for (Course c : cmbCourse.getItems()) {
            if (c.getCourseId() == section.getCourseId()) {
                cmbCourse.getSelectionModel().select(c);
                break;
            }
        }

        // Select teacher
        if (section.getTeacherId() != null) {
            for (Teacher t : cmbTeacher.getItems()) {
                if (t.getTeacherId() == section.getTeacherId()) {
                    cmbTeacher.getSelectionModel().select(t);
                    break;
                }
            }
        } else {
            cmbTeacher.getSelectionModel().clearSelection();
        }

        showForm(true);
    }

    private void handleManageStudents(Section section) {
        // Show dialog to add/remove students
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Manage Students - " + section.getName());
        dialog.setHeaderText("Select students for " + section.getName());

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        ListView<Student> listView = new ListView<>();
        listView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        // Load all students (or students enrolled in this course?)
        // Ideally, we show all students, and checking them enrolls them in the course +
        // section
        // Or we show students enrolled in the course, and checking them adds to section

        // Let's load all students for now to allow enrolling new students
        List<Student> allStudents = studentDAO.getAllStudents();
        listView.setItems(FXCollections.observableArrayList(allStudents));

        // Pre-select students already in this section
        List<Student> sectionStudents = sectionDAO.getStudentsInSection(section.getSectionId());
        for (Student s : sectionStudents) {
            for (Student allS : listView.getItems()) {
                if (allS.getStudentId() == s.getStudentId()) {
                    listView.getSelectionModel().select(allS);
                    break;
                }
            }
        }

        dialog.getDialogPane().setContent(listView);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                List<Student> selectedStudents = listView.getSelectionModel().getSelectedItems();

                // This is a bit inefficient but works for now:
                // 1. Remove all students from this section (set section_id = NULL)
                // 2. Add selected students

                // Better approach:
                // For each selected student, call addStudentToSection
                // For unselected students who were previously in section, call
                // removeStudentFromSection

                for (Student s : allStudents) {
                    boolean isSelected = selectedStudents.contains(s);
                    boolean wasIn = sectionStudents.stream().anyMatch(ss -> ss.getStudentId() == s.getStudentId());

                    if (isSelected && !wasIn) {
                        sectionDAO.addStudentToSection(s.getStudentId(), section.getSectionId());
                    } else if (!isSelected && wasIn) {
                        sectionDAO.removeStudentFromSection(s.getStudentId(), section.getSectionId());
                    }
                }
                loadSections();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void handleDelete(Section section) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Section");
        alert.setHeaderText("Are you sure you want to delete " + section.getName() + "?");
        alert.setContentText("Students in this section will be unassigned.");

        if (alert.showAndWait().get() == ButtonType.OK) {
            if (sectionDAO.deleteSection(section.getSectionId())) {
                loadSections();
            } else {
                showError("Failed to delete section.");
            }
        }
    }

    @FXML
    private void handleSave() {
        try {
            if (cmbCourse.getValue() == null || txtSectionName.getText().trim().isEmpty()) {
                showError("Course and Section Name are required.");
                return;
            }

            Section section = isEditMode ? selectedSection : new Section();
            section.setCourseId(cmbCourse.getValue().getCourseId());
            section.setName(txtSectionName.getText().trim());

            if (cmbTeacher.getValue() != null) {
                section.setTeacherId(cmbTeacher.getValue().getTeacherId());
            } else {
                section.setTeacherId(null);
            }

            boolean success;
            if (isEditMode) {
                success = sectionDAO.updateSection(section);
            } else {
                success = sectionDAO.addSection(section);
            }

            if (success) {
                showForm(false);
                loadSections();
            } else {
                showError("Failed to save section.");
            }
        } catch (Exception e) {
            showError("Error: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        showForm(false);
    }

    private void showForm(boolean show) {
        formContainer.setVisible(show);
        formContainer.setManaged(show);
        tableSections.setVisible(!show);
        tableSections.setManaged(!show);
        lblError.setVisible(false);
    }

    private void clearForm() {
        txtSectionName.clear();
        cmbCourse.getSelectionModel().clearSelection();
        cmbTeacher.getSelectionModel().clearSelection();
        lblError.setVisible(false);
    }

    private void showError(String message) {
        lblError.setText(message);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }
}
