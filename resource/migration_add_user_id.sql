-- Add user_id column to Student table
ALTER TABLE Student ADD COLUMN user_id INTEGER REFERENCES User(user_id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_student_user ON Student(user_id);

-- Add user_id column to Teacher table
ALTER TABLE Teacher ADD COLUMN user_id INTEGER REFERENCES User(user_id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_teacher_user ON Teacher(user_id);

-- Insert default registrar if not exists
INSERT OR IGNORE INTO User (username, password, role) VALUES ('admin', 'admin123', 'REGISTRAR');
