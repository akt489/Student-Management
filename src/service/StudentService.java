package com.sms.service;

import com.sms.dao.StudentDAO;
import com.sms.model.Student;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Service class for Student business logic
 */
public class StudentService {
    private final StudentDAO studentDAO;
    private final com.sms.dao.UserDAO userDAO;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,15}$");

    public StudentService() {
        this.studentDAO = new StudentDAO();
        this.userDAO = new com.sms.dao.UserDAO();
    }

    /**
     * Validate student data
     */
    public String validateStudent(Student student, boolean isUpdate) {
        if (student.getName() == null || student.getName().trim().isEmpty()) {
            return "Name is required";
        }

        if (student.getEmail() == null || student.getEmail().trim().isEmpty()) {
            return "Email is required";
        }

        if (!EMAIL_PATTERN.matcher(student.getEmail()).matches()) {
            return "Invalid email format";
        }

        if (student.getPhone() != null && !student.getPhone().trim().isEmpty()) {
            String phone = student.getPhone().replaceAll("[^0-9]", "");
            if (!PHONE_PATTERN.matcher(phone).matches()) {
                return "Phone must be 10-15 digits";
            }
        }

        if (student.getProgram() == null || student.getProgram().trim().isEmpty()) {
            return "Program is required";
        }

        if (student.getEnrollmentYear() < 1900 || student.getEnrollmentYear() > 2100) {
            return "Invalid enrollment year";
        }

        // Check email uniqueness
        int excludeId = isUpdate ? student.getStudentId() : 0;
        if (studentDAO.emailExists(student.getEmail(), excludeId)) {
            return "Email already exists";
        }

        return null; // No errors
    }

    /**
     * Add a new student
     */
    public boolean addStudent(Student student) throws Exception {
        String validationError = validateStudent(student, false);
        if (validationError != null) {
            throw new Exception(validationError);
        }
        return studentDAO.addStudent(student);
    }

    /**
     * Register a new student with a user account
     * 
     * @return The created User object with generated credentials
     */
    public com.sms.model.User registerStudent(Student student) throws Exception {
        String validationError = validateStudent(student, false);
        if (validationError != null) {
            throw new Exception(validationError);
        }

        // Generate credentials
        String username = generateUsername(student);
        String password = generatePassword();

        // Create User
        com.sms.model.User user = new com.sms.model.User();
        user.setUsername(username);
        user.setPassword(password);
        user.setRole("STUDENT");

        if (userDAO.isUsernameTaken(username)) {
            // Retry with suffix if taken (simple retry logic)
            user.setUsername(username + (int) (Math.random() * 1000));
        }

        if (userDAO.register(user)) {
            student.setUserId(user.getUserId());
            if (studentDAO.addStudent(student)) {
                return user;
            } else {
                // Rollback user creation if student creation fails?
                // Ideally we'd use transactions, but for now let's just throw
                throw new Exception("Failed to create student record after user creation.");
            }
        } else {
            throw new Exception("Failed to create user account.");
        }
    }

    private String generateUsername(Student student) {
        // Generate username based on name or email
        // Example: First name + random number
        String base = student.getName().replaceAll("\\s+", "").toLowerCase();
        if (base.length() > 5)
            base = base.substring(0, 5);
        return base + (int) (Math.random() * 10000);
    }

    private String generatePassword() {
        // Generate 8-char random password
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt((int) (Math.random() * chars.length())));
        }
        return sb.toString();
    }

    /**
     * Update an existing student
     */
    public boolean updateStudent(Student student) throws Exception {
        String validationError = validateStudent(student, true);
        if (validationError != null) {
            throw new Exception(validationError);
        }
        return studentDAO.updateStudent(student);
    }

    /**
     * Delete a student
     */
    public boolean deleteStudent(int studentId) {
        return studentDAO.deleteStudent(studentId);
    }

    /**
     * Get a student by ID
     */
    public Student getStudent(int studentId) {
        return studentDAO.getStudent(studentId);
    }

    /**
     * Get all students
     */
    public List<Student> getAllStudents() {
        return studentDAO.getAllStudents();
    }

    /**
     * Get students by teacher
     */
    public List<Student> getStudentsByTeacher(int teacherId) {
        return studentDAO.getStudentsByTeacher(teacherId);
    }

    /**
     * Search students
     */
    public List<Student> searchStudents(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllStudents();
        }
        return studentDAO.searchStudents(keyword);
    }

    /**
     * Get total student count
     */
    public int getStudentCount() {
        return studentDAO.getStudentCount();
    }
}
