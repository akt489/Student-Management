package com.sms.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class AuditDAO {
    private final Connection connection;

    public AuditDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    public void logAction(int userId, String action, String details) {
        String sql = "INSERT INTO AuditLog (user_id, action, details) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, action);
            pstmt.setString(3, details);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Audit Log Failed: " + e.getMessage());
        }
    }
}
