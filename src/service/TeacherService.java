package com.sms.service;

import com.sms.dao.TeacherDAO;
import com.sms.model.Teacher;

import java.sql.SQLException;
import java.util.List;

/**
 * Service class for Teacher management
 */
public class TeacherService {
    private final TeacherDAO teacherDAO;
    private final com.sms.dao.UserDAO userDAO;

    public TeacherService() {
        this.teacherDAO = new TeacherDAO();
        this.userDAO = new com.sms.dao.UserDAO();
    }

    public boolean addTeacher(Teacher teacher) {
        try {
            return teacherDAO.addTeacher(teacher);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Register a new teacher with a user account
     * 
     * @return The created User object with generated credentials
     */
    public com.sms.model.User registerTeacher(Teacher teacher) throws Exception {
        // Generate credentials
        String username = generateUsername(teacher);
        String password = generatePassword();

        // Create User
        com.sms.model.User user = new com.sms.model.User();
        user.setUsername(username);
        user.setPassword(password);
        user.setRole("TEACHER");

        if (userDAO.isUsernameTaken(username)) {
            user.setUsername(username + (int) (Math.random() * 1000));
        }

        if (userDAO.register(user)) {
            teacher.setUserId(user.getUserId());
            if (teacherDAO.addTeacher(teacher)) {
                return user;
            } else {
                throw new Exception("Failed to create teacher record after user creation.");
            }
        } else {
            throw new Exception("Failed to create user account.");
        }
    }

    private String generateUsername(Teacher teacher) {
        String base = teacher.getName().replaceAll("\\s+", "").toLowerCase();
        if (base.length() > 5)
            base = base.substring(0, 5);
        return "t_" + base + (int) (Math.random() * 1000);
    }

    private String generatePassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt((int) (Math.random() * chars.length())));
        }
        return sb.toString();
    }

    public boolean updateTeacher(Teacher teacher) {
        try {
            return teacherDAO.updateTeacher(teacher);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteTeacher(int teacherId) {
        return teacherDAO.deleteTeacher(teacherId);
    }

    public List<Teacher> getAllTeachers() {
        return teacherDAO.getAllTeachers();
    }

    public List<Teacher> searchTeachers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllTeachers();
        }
        return teacherDAO.searchTeachers(keyword);
    }
}
