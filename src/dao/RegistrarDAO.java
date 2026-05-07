package com.sms.dao;

import com.sms.model.Registrar;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Registrar entity
 */
public class RegistrarDAO {
    private final Connection connection;

    public RegistrarDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    public boolean addRegistrar(Registrar registrar) throws SQLException {
        String sql = "INSERT INTO Registrar (name, email, phone, user_id) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, registrar.getName());
            pstmt.setString(2, registrar.getEmail());
            pstmt.setString(3, registrar.getPhone());
            if (registrar.getUserId() > 0) {
                pstmt.setInt(4, registrar.getUserId());
            } else {
                pstmt.setNull(4, Types.INTEGER);
            }

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (Statement stmt = connection.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        registrar.setRegistrarId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            System.err.println("Error adding registrar: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Failed to add registrar: " + e.getMessage(), e);
        }
    }

    public Registrar getRegistrarByUserId(int userId) {
        String sql = "SELECT * FROM Registrar WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return extractRegistrarFromResultSet(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error getting registrar by user id: " + e.getMessage());
        }
        return null;
    }

    private Registrar extractRegistrarFromResultSet(ResultSet rs) throws SQLException {
        Registrar registrar = new Registrar();
        registrar.setRegistrarId(rs.getInt("registrar_id"));
        registrar.setName(rs.getString("name"));
        registrar.setEmail(rs.getString("email"));
        registrar.setPhone(rs.getString("phone"));
        registrar.setUserId(rs.getInt("user_id"));
        return registrar;
    }
}
