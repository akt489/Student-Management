package com.sms.model;

import java.time.LocalDateTime;

/**
 * Course model class representing a course entity
 */
public class Course {
    private int courseId;
    private String code;
    private String name;
    private int credits;
    private String schedule;
    private Integer teacherId;
    private String teacherName;
    private LocalDateTime createdAt;

    // Constructors
    public Course() {
    }

    public Course(String code, String name, int credits, String schedule) {
        this.code = code;
        this.name = name;
        this.credits = credits;
        this.schedule = schedule;
    }

    public Course(int courseId, String code, String name, int credits, String schedule) {
        this.courseId = courseId;
        this.code = code;
        this.name = name;
        this.credits = credits;
        this.schedule = schedule;
    }

    // Getters and Setters
    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public String getSchedule() {
        return schedule;
    }

    public void setSchedule(String schedule) {
        this.schedule = schedule;
    }

    public Integer getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(Integer teacherId) {
        this.teacherId = teacherId;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Course{" +
                "courseId=" + courseId +
                ", code='" + code + '\'' +
                ", name='" + name + '\'' +
                ", credits=" + credits +
                ", schedule='" + schedule + '\'' +
                '}';
    }
}
