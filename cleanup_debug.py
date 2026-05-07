from pathlib import Path

root = Path('src')
replacements = {
    'e.printStackTrace();': 'System.err.println("Error: " + e.getMessage());',
    'System.out.println("Hello, World!");': '',
    'System.out.println("Login successful for user: " + username + " role: " + user.getRole());': '',
    'System.out.println("Login failed for user: " + username + " (Invalid credentials)");': '',
    'System.out.println("Intelligent auto-enrolled student " + student.getName() + " in " + course.getName());': '',
    'System.out.println("Auto-suggested teacher " + suggested.getName() + " for " + course.getName());': '',
    'System.out.println("Executing: " + statement.trim());': '',
    'System.out.println("Migration applied successfully: " + migrationFile);': '',
    'System.out.println("Database connection established successfully.");': '',
    'System.out.println("Database schema initialized successfully.");': '',
    'System.out.println("Added user_id to Student table.");': '',
    'System.out.println("Added teacher_id to Course table.");': '',
    'System.out.println("Added section to Student table.");': '',
    'System.out.println("Created Section table.");': '',
    'System.out.println("Error creating Section table: " + e.getMessage());': 'System.err.println("Error creating Section table: " + e.getMessage());',
    'System.out.println("Added section_id to Enrollment table.");': '',
    'System.out.println("Created Registrar table.");': '',
    'System.out.println("Error creating Registrar table: " + e.getMessage());': 'System.err.println("Error creating Registrar table: " + e.getMessage());',
    'System.out.println("Added specialization to Teacher table.");': '',
    'System.out.println("Added max_load to Teacher table.");': '',
    'System.out.println("Added status column to Grade table.");': '',
    'System.out.println("Created " + role + " account: " + username + " / " + password);': '',
    'System.out.println("Linked " + username + " to Registrar profile.");': '',
    'System.out.println("Linked " + username + " to Teacher profile.");': '',
    'System.out.println("Linked " + username + " to Student profile.");': '',
    'System.out.println("Database connection closed.");': '',
}

for path in root.rglob('*.java'):
    text = path.read_text(encoding='utf-8')
    orig = text
    for old, new in replacements.items():
        text = text.replace(old, new)
    if text != orig:
        path.write_text(text, encoding='utf-8')
        print(f'Patched {path}')
