package com.sms.dao;

import com.sms.model.Enrollment;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Enrollment entity
 */
public class EnrollmentDAO {
    private final Connection connection;

    public EnrollmentDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Add a new enrollment
     */
    public boolean addEnrollment(Enrollment enrollment) throws SQLException {
        String sql = "INSERT INTO Enrollment (student_id, course_id, status, enrollment_date) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, enrollment.getStudentId());
            pstmt.setInt(2, enrollment.getCourseId());
            pstmt.setString(3, enrollment.getStatus());
            pstmt.setString(4, enrollment.getEnrollmentDate().toString());

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (Statement stmt = connection.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        enrollment.setEnrollmentId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error adding enrollment: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to add enrollment: " + e.getMessage(), e);
        }
    }

    /**
     * Update enrollment status
     */
    public boolean updateEnrollmentStatus(int enrollmentId, String status) throws SQLException {
        String sql = "UPDATE Enrollment SET status = ? WHERE enrollment_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setInt(2, enrollmentId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating enrollment: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to update enrollment status: " + e.getMessage(), e);
        }
    }

    /**
     * Delete an enrollment
     */
    public boolean deleteEnrollment(int enrollmentId) {
        String sql = "DELETE FROM Enrollment WHERE enrollment_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, enrollmentId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting enrollment: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get all enrollments
     */
    public List<Enrollment> getAllEnrollments() {
        List<Enrollment> enrollments = new ArrayList<>();
        String sql = "SELECT e.*, s.name as student_name, c.name as course_name, c.code as course_code " +
                "FROM Enrollment e " +
                "JOIN Student s ON e.student_id = s.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "ORDER BY e.enrollment_date DESC";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                enrollments.add(extractEnrollmentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting all enrollments: " + e.getMessage());
        }
        return enrollments;
    }

    /**
     * Get enrollments by student
     */
    public List<Enrollment> getEnrollmentsByStudent(int studentId) {
        List<Enrollment> enrollments = new ArrayList<>();
        String sql = "SELECT e.*, s.name as student_name, c.name as course_name, c.code as course_code, " +
                "t.name as teacher_name, t.specialization as teacher_specialization " +
                "FROM Enrollment e " +
                "JOIN Student s ON e.student_id = s.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "LEFT JOIN Teacher t ON c.teacher_id = t.teacher_id " +
                "WHERE e.student_id = ? " +
                "ORDER BY e.enrollment_date DESC";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                enrollments.add(extractEnrollmentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting enrollments by student: " + e.getMessage());
        }
        return enrollments;
    }

    /**
     * Get enrollments by course
     */
    public List<Enrollment> getEnrollmentsByCourse(int courseId) {
        List<Enrollment> enrollments = new ArrayList<>();
        String sql = "SELECT e.*, s.name as student_name, c.name as course_name, c.code as course_code " +
                "FROM Enrollment e " +
                "JOIN Student s ON e.student_id = s.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "WHERE e.course_id = ? " +
                "ORDER BY s.name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                enrollments.add(extractEnrollmentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting enrollments by course: " + e.getMessage());
        }
        return enrollments;
    }

    /**
     * Get enrollments for a course filtered by a specific teacher (via Section or
     * Course)
     */
    public List<Enrollment> getEnrollmentsByCourseAndTeacher(int courseId, int teacherId) {
        List<Enrollment> enrollments = new ArrayList<>();
        // Smarter query: check if teacher is course lead OR section lead
        String sql = "SELECT e.*, s.name as student_name, c.name as course_name, c.code as course_code " +
                "FROM Enrollment e " +
                "JOIN Student s ON e.student_id = s.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "LEFT JOIN Section sec ON e.section_id = sec.section_id " +
                "WHERE e.course_id = ? AND (c.teacher_id = ? OR sec.teacher_id = ?) " +
                "ORDER BY s.name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            pstmt.setInt(2, teacherId);
            pstmt.setInt(3, teacherId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                enrollments.add(extractEnrollmentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting enrollments by course and teacher: " + e.getMessage());
        }
        return enrollments;
    }

    /**
     * Check if student is already enrolled in a course
     */
    public boolean isStudentEnrolled(int studentId, int courseId) {
        String sql = "SELECT COUNT(*) FROM Enrollment WHERE student_id = ? AND course_id = ? AND status = 'ENROLLED'";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, courseId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error checking enrollment: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get enrollment by student and course
     */
    public Enrollment getEnrollment(int studentId, int courseId) {
        String sql = "SELECT e.*, s.name as student_name, c.name as course_name, c.code as course_code " +
                "FROM Enrollment e " +
                "JOIN Student s ON e.student_id = s.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "WHERE e.student_id = ? AND e.course_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, courseId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractEnrollmentFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting enrollment: " + e.getMessage());
        }
        return null;
    }

    /**
     * Extract Enrollment object from ResultSet
     */
    private Enrollment extractEnrollmentFromResultSet(ResultSet rs) throws SQLException {
        Enrollment enrollment = new Enrollment();
        enrollment.setEnrollmentId(rs.getInt("enrollment_id"));
        enrollment.setStudentId(rs.getInt("student_id"));
        enrollment.setCourseId(rs.getInt("course_id"));
        enrollment.setStatus(rs.getString("status"));
        enrollment.setEnrollmentDate(LocalDate.parse(rs.getString("enrollment_date")));

        // Set display fields if available
        try {
            enrollment.setStudentName(rs.getString("student_name"));
            enrollment.setCourseName(rs.getString("course_name"));
            enrollment.setCourseCode(rs.getString("course_code"));

            // Integrated Teacher logic: fetch teacher details if available
            try {
                enrollment.setTeacherName(rs.getString("teacher_name"));
                enrollment.setTeacherSpecialization(rs.getString("teacher_specialization"));
            } catch (SQLException e) {
                // Fields might not be in all queries
            }
        } catch (SQLException e) {
            // Fields not available in this query
        }

        return enrollment;
    }
}
