package com.sms.controller;

import com.sms.dao.*;
import com.sms.model.*;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;

import java.util.List;
import java.util.stream.Collectors;

public class ReportController {
    @FXML
    private TextArea txtReportOutput;

    private StudentDAO studentDAO;
    private CourseDAO courseDAO;
    private EnrollmentDAO enrollmentDAO;
    private AttendanceDAO attendanceDAO;
    private GradeDAO gradeDAO;

    @FXML
    public void initialize() {
        studentDAO = new StudentDAO();
        courseDAO = new CourseDAO();
        enrollmentDAO = new EnrollmentDAO();
        attendanceDAO = new AttendanceDAO();
        gradeDAO = new GradeDAO();

        txtReportOutput.setText("Select a report type above to generate reports.");
    }

    @FXML
    private void generateStudentDirectory() {
        try {
            List<Student> students = studentDAO.getAllStudents();
            StringBuilder sb = new StringBuilder();
            sb.append("=== STUDENT DIRECTORY ===\n");
            sb.append("Total Students: ").append(students.size()).append("\n\n");
            sb.append(String.format("%-5s %-20s %-25s %-15s %-20s\n", "ID", "Name", "Email", "Phone", "Program"));
            sb.append("-".repeat(90)).append("\n");

            for (Student s : students) {
                sb.append(String.format("%-5d %-20s %-25s %-15s %-20s\n",
                        s.getStudentId(),
                        truncate(s.getName(), 20),
                        truncate(s.getEmail(), 25),
                        truncate(s.getPhone(), 15),
                        truncate(s.getProgram(), 20)));
            }

            txtReportOutput.setText(sb.toString());
        } catch (Exception e) {
            txtReportOutput.setText("Error generating report: " + e.getMessage());
        }
    }

    @FXML
    private void generateCourseEnrollment() {
        try {
            List<Course> courses = courseDAO.getAllCourses();
            List<Enrollment> enrollments = enrollmentDAO.getAllEnrollments();

            StringBuilder sb = new StringBuilder();
            sb.append("=== COURSE ENROLLMENT REPORT ===\n\n");

            for (Course c : courses) {
                long count = enrollments.stream()
                        .filter(e -> e.getCourseId() == c.getCourseId() && "ENROLLED".equals(e.getStatus()))
                        .count();

                sb.append("Course: ").append(c.getCode()).append(" - ").append(c.getName()).append("\n");
                sb.append("Credits: ").append(c.getCredits()).append("\n");
                sb.append("Enrolled Students: ").append(count).append("\n");
                sb.append("-".repeat(40)).append("\n");
            }

            txtReportOutput.setText(sb.toString());
        } catch (Exception e) {
            txtReportOutput.setText("Error generating report: " + e.getMessage());
        }
    }

    @FXML
    private void generateAttendanceReport() {
        try {
            List<Student> students = studentDAO.getAllStudents();
            List<Course> courses = courseDAO.getAllCourses();

            StringBuilder sb = new StringBuilder();
            sb.append("=== ATTENDANCE SUMMARY ===\n\n");

            for (Student s : students) {
                sb.append("Student: ").append(s.getName()).append("\n");
                boolean hasEnrollments = false;

                for (Course c : courses) {
                    if (enrollmentDAO.isStudentEnrolled(s.getStudentId(), c.getCourseId())) {
                        hasEnrollments = true;
                        double percentage = attendanceDAO.getAttendancePercentage(s.getStudentId(), c.getCourseId());
                        sb.append(String.format("  - %s: %.1f%%\n", c.getCode(), percentage));
                    }
                }

                if (!hasEnrollments) {
                    sb.append("  (No active enrollments)\n");
                }
                sb.append("\n");
            }

            txtReportOutput.setText(sb.toString());
        } catch (Exception e) {
            txtReportOutput.setText("Error generating report: " + e.getMessage());
        }
    }

    @FXML
    private void generateGradeTranscript() {
        try {
            List<Student> students = studentDAO.getAllStudents();
            List<Grade> allGrades = gradeDAO.getAllGrades();

            StringBuilder sb = new StringBuilder();
            sb.append("=== GRADE TRANSCRIPTS ===\n\n");

            for (Student s : students) {
                List<Grade> studentGrades = allGrades.stream()
                        .filter(g -> g.getStudentId() == s.getStudentId() && "APPROVED".equals(g.getStatus()))
                        .collect(Collectors.toList());

                if (studentGrades.isEmpty())
                    continue;

                sb.append("Student: ").append(s.getName()).append(" (ID: ").append(s.getStudentId()).append(")\n");
                sb.append(String.format("%-15s %-30s %-10s %-10s\n", "Code", "Course", "Grade", "Points"));
                sb.append("-".repeat(70)).append("\n");

                double totalPoints = 0;
                int totalCredits = 0;

                for (Grade g : studentGrades) {
                    sb.append(String.format("%-15s %-30s %-10s %-10.2f\n",
                            g.getCourseCode(),
                            truncate(g.getCourseName(), 30),
                            g.getGradeValue(),
                            g.getGradePoints()));

                    totalPoints += g.getGradePoints() * g.getCredits();
                    totalCredits += g.getCredits();
                }

                if (totalCredits > 0) {
                    double gpa = totalPoints / totalCredits;
                    sb.append(String.format("\nGPA: %.2f\n", gpa));
                }
                sb.append("=".repeat(70)).append("\n\n");
            }

            txtReportOutput.setText(sb.toString());
        } catch (Exception e) {
            txtReportOutput.setText("Error generating report: " + e.getMessage());
        }
    }

    private String truncate(String str, int len) {
        if (str == null)
            return "";
        if (str.length() <= len)
            return str;
        return str.substring(0, len - 3) + "...";
    }
}
