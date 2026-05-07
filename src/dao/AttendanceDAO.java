package com.sms.dao;

import com.sms.model.Attendance;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Attendance entity
 */
public class AttendanceDAO {
    private final Connection connection;

    public AttendanceDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Mark attendance
     */
    public boolean markAttendance(Attendance attendance) throws SQLException {
        // First check if attendance already exists for this date
        String checkSql = "SELECT attendance_id FROM Attendance WHERE student_id = ? AND course_id = ? AND date = ?";
        try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
            checkStmt.setInt(1, attendance.getStudentId());
            checkStmt.setInt(2, attendance.getCourseId());
            checkStmt.setString(3, attendance.getDate().toString());
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                // Update existing attendance
                int attendanceId = rs.getInt("attendance_id");
                String updateSql = "UPDATE Attendance SET status = ? WHERE attendance_id = ?";
                try (PreparedStatement updateStmt = connection.prepareStatement(updateSql)) {
                    updateStmt.setString(1, attendance.getStatus());
                    updateStmt.setInt(2, attendanceId);
                    return updateStmt.executeUpdate() > 0;
                }
            } else {
                // Insert new attendance
                String insertSql = "INSERT INTO Attendance (student_id, course_id, date, status) VALUES (?, ?, ?, ?)";
                try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
                    insertStmt.setInt(1, attendance.getStudentId());
                    insertStmt.setInt(2, attendance.getCourseId());
                    insertStmt.setString(3, attendance.getDate().toString());
                    insertStmt.setString(4, attendance.getStatus());

                    int affectedRows = insertStmt.executeUpdate();
                    if (affectedRows > 0) {
                        try (Statement stmt = connection.createStatement();
                                ResultSet generatedKeys = stmt.executeQuery("SELECT last_insert_rowid()")) {
                            if (generatedKeys.next()) {
                                attendance.setAttendanceId(generatedKeys.getInt(1));
                            }
                        }
                        return true;
                    }
                }
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error marking attendance: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to mark attendance: " + e.getMessage(), e);
        }
    }

    /**
     * Get attendance by student and course
     */
    public List<Attendance> getAttendanceByStudentAndCourse(int studentId, int courseId) {
        List<Attendance> attendanceList = new ArrayList<>();
        String sql = "SELECT a.*, s.name as student_name, c.name as course_name " +
                "FROM Attendance a " +
                "JOIN Student s ON a.student_id = s.student_id " +
                "JOIN Course c ON a.course_id = c.course_id " +
                "WHERE a.student_id = ? AND a.course_id = ? " +
                "ORDER BY a.date DESC";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, courseId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                attendanceList.add(extractAttendanceFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting attendance: " + e.getMessage());
        }
        return attendanceList;
    }

    /**
     * Get all attendance records for a student
     */
    public List<Attendance> getAttendanceByStudent(int studentId) {
        List<Attendance> attendanceList = new ArrayList<>();
        String sql = "SELECT a.*, s.name as student_name, c.name as course_name " +
                "FROM Attendance a " +
                "JOIN Student s ON a.student_id = s.student_id " +
                "JOIN Course c ON a.course_id = c.course_id " +
                "WHERE a.student_id = ? " +
                "ORDER BY a.date DESC";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                attendanceList.add(extractAttendanceFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting attendance by student: " + e.getMessage());
        }
        return attendanceList;
    }

    /**
     * Get attendance by date
     */
    public List<Attendance> getAttendanceByDate(LocalDate date) {
        List<Attendance> attendanceList = new ArrayList<>();
        String sql = "SELECT a.*, s.name as student_name, c.name as course_name " +
                "FROM Attendance a " +
                "JOIN Student s ON a.student_id = s.student_id " +
                "JOIN Course c ON a.course_id = c.course_id " +
                "WHERE a.date = ? " +
                "ORDER BY c.name, s.name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, date.toString());
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                attendanceList.add(extractAttendanceFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting attendance by date: " + e.getMessage());
        }
        return attendanceList;
    }

    /**
     * Get attendance by course for a specific date
     */
    public List<Attendance> getAttendanceByCourseAndDate(int courseId, LocalDate date) {
        List<Attendance> attendanceList = new ArrayList<>();
        String sql = "SELECT a.*, s.name as student_name, c.name as course_name " +
                "FROM Attendance a " +
                "JOIN Student s ON a.student_id = s.student_id " +
                "JOIN Course c ON a.course_id = c.course_id " +
                "WHERE a.course_id = ? AND a.date = ? " +
                "ORDER BY s.name";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            pstmt.setString(2, date.toString());
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                attendanceList.add(extractAttendanceFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting attendance by course and date: " + e.getMessage());
        }
        return attendanceList;
    }

    /**
     * Get attendance report for a student in a course
     */
    public double getAttendancePercentage(int studentId, int courseId) {
        String sql = "SELECT " +
                "COUNT(*) as total, " +
                "SUM(CASE WHEN status = 'PRESENT' THEN 1 ELSE 0 END) as present " +
                "FROM Attendance " +
                "WHERE student_id = ? AND course_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, courseId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int total = rs.getInt("total");
                int present = rs.getInt("present");
                if (total > 0) {
                    return (present * 100.0) / total;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error calculating attendance percentage: " + e.getMessage());
        }
        return 0.0;
    }

    /**
     * Delete attendance record
     */
    public boolean deleteAttendance(int attendanceId) {
        String sql = "DELETE FROM Attendance WHERE attendance_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, attendanceId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting attendance: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get count of courses that have had attendance marked today
     */
    public int getMarkedCourseCountToday() {
        String sql = "SELECT COUNT(DISTINCT course_id) FROM Attendance WHERE date = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, LocalDate.now().toString());
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error getting today's marked course count: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Check if attendance has been marked for a specific course today
     */
    public boolean isAttendanceMarkedForCourse(int courseId, LocalDate date) {
        String sql = "SELECT COUNT(*) FROM Attendance WHERE course_id = ? AND date = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            pstmt.setString(2, date.toString());
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error checking if attendance marked: " + e.getMessage());
        }
        return false;
    }

    /**
     * Extract Attendance object from ResultSet
     */
    private Attendance extractAttendanceFromResultSet(ResultSet rs) throws SQLException {
        Attendance attendance = new Attendance();
        attendance.setAttendanceId(rs.getInt("attendance_id"));
        attendance.setStudentId(rs.getInt("student_id"));
        attendance.setCourseId(rs.getInt("course_id"));
        attendance.setDate(LocalDate.parse(rs.getString("date")));
        attendance.setStatus(rs.getString("status"));

        // Set display fields if available
        try {
            attendance.setStudentName(rs.getString("student_name"));
            attendance.setCourseName(rs.getString("course_name"));
        } catch (SQLException e) {
            // Fields not available in this query
        }

        return attendance;
    }
}
