-- Create Section table
CREATE TABLE IF NOT EXISTS Section (
    section_id INTEGER PRIMARY KEY AUTOINCREMENT,
    course_id INTEGER NOT NULL,
    teacher_id INTEGER,
    name TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(course_id) REFERENCES Course(course_id) ON DELETE CASCADE,
    FOREIGN KEY(teacher_id) REFERENCES Teacher(teacher_id) ON DELETE SET NULL
);

-- Add section_id to Enrollment table
ALTER TABLE Enrollment ADD COLUMN section_id INTEGER REFERENCES Section(section_id) ON DELETE SET NULL;
