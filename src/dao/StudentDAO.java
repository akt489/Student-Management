package com.sms.dao;

import com.sms.model.Student;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Student entity
 */
public class StudentDAO {
    private final Connection connection;

    public StudentDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Add a new student
     */
    public boolean addStudent(Student student) throws SQLException {
        String sql = "INSERT INTO Student (name, email, phone, program, enrollment_year, user_id, section) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, student.getName());
            pstmt.setString(2, student.getEmail());
            pstmt.setString(3, student.getPhone());
            pstmt.setString(4, student.getProgram());
            pstmt.setInt(5, student.getEnrollmentYear());
            if (student.getUserId() > 0) {
                pstmt.setInt(6, student.getUserId());
            } else {
                pstmt.setNull(6, Types.INTEGER);
            }
            pstmt.setString(7, student.getSection());

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (Statement stmt = connection.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        student.setStudentId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error adding student: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to add student: " + e.getMessage(), e);
        }
    }

    /**
     * Update an existing student
     */
    public boolean updateStudent(Student student) throws SQLException {
        String sql = "UPDATE Student SET name = ?, email = ?, phone = ?, program = ?, enrollment_year = ?, section = ? WHERE student_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, student.getName());
            pstmt.setString(2, student.getEmail());
            pstmt.setString(3, student.getPhone());
            pstmt.setString(4, student.getProgram());
            pstmt.setInt(5, student.getEnrollmentYear());
            pstmt.setString(6, student.getSection());
            pstmt.setInt(7, student.getStudentId());

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating student: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to update student: " + e.getMessage(), e);
        }
    }

    /**
     * Delete a student by ID
     */
    public boolean deleteStudent(int studentId) {
        String sql = "DELETE FROM Student WHERE student_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting student: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get a student by ID
     */
    public Student getStudent(int studentId) {
        String sql = "SELECT * FROM Student WHERE student_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractStudentFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting student: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get a student by User ID
     */
    public Student getStudentByUserId(int userId) {
        String sql = "SELECT * FROM Student WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractStudentFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting student by user id: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get all students
     */
    public List<Student> getAllStudents() {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT * FROM Student ORDER BY name";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                students.add(extractStudentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting all students: " + e.getMessage());
        }
        return students;
    }

    /**
     * Get students by teacher ID (enrolled in teacher's courses)
     */
    public List<Student> getStudentsByTeacher(int teacherId) {
        List<Student> students = new ArrayList<>();
        // Smarter query: check if teacher is assigned to the course OR the specific
        // section
        String sql = "SELECT DISTINCT s.* FROM Student s " +
                "JOIN Enrollment e ON s.student_id = e.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "LEFT JOIN Section sec ON e.section_id = sec.section_id " +
                "WHERE c.teacher_id = ? OR sec.teacher_id = ? " +
                "ORDER BY s.name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            pstmt.setInt(2, teacherId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                students.add(extractStudentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting students by teacher: " + e.getMessage());
        }
        return students;
    }

    /**
     * Search students by name or email
     */
    public List<Student> searchStudents(String keyword) {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT * FROM Student WHERE name LIKE ? OR email LIKE ? ORDER BY name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            String searchPattern = "%" + keyword + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);

            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                students.add(extractStudentFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error searching students: " + e.getMessage());
        }
        return students;
    }

    /**
     * Check if email already exists
     */
    public boolean emailExists(String email, int excludeStudentId) {
        String sql = "SELECT COUNT(*) FROM Student WHERE email = ? AND student_id != ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, email);
            pstmt.setInt(2, excludeStudentId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error checking email: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get total student count
     */
    public int getStudentCount() {
        String sql = "SELECT COUNT(*) FROM Student";
        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error getting student count: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Extract Student object from ResultSet
     */
    private Student extractStudentFromResultSet(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setStudentId(rs.getInt("student_id"));
        student.setName(rs.getString("name"));
        student.setEmail(rs.getString("email"));
        student.setPhone(rs.getString("phone"));
        student.setProgram(rs.getString("program"));
        student.setEnrollmentYear(rs.getInt("enrollment_year"));
        student.setUserId(rs.getInt("user_id"));

        // Check if section column exists
        try {
            student.setSection(rs.getString("section"));
        } catch (SQLException e) {
            // Column might not exist yet if migration failed or old DB
        }

        return student;
    }
}
