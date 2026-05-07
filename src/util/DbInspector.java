package com.sms.util;

import com.sms.dao.DatabaseConnection;
import java.sql.*;

public class DbInspector {
    public static void main(String[] args) {
        try {
            Connection conn = DatabaseConnection.getInstance().getConnection();

            System.out.println("--- USERS ---");
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM User")) {
                while (rs.next()) {
                    System.out.println("ID: " + rs.getInt("user_id") +
                            " | User: " + rs.getString("username") +
                            " | Pass: " + rs.getString("password") +
                            " | Role: " + rs.getString("role"));
                }
            }

            System.out.println("\n--- REGISTRARS ---");
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM Registrar")) {
                while (rs.next()) {
                    System.out.println("ID: " + rs.getInt("registrar_id") +
                            " | Name: " + rs.getString("name") +
                            " | Email: " + rs.getString("email") +
                            " | UserID: " + rs.getInt("user_id"));
                }
            }

            System.out.println("\n--- STUDENTS ---");
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM Student")) {
                while (rs.next()) {
                    System.out.println("ID: " + rs.getInt("student_id") +
                            " | Name: " + rs.getString("name") +
                            " | Email: " + rs.getString("email") +
                            " | UserID: " + rs.getInt("user_id"));
                }
            }

            System.out.println("\n--- TEACHERS ---");
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM Teacher")) {
                while (rs.next()) {
                    System.out.println("ID: " + rs.getInt("teacher_id") +
                            " | Name: " + rs.getString("name") +
                            " | Email: " + rs.getString("email") +
                            " | UserID: " + rs.getInt("user_id"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
