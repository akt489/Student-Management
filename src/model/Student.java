package com.sms.model;

import java.time.LocalDateTime;

/**
 * Student model class representing a student entity
 */
public class Student {
    private int studentId;
    private String name;
    private String email;
    private String phone;
    private String program;
    private int enrollmentYear;
    private int userId;
    private LocalDateTime createdAt;

    private String section;

    // Constructors
    public Student() {
    }

    public Student(String name, String email, String phone, String program, int enrollmentYear, String section) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.program = program;
        this.enrollmentYear = enrollmentYear;
        this.section = section;
    }

    public Student(int studentId, String name, String email, String phone, String program, int enrollmentYear,
            String section) {
        this.studentId = studentId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.program = program;
        this.enrollmentYear = enrollmentYear;
        this.section = section;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    // Getters and Setters
    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getProgram() {
        return program;
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public int getEnrollmentYear() {
        return enrollmentYear;
    }

    public void setEnrollmentYear(int enrollmentYear) {
        this.enrollmentYear = enrollmentYear;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Student{" +
                "studentId=" + studentId +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", program='" + program + '\'' +
                ", enrollmentYear=" + enrollmentYear +
                ", section='" + section + '\'' +
                '}';
    }
}
