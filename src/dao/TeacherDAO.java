package com.sms.dao;

import com.sms.model.Teacher;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Teacher entity
 */
public class TeacherDAO {
    private final Connection connection;

    public TeacherDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Add a new teacher
     */
    public boolean addTeacher(Teacher teacher) throws SQLException {
        String sql = "INSERT INTO Teacher (name, email, phone, department, specialization, max_load, user_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, teacher.getName());
            pstmt.setString(2, teacher.getEmail());
            pstmt.setString(3, teacher.getPhone());
            pstmt.setString(4, teacher.getDepartment());
            pstmt.setString(5, teacher.getSpecialization());
            pstmt.setInt(6, teacher.getMaxLoad());
            if (teacher.getUserId() > 0) {
                pstmt.setInt(7, teacher.getUserId());
            } else {
                pstmt.setNull(7, Types.INTEGER);
            }

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (Statement stmt = connection.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        teacher.setTeacherId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error adding teacher: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to add teacher: " + e.getMessage(), e);
        }
    }

    /**
     * Update an existing teacher
     */
    public boolean updateTeacher(Teacher teacher) throws SQLException {
        String sql = "UPDATE Teacher SET name = ?, email = ?, phone = ?, department = ?, specialization = ?, max_load = ? WHERE teacher_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, teacher.getName());
            pstmt.setString(2, teacher.getEmail());
            pstmt.setString(3, teacher.getPhone());
            pstmt.setString(4, teacher.getDepartment());
            pstmt.setString(5, teacher.getSpecialization());
            pstmt.setInt(6, teacher.getMaxLoad());
            pstmt.setInt(7, teacher.getTeacherId());

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating teacher: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to update teacher: " + e.getMessage(), e);
        }
    }

    /**
     * Delete a teacher by ID
     */
    public boolean deleteTeacher(int teacherId) {
        String sql = "DELETE FROM Teacher WHERE teacher_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting teacher: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get a teacher by ID
     */
    public Teacher getTeacher(int teacherId) {
        String sql = "SELECT * FROM Teacher WHERE teacher_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractTeacherFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting teacher: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get a teacher by User ID
     */
    public Teacher getTeacherByUserId(int userId) {
        String sql = "SELECT * FROM Teacher WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractTeacherFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting teacher by user id: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get all teachers
     */
    public List<Teacher> getAllTeachers() {
        List<Teacher> teachers = new ArrayList<>();
        String sql = "SELECT * FROM Teacher ORDER BY name";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                teachers.add(extractTeacherFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting all teachers: " + e.getMessage());
        }
        return teachers;
    }

    /**
     * Search teachers by name or email
     */
    public List<Teacher> searchTeachers(String keyword) {
        List<Teacher> teachers = new ArrayList<>();
        String sql = "SELECT * FROM Teacher WHERE name LIKE ? OR email LIKE ? ORDER BY name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            String searchPattern = "%" + keyword + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);

            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                teachers.add(extractTeacherFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error searching teachers: " + e.getMessage());
        }
        return teachers;
    }

    /**
     * Extract Teacher object from ResultSet
     */
    private Teacher extractTeacherFromResultSet(ResultSet rs) throws SQLException {
        Teacher teacher = new Teacher();
        teacher.setTeacherId(rs.getInt("teacher_id"));
        teacher.setName(rs.getString("name"));
        teacher.setEmail(rs.getString("email"));
        teacher.setPhone(rs.getString("phone"));
        teacher.setDepartment(rs.getString("department"));
        teacher.setSpecialization(rs.getString("specialization"));
        teacher.setMaxLoad(rs.getInt("max_load"));
        teacher.setUserId(rs.getInt("user_id"));
        return teacher;
    }

    /**
     * Get the current count of courses a teacher is assigned to
     */
    public int getTeacherLoad(int teacherId) {
        String sql = "SELECT COUNT(*) FROM Section WHERE teacher_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error getting teacher load: " + e.getMessage());
        }
        return 0;
    }
}
