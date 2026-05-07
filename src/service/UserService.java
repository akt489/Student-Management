package com.sms.service;

import com.sms.dao.UserDAO;
import com.sms.model.User;
import java.sql.SQLException;
import java.util.List;

/**
 * Service class for User management and administration
 */
public class UserService {
    private final UserDAO userDAO;

    public UserService() {
        this.userDAO = new UserDAO();
    }

    public List<User> getAllUsers() throws SQLException {
        return userDAO.getAllUsers();
    }

    public boolean registerUser(String username, String password, String role) throws SQLException {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return false;
        }

        if (userDAO.isUsernameTaken(username)) {
            return false;
        }

        User user = new User(username, password, role);
        return userDAO.register(user);
    }

    public boolean resetPassword(int userId, String newPassword) throws SQLException {
        if (newPassword == null || newPassword.trim().isEmpty()) {
            return false;
        }
        return userDAO.updatePassword(userId, newPassword);
    }

    public boolean deleteUser(int userId) throws SQLException {
        return userDAO.deleteUser(userId);
    }

    public boolean isUsernameTaken(String username) throws SQLException {
        return userDAO.isUsernameTaken(username);
    }
}
