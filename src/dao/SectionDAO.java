package com.sms.dao;

import com.sms.model.Section;
import com.sms.model.Student;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SectionDAO {
    private final Connection connection;

    public SectionDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    public boolean addSection(Section section) throws SQLException {
        String sql = "INSERT INTO Section (course_id, teacher_id, name) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, section.getCourseId());
            if (section.getTeacherId() != null) {
                pstmt.setInt(2, section.getTeacherId());
            } else {
                pstmt.setNull(2, Types.INTEGER);
            }
            pstmt.setString(3, section.getName());

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (Statement stmt = connection.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        section.setSectionId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        }
    }

    public boolean updateSection(Section section) throws SQLException {
        String sql = "UPDATE Section SET course_id = ?, teacher_id = ?, name = ? WHERE section_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, section.getCourseId());
            if (section.getTeacherId() != null) {
                pstmt.setInt(2, section.getTeacherId());
            } else {
                pstmt.setNull(2, Types.INTEGER);
            }
            pstmt.setString(3, section.getName());
            pstmt.setInt(4, section.getSectionId());

            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean deleteSection(int sectionId) {
        String sql = "DELETE FROM Section WHERE section_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, sectionId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting section: " + e.getMessage());
            return false;
        }
    }

    public List<Section> getSectionsByCourse(int courseId) {
        List<Section> sections = new ArrayList<>();
        String sql = "SELECT s.*, c.name as course_name, t.name as teacher_name, " +
                "(SELECT COUNT(*) FROM Enrollment e WHERE e.section_id = s.section_id) as student_count " +
                "FROM Section s " +
                "JOIN Course c ON s.course_id = c.course_id " +
                "LEFT JOIN Teacher t ON s.teacher_id = t.teacher_id " +
                "WHERE s.course_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                sections.add(extractSectionFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting sections by course: " + e.getMessage());
        }
        return sections;
    }

    public List<Section> getAllSections() {
        List<Section> sections = new ArrayList<>();
        String sql = "SELECT s.*, c.name as course_name, t.name as teacher_name, " +
                "(SELECT COUNT(*) FROM Enrollment e WHERE e.section_id = s.section_id) as student_count " +
                "FROM Section s " +
                "JOIN Course c ON s.course_id = c.course_id " +
                "LEFT JOIN Teacher t ON s.teacher_id = t.teacher_id " +
                "ORDER BY c.name, s.name";

        try (Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                sections.add(extractSectionFromResultSet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error getting all sections: " + e.getMessage());
        }
        return sections;
    }

    public boolean addStudentToSection(int studentId, int sectionId) {
        // First check if student is enrolled in the course of this section
        // If not, enroll them. If yes, update the enrollment with section_id.

        // Get course_id for the section
        int courseId = getCourseIdBySectionId(sectionId);
        if (courseId == -1)
            return false;

        String checkEnrollment = "SELECT enrollment_id FROM Enrollment WHERE student_id = ? AND course_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(checkEnrollment)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, courseId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // Update existing enrollment
                String update = "UPDATE Enrollment SET section_id = ? WHERE enrollment_id = ?";
                try (PreparedStatement updateStmt = connection.prepareStatement(update)) {
                    updateStmt.setInt(1, sectionId);
                    updateStmt.setInt(2, rs.getInt("enrollment_id"));
                    return updateStmt.executeUpdate() > 0;
                }
            } else {
                // Create new enrollment
                String insert = "INSERT INTO Enrollment (student_id, course_id, section_id, status, enrollment_date) VALUES (?, ?, ?, 'ENROLLED', CURRENT_DATE)";
                try (PreparedStatement insertStmt = connection.prepareStatement(insert)) {
                    insertStmt.setInt(1, studentId);
                    insertStmt.setInt(2, courseId);
                    insertStmt.setInt(3, sectionId);
                    return insertStmt.executeUpdate() > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error adding student to section: " + e.getMessage());
            return false;
        }
    }

    public boolean removeStudentFromSection(int studentId, int sectionId) {
        // Just set section_id to NULL, keep enrollment
        String sql = "UPDATE Enrollment SET section_id = NULL WHERE student_id = ? AND section_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, sectionId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error removing student from section: " + e.getMessage());
            return false;
        }
    }

    public List<Student> getStudentsInSection(int sectionId) {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT s.* FROM Student s " +
                "JOIN Enrollment e ON s.student_id = e.student_id " +
                "WHERE e.section_id = ? " +
                "ORDER BY s.name";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, sectionId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Student student = new Student();
                student.setStudentId(rs.getInt("student_id"));
                student.setName(rs.getString("name"));
                student.setEmail(rs.getString("email"));
                // ... populate other fields if needed
                students.add(student);
            }
        } catch (SQLException e) {
            System.err.println("Error getting students in section: " + e.getMessage());
        }
        return students;
    }

    private int getCourseIdBySectionId(int sectionId) {
        String sql = "SELECT course_id FROM Section WHERE section_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, sectionId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("course_id");
            }
        } catch (SQLException e) {
            System.err.println("Error getting course id: " + e.getMessage());
        }
        return -1;
    }

    private Section extractSectionFromResultSet(ResultSet rs) throws SQLException {
        Section section = new Section();
        section.setSectionId(rs.getInt("section_id"));
        section.setCourseId(rs.getInt("course_id"));
        int teacherId = rs.getInt("teacher_id");
        if (!rs.wasNull()) {
            section.setTeacherId(teacherId);
        }
        section.setName(rs.getString("name"));

        try {
            section.setCourseName(rs.getString("course_name"));
        } catch (SQLException e) {
        }

        try {
            section.setTeacherName(rs.getString("teacher_name"));
        } catch (SQLException e) {
        }

        try {
            section.setStudentCount(rs.getInt("student_count"));
        } catch (SQLException e) {
        }

        return section;
    }
}
