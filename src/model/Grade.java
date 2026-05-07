package com.sms.model;

import java.time.LocalDateTime;

/**
 * Grade model class representing student grades
 */
public class Grade {
    private int gradeId;
    private int studentId;
    private int courseId;
    private String gradeValue; // A, A-, B+, B, B-, C+, C, C-, D, F
    private double gradePoints;
    private String status; // PENDING, APPROVED, REJECTED
    private LocalDateTime createdAt;

    // Additional fields for display
    private String studentName;
    private String courseName;
    private String courseCode;
    private int credits;

    // Constructors
    public Grade() {
    }

    public Grade(int studentId, int courseId, String gradeValue, double gradePoints) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.gradeValue = gradeValue;
        this.gradePoints = gradePoints;
        this.status = "PENDING";
    }

    public Grade(int gradeId, int studentId, int courseId, String gradeValue, double gradePoints) {
        this.gradeId = gradeId;
        this.studentId = studentId;
        this.courseId = courseId;
        this.gradeValue = gradeValue;
        this.gradePoints = gradePoints;
    }

    // Getters and Setters
    public int getGradeId() {
        return gradeId;
    }

    public void setGradeId(int gradeId) {
        this.gradeId = gradeId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public String getGradeValue() {
        return gradeValue;
    }

    public void setGradeValue(String gradeValue) {
        this.gradeValue = gradeValue;
    }

    public double getGradePoints() {
        return gradePoints;
    }

    public void setGradePoints(double gradePoints) {
        this.gradePoints = gradePoints;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    @Override
    public String toString() {
        return "Grade{" +
                "gradeId=" + gradeId +
                ", studentId=" + studentId +
                ", courseId=" + courseId +
                ", gradeValue='" + gradeValue + '\'' +
                ", gradePoints=" + gradePoints +
                '}';
    }
}
