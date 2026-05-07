package com.sms.dao;

import com.sms.model.Grade;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Grade entity
 */
public class GradeDAO {
    private final Connection connection;

    public GradeDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Add or update a grade
     */
    public boolean saveGrade(Grade grade) throws SQLException {
        // Check if grade already exists
        String checkSql = "SELECT grade_id FROM Grade WHERE student_id = ? AND course_id = ?";
        try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
            checkStmt.setInt(1, grade.getStudentId());
            checkStmt.setInt(2, grade.getCourseId());
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                // Update existing grade
                int gradeId = rs.getInt("grade_id");
                // Check if grade is already approved (locked)
                String checkStatusSql = "SELECT status FROM Grade WHERE grade_id = ?";
                try (PreparedStatement statusStmt = connection.prepareStatement(checkStatusSql)) {
                    statusStmt.setInt(1, gradeId);
                    ResultSet rsStatus = statusStmt.executeQuery();
                    if (rsStatus.next() && "APPROVED".equals(rsStatus.getString("status"))) {
                        throw new SQLException("Cannot edit approved grades - they are locked.");
                    }
                }

                String updateSql = "UPDATE Grade SET grade_value = ?, grade_points = ?, status = 'APPROVED' WHERE grade_id = ?";
                try (PreparedStatement updateStmt = connection.prepareStatement(updateSql)) {
                    updateStmt.setString(1, grade.getGradeValue());
                    updateStmt.setDouble(2, grade.getGradePoints());
                    updateStmt.setInt(3, gradeId);
                    return updateStmt.executeUpdate() > 0;
                }
            } else {
                // Insert new grade - Default to APPROVED as per user request (no approval
                // needed)
                String insertSql = "INSERT INTO Grade (student_id, course_id, grade_value, grade_points, status) VALUES (?, ?, ?, ?, 'APPROVED')";
                try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
                    insertStmt.setInt(1, grade.getStudentId());
                    insertStmt.setInt(2, grade.getCourseId());
                    insertStmt.setString(3, grade.getGradeValue());
                    insertStmt.setDouble(4, grade.getGradePoints());

                    int affectedRows = insertStmt.executeUpdate();
                    if (affectedRows > 0) {
                        try (Statement stmt = connection.createStatement();
                                ResultSet generatedKeys = stmt.executeQuery("SELECT last_insert_rowid()")) {
                            if (generatedKeys.next()) {
                                grade.setGradeId(generatedKeys.getInt(1));
                            }
                        }
                        return true;
                    }
                }
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error saving grade: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to save grade: " + e.getMessage(), e);
        }
    }

    /**
     * Delete a grade
     */
    public boolean deleteGrade(int gradeId) {
        String sql = "DELETE FROM Grade WHERE grade_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, gradeId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting grade: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get grades by student
     */
    public List<Grade> getGradesByStudent(int studentId) {
        List<Grade> grades = new ArrayList<>();
        String sql = "SELECT g.*, s.name as student_name, c.name as course_name, c.code as course_code, c.credits " +
                "FROM Grade g " +
                "JOIN Student s ON g.student_id = s.student_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "WHERE g.student_id = ? " +
                "ORDER BY c.code";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                grades.add(extractGradeFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting grades by student: " + e.getMessage());
        }
        return grades;
    }

    /**
     * Get grades by course
     */
    public List<Grade> getGradesByCourse(int courseId) {
        List<Grade> grades = new ArrayList<>();
        String sql = "SELECT g.*, s.name as student_name, c.name as course_name, c.code as course_code, c.credits " +
                "FROM Grade g " +
                "JOIN Student s ON g.student_id = s.student_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "WHERE g.course_id = ? " +
                "ORDER BY s.name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                grades.add(extractGradeFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting grades by course: " + e.getMessage());
        }
        return grades;
    }

    /**
     * Get grades by teacher
     */
    public List<Grade> getGradesByTeacher(int teacherId) {
        List<Grade> grades = new ArrayList<>();
        // Smarter query: include grades where teacher is linked via course OR section
        String sql = "SELECT DISTINCT g.*, s.name as student_name, c.name as course_name, c.code as course_code, c.credits "
                +
                "FROM Grade g " +
                "JOIN Student s ON g.student_id = s.student_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "LEFT JOIN Enrollment e ON g.student_id = e.student_id AND g.course_id = e.course_id " +
                "LEFT JOIN Section sec ON e.section_id = sec.section_id " +
                "WHERE c.teacher_id = ? OR sec.teacher_id = ? " +
                "ORDER BY s.name, c.code";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            pstmt.setInt(2, teacherId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                grades.add(extractGradeFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting grades by teacher: " + e.getMessage());
        }
        return grades;
    }

    /**
     * Get a specific grade
     */
    public Grade getGrade(int studentId, int courseId) {
        String sql = "SELECT g.*, s.name as student_name, c.name as course_name, c.code as course_code, c.credits " +
                "FROM Grade g " +
                "JOIN Student s ON g.student_id = s.student_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "WHERE g.student_id = ? AND g.course_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, courseId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractGradeFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting grade: " + e.getMessage());
        }
        return null;
    }

    /**
     * Calculate GPA for a student
     */
    public double calculateGPA(int studentId) {
        String sql = "SELECT SUM(g.grade_points * c.credits) as total_points, SUM(c.credits) as total_credits " +
                "FROM Grade g " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "WHERE g.student_id = ? AND g.status = 'APPROVED'";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                double totalPoints = rs.getDouble("total_points");
                int totalCredits = rs.getInt("total_credits");
                if (totalCredits > 0) {
                    return totalPoints / totalCredits;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error calculating GPA: " + e.getMessage());
        }
        return 0.0;
    }

    public boolean updateGradeStatus(int gradeId, String status) throws SQLException {
        String sql = "UPDATE Grade SET status = ? WHERE grade_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setInt(2, gradeId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public List<Grade> getPendingGrades() {
        List<Grade> grades = new ArrayList<>();
        String sql = "SELECT g.*, s.name as student_name, c.name as course_name, c.code as course_code, c.credits " +
                "FROM Grade g " +
                "JOIN Student s ON g.student_id = s.student_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "WHERE g.status = 'PENDING' " +
                "ORDER BY s.name, c.code";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                grades.add(extractGradeFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting pending grades: " + e.getMessage());
        }
        return grades;
    }

    /**
     * Get all grades
     */
    public List<Grade> getAllGrades() {
        List<Grade> grades = new ArrayList<>();
        String sql = "SELECT g.*, s.name as student_name, c.name as course_name, c.code as course_code, c.credits " +
                "FROM Grade g " +
                "JOIN Student s ON g.student_id = s.student_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "ORDER BY s.name, c.code";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                grades.add(extractGradeFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting all grades: " + e.getMessage());
        }
        return grades;
    }

    /**
     * Get counts of grades by status for a specific teacher
     */
    public java.util.Map<String, Integer> getGradeStatusCounts(int teacherId) {
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        counts.put("PENDING", 0);
        counts.put("APPROVED", 0);
        counts.put("REJECTED", 0);

        String sql = "SELECT g.status, COUNT(*) as count FROM Grade g " +
                "JOIN Enrollment e ON g.student_id = e.student_id AND g.course_id = e.course_id " +
                "LEFT JOIN Section sec ON e.section_id = sec.section_id " +
                "JOIN Course c ON g.course_id = c.course_id " +
                "WHERE c.teacher_id = ? OR sec.teacher_id = ? " +
                "GROUP BY g.status";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            pstmt.setInt(2, teacherId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getInt("count"));
            }
        } catch (SQLException e) {
            System.err.println("Error getting grade status counts: " + e.getMessage());
        }
        return counts;
    }

    /**
     * Extract Grade object from ResultSet
     */
    private Grade extractGradeFromResultSet(ResultSet rs) throws SQLException {
        Grade grade = new Grade();
        grade.setGradeId(rs.getInt("grade_id"));
        grade.setStudentId(rs.getInt("student_id"));
        grade.setCourseId(rs.getInt("course_id"));
        grade.setGradeValue(rs.getString("grade_value"));
        grade.setGradePoints(rs.getDouble("grade_points"));
        grade.setStatus(rs.getString("status"));

        // Set display fields if available
        try {
            grade.setStudentName(rs.getString("student_name"));
            grade.setCourseName(rs.getString("course_name"));
            grade.setCourseCode(rs.getString("course_code"));
            grade.setCredits(rs.getInt("credits"));
        } catch (SQLException e) {
            // Fields not available in this query
        }

        return grade;
    }
}
