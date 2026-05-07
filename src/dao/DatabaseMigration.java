package com.sms.dao;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Utility class to apply database migrations
 */
public class DatabaseMigration {

    public static void applyMigration(Connection connection, String migrationFile) throws SQLException {
        try (InputStream inputStream = DatabaseMigration.class.getClassLoader().getResourceAsStream(migrationFile)) {
            if (inputStream == null) {
                System.err.println(migrationFile + " file not found in resources");
                return;
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder sql = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                // Skip comments
                if (line.trim().startsWith("--") || line.trim().isEmpty()) {
                    continue;
                }
                sql.append(line).append("\n");
            }

            // Execute each statement
            String[] statements = sql.toString().split(";");
            Statement stmt = connection.createStatement();
            for (String statement : statements) {
                if (!statement.trim().isEmpty()) {
                    System.out.println("Executing: " + statement.trim());
                    stmt.execute(statement.trim());
                }
            }
            stmt.close();
            System.out.println("Migration applied successfully: " + migrationFile);
        } catch (Exception e) {
            System.err.println("Error applying migration: " + e.getMessage());
            e.printStackTrace();
            throw new SQLException("Migration failed: " + e.getMessage(), e);
        }
    }

    public static void main(String[] args) {
    }
}
