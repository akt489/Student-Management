package com.sms.service;

import com.sms.dao.CourseDAO;
import com.sms.model.Course;

import java.util.List;

/**
 * Service class for Course business logic
 */
public class CourseService {
    private final CourseDAO courseDAO;

    public CourseService() {
        this.courseDAO = new CourseDAO();
    }

    /**
     * Validate course data
     */
    public String validateCourse(Course course, boolean isUpdate) {
        if (course.getCode() == null || course.getCode().trim().isEmpty()) {
            return "Course code is required";
        }

        if (course.getName() == null || course.getName().trim().isEmpty()) {
            return "Course name is required";
        }

        if (course.getCredits() <= 0 || course.getCredits() > 10) {
            return "Credits must be between 1 and 10";
        }

        // Check code uniqueness
        int excludeId = isUpdate ? course.getCourseId() : 0;
        if (courseDAO.codeExists(course.getCode(), excludeId)) {
            return "Course code already exists";
        }

        return null; // No errors
    }

    /**
     * Add a new course
     */
    public boolean addCourse(Course course) throws Exception {
        String validationError = validateCourse(course, false);
        if (validationError != null) {
            throw new Exception(validationError);
        }
        return courseDAO.addCourse(course);
    }

    /**
     * Update an existing course
     */
    public boolean updateCourse(Course course) throws Exception {
        String validationError = validateCourse(course, true);
        if (validationError != null) {
            throw new Exception(validationError);
        }
        return courseDAO.updateCourse(course);
    }

    /**
     * Delete a course
     */
    public boolean deleteCourse(int courseId) {
        return courseDAO.deleteCourse(courseId);
    }

    /**
     * Get a course by ID
     */
    public Course getCourse(int courseId) {
        return courseDAO.getCourse(courseId);
    }

    /**
     * Get all courses
     */
    public List<Course> getAllCourses() {
        return courseDAO.getAllCourses();
    }

    /**
     * Search courses
     */
    public List<Course> searchCourses(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllCourses();
        }
        return courseDAO.searchCourses(keyword);
    }

    /**
     * Get total course count
     */
    public int getCourseCount() {
        return courseDAO.getCourseCount();
    }

    /**
     * Get courses by teacher
     */
    public List<Course> getCoursesByTeacher(int teacherId) {
        return courseDAO.getCoursesByTeacher(teacherId);
    }
}
