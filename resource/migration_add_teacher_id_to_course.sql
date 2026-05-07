-- Add teacher_id to Course table if not exists
-- Note: SQLite does not support IF NOT EXISTS for ADD COLUMN directly in standard SQL, 
-- but we can use a safe approach or just try to add it.
-- However, since we are using a migration system that runs scripts, we can just try to add it.
-- If it fails because it exists, the app might throw an error, but let's assume it's missing based on the error log.

ALTER TABLE Course ADD COLUMN teacher_id INTEGER REFERENCES Teacher(teacher_id) ON DELETE SET NULL;
