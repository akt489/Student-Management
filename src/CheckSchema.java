package com.sms;

import java.sql.*;

public class CheckSchema {
    public static void main(String[] args) {
        String url = "jdbc:sqlite:student_management.db";
        try (Connection conn = DriverManager.getConnection(url);
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("PRAGMA table_info(Grade)")) {
            System.out.println("Grade table columns:");
            while (rs.next()) {
                System.out.println("- " + rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
