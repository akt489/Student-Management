-- Migration to add User table
CREATE TABLE IF NOT EXISTS User (
    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT UNIQUE NOT NULL,
    password TEXT NOT NULL,
    role TEXT CHECK(role IN ('STUDENT', 'TEACHER', 'REGISTRAR')) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Add default registrar user (password: admin123)
INSERT OR IGNORE INTO User (username, password, role) VALUES ('admin', 'admin123', 'REGISTRAR');
