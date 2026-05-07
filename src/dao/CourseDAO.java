package com.sms.dao;

import com.sms.model.Course;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Course entity
 */
public class CourseDAO {
    private final Connection connection;

    public CourseDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Add a new course
     */
    public boolean addCourse(Course course) throws SQLException {
        String sql = "INSERT INTO Course (code, name, credits, schedule, teacher_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, course.getCode());
            pstmt.setString(2, course.getName());
            pstmt.setInt(3, course.getCredits());
            pstmt.setString(4, course.getSchedule());
            if (course.getTeacherId() != null) {
                pstmt.setInt(5, course.getTeacherId());
            } else {
                pstmt.setNull(5, java.sql.Types.INTEGER);
            }

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (Statement stmt = connection.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        course.setCourseId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error adding course: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to add course: " + e.getMessage(), e);
        }
    }

    /**
     * Update an existing course
     */
    public boolean updateCourse(Course course) throws SQLException {
        String sql = "UPDATE Course SET code = ?, name = ?, credits = ?, schedule = ?, teacher_id = ? WHERE course_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, course.getCode());
            pstmt.setString(2, course.getName());
            pstmt.setInt(3, course.getCredits());
            pstmt.setString(4, course.getSchedule());
            if (course.getTeacherId() != null) {
                pstmt.setInt(5, course.getTeacherId());
            } else {
                pstmt.setNull(5, java.sql.Types.INTEGER);
            }
            pstmt.setInt(6, course.getCourseId());

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating course: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to update course: " + e.getMessage(), e);
        }
    }

    /**
     * Delete a course by ID
     */
    public boolean deleteCourse(int courseId) {
        String sql = "DELETE FROM Course WHERE course_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting course: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get a course by ID
     */
    public Course getCourse(int courseId) {
        String sql = "SELECT * FROM Course WHERE course_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractCourseFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting course: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get all courses
     */
    public List<Course> getAllCourses() {
        List<Course> courses = new ArrayList<>();
        String sql = "SELECT c.*, t.name as teacher_name FROM Course c LEFT JOIN Teacher t ON c.teacher_id = t.teacher_id ORDER BY c.code";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                courses.add(extractCourseFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting all courses: " + e.getMessage());
        }
        return courses;
    }

    /**
     * Search courses by code or name
     */
    public List<Course> searchCourses(String keyword) {
        List<Course> courses = new ArrayList<>();
        String sql = "SELECT c.*, t.name as teacher_name FROM Course c LEFT JOIN Teacher t ON c.teacher_id = t.teacher_id WHERE c.code LIKE ? OR c.name LIKE ? ORDER BY c.code";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            String searchPattern = "%" + keyword + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);

            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                courses.add(extractCourseFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error searching courses: " + e.getMessage());
        }
        return courses;
    }

    /**
     * Check if course code already exists
     */
    public boolean codeExists(String code, int excludeCourseId) {
        String sql = "SELECT COUNT(*) FROM Course WHERE code = ? AND course_id != ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, code);
            pstmt.setInt(2, excludeCourseId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error checking course code: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get total course count
     */
    public int getCourseCount() {
        String sql = "SELECT COUNT(*) FROM Course";
        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error getting course count: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Get courses by teacher ID
     */
    public List<Course> getCoursesByTeacher(int teacherId) {
        List<Course> courses = new ArrayList<>();
        // Smarter query: include courses where the teacher is assigned to the course OR
        // any section of it
        String sql = "SELECT DISTINCT c.*, t.name as teacher_name FROM Course c " +
                "LEFT JOIN Teacher t ON c.teacher_id = t.teacher_id " +
                "LEFT JOIN Section s ON c.course_id = s.course_id " +
                "WHERE c.teacher_id = ? OR s.teacher_id = ? " +
                "ORDER BY c.code";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            pstmt.setInt(2, teacherId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                courses.add(extractCourseFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting courses by teacher: " + e.getMessage());
        }
        return courses;
    }

    /**
     * Extract Course object from ResultSet
     */
    private Course extractCourseFromResultSet(ResultSet rs) throws SQLException {
        Course course = new Course();
        course.setCourseId(rs.getInt("course_id"));
        course.setCode(rs.getString("code"));
        course.setName(rs.getString("name"));
        course.setCredits(rs.getInt("credits"));
        course.setSchedule(rs.getString("schedule"));

        // Handle teacher relationship
        int teacherId = rs.getInt("teacher_id");
        if (!rs.wasNull()) {
            course.setTeacherId(teacherId);
        }

        String teacherName = rs.getString("teacher_name");
        if (teacherName != null) {
            course.setTeacherName(teacherName);
        }

        return course;
    }
}
