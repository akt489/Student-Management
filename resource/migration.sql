-- Migration to update Student table with NOT NULL constraints
-- This script recreates the Student table with proper constraints

-- Step 1: Create a new table with the correct schema
CREATE TABLE IF NOT EXISTS Student_new (
    student_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    phone TEXT,
    program TEXT NOT NULL,
    enrollment_year INTEGER NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Step 2: Copy data from old table to new table (only valid records)
INSERT INTO Student_new (student_id, name, email, phone, program, enrollment_year, created_at)
SELECT student_id, name, email, phone, 
       COALESCE(program, 'Unknown'), 
       COALESCE(enrollment_year, 2024), 
       created_at
FROM Student;

-- Step 3: Drop the old table
DROP TABLE Student;

-- Step 4: Rename new table to Student
ALTER TABLE Student_new RENAME TO Student;

-- Step 5: Recreate indexes
CREATE INDEX IF NOT EXISTS idx_student_email ON Student(email);

-- Verification: Show the new schema
-- SELECT sql FROM sqlite_master WHERE type='table' AND name='Student';
