package com.sms.service;

import com.sms.dao.*;
import com.sms.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for advanced registrar automation with intelligent scoring and
 * balancing.
 */
public class IntelligentRegistrarService {
    private final StudentDAO studentDAO;
    private final CourseDAO courseDAO;
    private final TeacherDAO teacherDAO;
    private final EnrollmentDAO enrollmentDAO;
    private final SectionDAO sectionDAO;

    public IntelligentRegistrarService() {
        this.studentDAO = new StudentDAO();
        this.courseDAO = new CourseDAO();
        this.teacherDAO = new TeacherDAO();
        this.enrollmentDAO = new EnrollmentDAO();
        this.sectionDAO = new SectionDAO();
    }

    /**
     * Automatically enrolls a student in courses based on their program and level.
     * Prioritizes intro courses and program-specific core courses.
     */
    public void autoEnrollStudent(Student student) throws Exception {
        String program = student.getProgram().toLowerCase();
        List<Course> allCourses = courseDAO.getAllCourses();
        List<Course> enrollCandidates = new ArrayList<>();

        for (Course course : allCourses) {
            String courseName = course.getName().toLowerCase();
            String courseCode = course.getCode().toLowerCase();

            // Logic for matching: Program match or Introductory keyword
            boolean isProgramMatch = courseName.contains(program)
                    || courseCode.startsWith(program.substring(0, Math.min(2, program.length())));
            boolean isIntroCourse = courseName.contains("intro") || courseName.contains("fundamental")
                    || courseCode.contains("101");

            if (isProgramMatch || isIntroCourse) {
                if (!enrollmentDAO.isStudentEnrolled(student.getStudentId(), course.getCourseId())) {
                    enrollCandidates.add(course);
                }
            }
        }

        // Limit to 4 courses for initial enrollment
        List<Course> toEnroll = enrollCandidates.stream().limit(4).collect(Collectors.toList());

        for (Course course : toEnroll) {
            Enrollment enrollment = new Enrollment(student.getStudentId(), course.getCourseId(), "ENROLLED");
            enrollment.setEnrollmentDate(LocalDate.now());
            enrollmentDAO.addEnrollment(enrollment);

            // Also try to place in a default section if one exists
            List<Section> sections = sectionDAO.getSectionsByCourse(course.getCourseId());
            if (!sections.isEmpty()) {
                // Pick section with fewest students
                Section bestSection = sections.stream()
                        .min(Comparator.comparingInt(Section::getStudentCount))
                        .orElse(sections.get(0));
                sectionDAO.addStudentToSection(student.getStudentId(), bestSection.getSectionId());
            }

            System.out.println("Intelligent auto-enrolled student " + student.getName() + " in " + course.getName());
        }
    }

    /**
     * Returns a list of courses that match the student's program but they aren't
     * enrolled in.
     */
    public List<Course> getRecommendations(Student student) {
        String program = student.getProgram().toLowerCase();
        return courseDAO.getAllCourses().stream()
                .filter(c -> c.getName().toLowerCase().contains(program) || c.getCode().toLowerCase().contains(program))
                .filter(c -> !enrollmentDAO.isStudentEnrolled(student.getStudentId(), c.getCourseId()))
                .limit(5)
                .collect(Collectors.toList());
    }

    public Teacher suggestTeacherForCourse(Course course) {
        List<Teacher> teachers = teacherDAO.getAllTeachers();
        return teachers.stream()
                .filter(t -> teacherDAO.getTeacherLoad(t.getTeacherId()) < t.getMaxLoad())
                .max(Comparator.comparingInt(t -> calculateTeacherScore(t, course)))
                .orElse(null);
    }

    public int calculateTeacherScore(Teacher teacher, Course course) {
        String courseName = course.getName().toLowerCase();
        String courseCode = course.getCode().toLowerCase();
        int score = 0;

        String dept = teacher.getDepartment() != null ? teacher.getDepartment().toLowerCase() : "";
        String spec = teacher.getSpecialization() != null ? teacher.getSpecialization().toLowerCase() : "";

        // Precision weighted matching
        // 1. Department match (Core) - splitting by space to avoid substring accidents
        String[] courseWords = courseName.split("\\s+");
        for (String word : courseWords) {
            if (word.length() > 3 && dept.contains(word)) {
                score += 100;
                break;
            }
        }
        if (courseCode.startsWith(dept.substring(0, Math.min(3, dept.length())))) {
            score += 50;
        }

        // 2. Specialization match
        if (!spec.isEmpty() && (courseName.contains(spec) || spec.contains(courseName))) {
            score += 50;
        }

        // 3. Workload penalty (believable busy-ness)
        int currentLoad = teacherDAO.getTeacherLoad(teacher.getTeacherId());
        score -= (currentLoad * 20); // Each section is a heavy commitment

        return score;
    }

    /**
     * Finds students enrolled in a course who are NOT yet assigned to any section
     * of that course.
     */
    public List<Student> getPendingStudents(int courseId) {
        List<Student> pending = new ArrayList<>();
        // Query Enrollment where section_id is null for this course
        String sql = "SELECT s.* FROM Student s " +
                "JOIN Enrollment e ON s.student_id = e.student_id " +
                "WHERE e.course_id = ? AND e.section_id IS NULL AND e.status = 'ENROLLED'";

        try (java.sql.PreparedStatement pstmt = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            pstmt.setInt(1, courseId);
            java.sql.ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Student s = new Student();
                s.setStudentId(rs.getInt("student_id"));
                s.setName(rs.getString("name"));
                s.setEmail(rs.getString("email"));
                s.setProgram(rs.getString("program"));
                pending.add(s);
            }
        } catch (java.sql.SQLException e) {
            System.err.println("Error getting pending students: " + e.getMessage());
        }
        return pending;
    }

    /**
     * Balances student distribution across sections for a specific course.
     */
    public void balanceSections(int courseId) {
        List<Section> sections = sectionDAO.getSectionsByCourse(courseId);
        if (sections.size() < 2)
            return;

        int totalStudents = sections.stream().mapToInt(Section::getStudentCount).sum();
        int targetPerSection = totalStudents / sections.size();

        // Sort sections by student count
        List<Section> overCapacity = sections.stream()
                .filter(s -> s.getStudentCount() > targetPerSection + 1)
                .collect(Collectors.toList());

        List<Section> underCapacity = sections.stream()
                .filter(s -> s.getStudentCount() < targetPerSection)
                .collect(Collectors.toList());

        for (Section from : overCapacity) {
            List<Student> students = sectionDAO.getStudentsInSection(from.getSectionId());
            int toMove = from.getStudentCount() - targetPerSection;

            for (int i = 0; i < toMove && !underCapacity.isEmpty(); i++) {
                Section to = underCapacity.get(0);
                Student student = students.get(i);

                sectionDAO.removeStudentFromSection(student.getStudentId(), from.getSectionId());
                sectionDAO.addStudentToSection(student.getStudentId(), to.getSectionId());

                to.setStudentCount(to.getStudentCount() + 1);
                if (to.getStudentCount() >= targetPerSection) {
                    underCapacity.remove(0);
                }
            }
        }
    }

    /**
     * Finds students enrolled in a course who are NOT assigned to any section.
     */
    public List<Student> getOrphanedEnrollments() {
        List<Student> orphaned = new ArrayList<>();
        String sql = "SELECT s.*, c.name as course_name, c.code as course_code FROM Student s " +
                "JOIN Enrollment e ON s.student_id = e.student_id " +
                "JOIN Course c ON e.course_id = c.course_id " +
                "WHERE e.section_id IS NULL AND e.status = 'ENROLLED'";

        try (PreparedStatement pstmt = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Student s = new Student();
                s.setStudentId(rs.getInt("student_id"));
                s.setName(rs.getString("name"));
                s.setProgram(rs.getString("program"));
                // Temporarily using phone to store course info for UI reporting in Insights
                s.setPhone(rs.getString("course_code"));
                orphaned.add(s);
            }
        } catch (SQLException e) {
            System.err.println("Error getting orphaned enrollments: " + e.getMessage());
        }
        return orphaned;
    }

    /**
     * Detects mismatches between course-wide teacher assignment and section
     * teachers.
     */
    public List<String> getTeacherSyncIssues() {
        List<String> issues = new ArrayList<>();
        String sql = "SELECT c.code, c.name, t.name as teacher_name, s.name as section_name, st.name as section_teacher "
                +
                "FROM Course c " +
                "JOIN Teacher t ON c.teacher_id = t.teacher_id " +
                "JOIN Section s ON c.course_id = s.course_id " +
                "LEFT JOIN Teacher st ON s.teacher_id = st.teacher_id " +
                "WHERE c.teacher_id != s.teacher_id OR s.teacher_id IS NULL";

        try (PreparedStatement pstmt = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String issue = String.format("Sync Issue: %s - %s assigned to %s but %s assigned to %s",
                        rs.getString("code"), rs.getString("name"), rs.getString("teacher_name"),
                        rs.getString("section_name"),
                        (rs.getString("section_teacher") != null ? rs.getString("section_teacher") : "None"));
                issues.add(issue);
            }
        } catch (SQLException e) {
            System.err.println("Error getting teacher sync issues: " + e.getMessage());
        }
        return issues;
    }

    /**
     * Automatically fixes orphaned enrollments by assigning students to the best
     * available section.
     */
    public int autoSyncSystemIntegrity() {
        List<Student> orphaned = getOrphanedEnrollments();
        int fixedCount = 0;

        for (Student s : orphaned) {
            // Need course_id for this student's orphaned enrollment
            String sql = "SELECT course_id FROM Enrollment WHERE student_id = ? AND section_id IS NULL AND status = 'ENROLLED'";
            try (PreparedStatement pstmt = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
                pstmt.setInt(1, s.getStudentId());
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    int courseId = rs.getInt("course_id");
                    List<Section> sections = sectionDAO.getSectionsByCourse(courseId);
                    if (!sections.isEmpty()) {
                        Section best = sections.stream()
                                .min(Comparator.comparingInt(Section::getStudentCount))
                                .orElse(sections.get(0));
                        if (sectionDAO.addStudentToSection(s.getStudentId(), best.getSectionId())) {
                            fixedCount++;
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println("Error during auto-sync for student " + s.getStudentId() + ": " + e.getMessage());
            }
        }
        return fixedCount;
    }

    /**
     * Initializes a default section for a course.
     */
    public boolean initializeCourseSetup(Course course, Teacher teacher) throws SQLException {
        if (teacher == null)
            return false;

        Section section = new Section();
        section.setCourseId(course.getCourseId());
        section.setTeacherId(teacher.getTeacherId());
        section.setName("Section A - " + teacher.getName().split(" ")[0]);

        return sectionDAO.addSection(section);
    }
}
