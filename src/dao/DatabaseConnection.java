package com.sms.dao;
// Re-compilation trigger: SQLite Fix applied

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton class for managing SQLite database connection
 */
public class DatabaseConnection {
    private static DatabaseConnection instance;
    private Connection connection;
    private static final String DB_URL = "jdbc:sqlite:student_management.db";

    private DatabaseConnection() {
        try {
            // Load SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
            // Establish connection
            connection = DriverManager.getConnection(DB_URL);
            // Enable foreign key constraints
            connection.createStatement().execute("PRAGMA foreign_keys = ON");
            // Initialize database schema
            initializeDatabase();
            System.out.println("Database connection established successfully.");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC driver not found: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
        }
    }

    /**
     * Get singleton instance of DatabaseConnection
     */
    public static DatabaseConnection getInstance() {
        if (instance == null) {
            synchronized (DatabaseConnection.class) {
                if (instance == null) {
                    instance = new DatabaseConnection();
                }
            }
        }
        return instance;
    }

    /**
     * Get the database connection
     */
    public Connection getConnection() {
        try {
            // Check if connection is closed and reconnect if needed
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(DB_URL);
                connection.createStatement().execute("PRAGMA foreign_keys = ON");
            }
        } catch (SQLException e) {
            System.err.println("Error getting connection: " + e.getMessage());
        }
        return connection;
    }

    /**
     * Initialize database by executing schema.sql
     */
    private void initializeDatabase() {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            if (inputStream == null) {
                System.err.println("schema.sql file not found in resources");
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
            try (Statement stmt = connection.createStatement()) {
                for (String statement : statements) {
                    if (!statement.trim().isEmpty()) {
                        stmt.execute(statement.trim());
                    }
                }
            }
            System.out.println("Database schema initialized successfully.");

            // Apply migrations directly to ensure they run
            try (Statement stmt = connection.createStatement()) {
                // Add user_id to Student
                try {
                    stmt.execute(
                            "ALTER TABLE Student ADD COLUMN user_id INTEGER REFERENCES User(user_id) ON DELETE SET NULL");
                    System.out.println("Added user_id to Student table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                // Add teacher_id to Course
                try {
                    stmt.execute(
                            "ALTER TABLE Course ADD COLUMN teacher_id INTEGER REFERENCES Teacher(teacher_id) ON DELETE SET NULL");
                    System.out.println("Added teacher_id to Course table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                // Add section to Student
                try {
                    stmt.execute("ALTER TABLE Student ADD COLUMN section TEXT");
                    System.out.println("Added section to Student table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                // Create Section table and add section_id to Enrollment
                try {
                    stmt.execute("CREATE TABLE IF NOT EXISTS Section (" +
                            "section_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "course_id INTEGER NOT NULL, " +
                            "teacher_id INTEGER, " +
                            "name TEXT NOT NULL, " +
                            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                            "FOREIGN KEY(course_id) REFERENCES Course(course_id) ON DELETE CASCADE, " +
                            "FOREIGN KEY(teacher_id) REFERENCES Teacher(teacher_id) ON DELETE SET NULL)");
                    System.out.println("Created Section table.");
                } catch (SQLException e) {
                    System.out.println("Error creating Section table: " + e.getMessage());
                }

                try {
                    stmt.execute(
                            "ALTER TABLE Enrollment ADD COLUMN section_id INTEGER REFERENCES Section(section_id) ON DELETE SET NULL");
                    System.out.println("Added section_id to Enrollment table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                // Create Registrar table
                try {
                    stmt.execute("CREATE TABLE IF NOT EXISTS Registrar (" +
                            "registrar_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "name TEXT NOT NULL, " +
                            "email TEXT UNIQUE NOT NULL, " +
                            "phone TEXT, " +
                            "user_id INTEGER REFERENCES User(user_id) ON DELETE CASCADE)");
                    System.out.println("Created Registrar table.");
                } catch (SQLException e) {
                    System.out.println("Error creating Registrar table: " + e.getMessage());
                }

                // Add specialization and max_load to Teacher
                try {
                    stmt.execute("ALTER TABLE Teacher ADD COLUMN specialization TEXT");
                    System.out.println("Added specialization to Teacher table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                try {
                    stmt.execute("ALTER TABLE Teacher ADD COLUMN max_load INTEGER DEFAULT 3");
                    System.out.println("Added max_load to Teacher table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                // Add status to Grade
                try {
                    stmt.execute("ALTER TABLE Grade ADD COLUMN status TEXT DEFAULT 'PENDING'");
                    System.out.println("Added status column to Grade table.");
                } catch (SQLException e) {
                    // Ignore if column already exists
                }

                // Improved Robust Seeding for Registrar
                ensureUserExists("reg01", "password123", "REGISTRAR", "Default Registrar", "registrar@sms.com");
                ensureUserExists("registrar", "password123", "REGISTRAR", "Secondary Registrar",
                        "admin.registrar@sms.com");
                ensureUserExists("tea01", "password123", "TEACHER", "Default Teacher", "teacher@sms.com");
                ensureUserExists("stu01", "password123", "STUDENT", "Default Student", "student@sms.com");
            }

        } catch (Exception e) {
            System.err.println("Error initializing database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void ensureUserExists(String username, String password, String role, String fullName, String email)
            throws SQLException {
        try (PreparedStatement checkStmt = connection.prepareStatement("SELECT user_id FROM User WHERE username = ?")) {
            checkStmt.setString(1, username);
            try (ResultSet rs = checkStmt.executeQuery()) {
                int userId;
                if (!rs.next()) {
                    // Create User
                    try (PreparedStatement insertUser = connection.prepareStatement(
                            "INSERT INTO User (username, password, role) VALUES (?, ?, ?)")) {
                        insertUser.setString(1, username);
                        insertUser.setString(2, password);
                        insertUser.setString(3, role);
                        insertUser.executeUpdate();
                        try (Statement stmt = connection.createStatement();
                                ResultSet generatedKeys = stmt.executeQuery("SELECT last_insert_rowid()")) {
                            if (generatedKeys.next()) {
                                userId = generatedKeys.getInt(1);
                                System.out.println("Created " + role + " account: " + username + " / " + password);
                            } else {
                                throw new SQLException("Creating user failed, no ID obtained.");
                            }
                        }
                    }
                } else {
                    userId = rs.getInt(1);
                    // Force password update for debugging purposes
                    try (PreparedStatement updatePass = connection
                            .prepareStatement("UPDATE User SET password = ? WHERE user_id = ?")) {
                        updatePass.setString(1, password);
                        updatePass.setInt(2, userId);
                        updatePass.executeUpdate();
                    }
                }

                // Ensure record exists in Role-specific table (e.g., Registrar)
                // Ensure record exists in Role-specific table
                if ("REGISTRAR".equals(role)) {
                    try (PreparedStatement checkReg = connection
                            .prepareStatement("SELECT registrar_id FROM Registrar WHERE user_id = ?")) {
                        checkReg.setInt(1, userId);
                        if (!checkReg.executeQuery().next()) {
                            try (PreparedStatement insertReg = connection.prepareStatement(
                                    "INSERT INTO Registrar (name, email, phone, user_id) VALUES (?, ?, ?, ?)")) {
                                insertReg.setString(1, fullName);
                                insertReg.setString(2, email);
                                insertReg.setString(3, "123456789");
                                insertReg.setInt(4, userId);
                                insertReg.executeUpdate();
                                System.out.println("Linked " + username + " to Registrar profile.");
                            }
                        }
                    }
                } else if ("TEACHER".equals(role)) {
                    try (PreparedStatement checkTea = connection
                            .prepareStatement("SELECT teacher_id FROM Teacher WHERE user_id = ?")) {
                        checkTea.setInt(1, userId);
                        if (!checkTea.executeQuery().next()) {
                            try (PreparedStatement insertTea = connection.prepareStatement(
                                    "INSERT INTO Teacher (name, email, phone, department, user_id) VALUES (?, ?, ?, ?, ?)")) {
                                insertTea.setString(1, fullName);
                                insertTea.setString(2, email);
                                insertTea.setString(3, "123456789");
                                insertTea.setString(4, "Computer Science");
                                insertTea.setInt(5, userId);
                                insertTea.executeUpdate();
                                System.out.println("Linked " + username + " to Teacher profile.");
                            }
                        }
                    }
                } else if ("STUDENT".equals(role)) {
                    try (PreparedStatement checkStu = connection
                            .prepareStatement("SELECT student_id FROM Student WHERE user_id = ?")) {
                        checkStu.setInt(1, userId);
                        if (!checkStu.executeQuery().next()) {
                            try (PreparedStatement insertStu = connection.prepareStatement(
                                    "INSERT INTO Student (name, email, phone, program, enrollment_year, user_id) VALUES (?, ?, ?, ?, ?, ?)")) {
                                insertStu.setString(1, fullName);
                                insertStu.setString(2, email);
                                insertStu.setString(3, "123456789");
                                insertStu.setString(4, "Computer Science");
                                insertStu.setInt(5, 2024);
                                insertStu.setInt(6, userId);
                                insertStu.executeUpdate();
                                System.out.println("Linked " + username + " to Student profile.");
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Close database connection
     */
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }
}
