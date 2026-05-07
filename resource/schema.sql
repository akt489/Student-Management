-- Student Management System Database Schema

-- Students Table
CREATE TABLE IF NOT EXISTS Student (
    student_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    phone TEXT,
    program TEXT NOT NULL,
    enrollment_year INTEGER NOT NULL,
    user_id INTEGER,
    section TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(user_id) REFERENCES User(user_id) ON DELETE SET NULL
);

-- Teachers Table
CREATE TABLE IF NOT EXISTS Teacher (
    teacher_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    phone TEXT,
    department TEXT NOT NULL,
    user_id INTEGER,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(user_id) REFERENCES User(user_id) ON DELETE SET NULL
);

-- Users Table
CREATE TABLE IF NOT EXISTS User (
    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT UNIQUE NOT NULL,
    password TEXT NOT NULL,
    role TEXT CHECK(role IN ('STUDENT', 'TEACHER', 'REGISTRAR')) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Courses Table
CREATE TABLE IF NOT EXISTS Course (
    course_id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT UNIQUE NOT NULL,
    name TEXT NOT NULL,
    credits INTEGER NOT NULL,
    schedule TEXT,
    teacher_id INTEGER,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(teacher_id) REFERENCES Teacher(teacher_id) ON DELETE SET NULL
);

-- Enrollments Table
CREATE TABLE IF NOT EXISTS Enrollment (
    enrollment_id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL,
    course_id INTEGER NOT NULL,
    status TEXT DEFAULT 'ENROLLED' CHECK(status IN ('ENROLLED', 'DROPPED', 'COMPLETED')),
    enrollment_date DATE DEFAULT CURRENT_DATE,
    FOREIGN KEY(student_id) REFERENCES Student(student_id) ON DELETE CASCADE,
    FOREIGN KEY(course_id) REFERENCES Course(course_id) ON DELETE CASCADE,
    UNIQUE(student_id, course_id)
);

-- Attendance Table
CREATE TABLE IF NOT EXISTS Attendance (
    attendance_id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL,
    course_id INTEGER NOT NULL,
    date DATE NOT NULL,
    status TEXT CHECK(status IN ('PRESENT', 'ABSENT')) NOT NULL,
    FOREIGN KEY(student_id) REFERENCES Student(student_id) ON DELETE CASCADE,
    FOREIGN KEY(course_id) REFERENCES Course(course_id) ON DELETE CASCADE,
    UNIQUE(student_id, course_id, date)
);

-- Grades Table
CREATE TABLE IF NOT EXISTS Grade (
    grade_id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL,
    course_id INTEGER NOT NULL,
    grade_value TEXT CHECK(grade_value IN ('A', 'A-', 'B+', 'B', 'B-', 'C+', 'C', 'C-', 'D', 'F')),
    grade_points REAL,
    status TEXT DEFAULT 'PENDING' CHECK(status IN ('PENDING', 'APPROVED', 'REJECTED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(student_id) REFERENCES Student(student_id) ON DELETE CASCADE,
    FOREIGN KEY(course_id) REFERENCES Course(course_id) ON DELETE CASCADE,
    UNIQUE(student_id, course_id)
);

-- Indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_student_email ON Student(email);
CREATE INDEX IF NOT EXISTS idx_course_code ON Course(code);
CREATE INDEX IF NOT EXISTS idx_enrollment_student ON Enrollment(student_id);
CREATE INDEX IF NOT EXISTS idx_enrollment_course ON Enrollment(course_id);
CREATE INDEX IF NOT EXISTS idx_attendance_student ON Attendance(student_id);
CREATE INDEX IF NOT EXISTS idx_attendance_course ON Attendance(course_id);
CREATE INDEX IF NOT EXISTS idx_attendance_date ON Attendance(date);
CREATE INDEX IF NOT EXISTS idx_grade_student ON Grade(student_id);
CREATE INDEX IF NOT EXISTS idx_grade_course ON Grade(course_id);

-- Audit Logs Table
CREATE TABLE IF NOT EXISTS AuditLog (
    log_id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER,
    action TEXT NOT NULL,
    details TEXT,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(user_id) REFERENCES User(user_id) ON DELETE SET NULL
);
