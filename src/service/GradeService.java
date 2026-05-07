package com.sms.service;

import java.util.HashMap;
import java.util.Map;

/**
 * Service class for Grade-related business logic
 */
public class GradeService {
    private static final Map<String, Double> GRADE_POINTS_MAP = new HashMap<>();

    static {
        GRADE_POINTS_MAP.put("A", 4.0);
        GRADE_POINTS_MAP.put("A-", 3.7);
        GRADE_POINTS_MAP.put("B+", 3.3);
        GRADE_POINTS_MAP.put("B", 3.0);
        GRADE_POINTS_MAP.put("B-", 2.7);
        GRADE_POINTS_MAP.put("C+", 2.3);
        GRADE_POINTS_MAP.put("C", 2.0);
        GRADE_POINTS_MAP.put("C-", 1.7);
        GRADE_POINTS_MAP.put("D", 1.0);
        GRADE_POINTS_MAP.put("F", 0.0);
    }

    /**
     * Convert letter grade to grade points
     */
    public double getGradePoints(String gradeValue) {
        return GRADE_POINTS_MAP.getOrDefault(gradeValue, 0.0);
    }

    /**
     * Validate grade value
     */
    public boolean isValidGrade(String gradeValue) {
        return GRADE_POINTS_MAP.containsKey(gradeValue);
    }

    /**
     * Get all available grade values
     */
    public String[] getAvailableGrades() {
        return new String[]{"A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F"};
    }

    /**
     * Format GPA for display
     */
    public String formatGPA(double gpa) {
        return String.format("%.2f", gpa);
    }

    /**
     * Get letter grade from GPA
     */
    public String getLetterGradeFromGPA(double gpa) {
        if (gpa >= 3.7) return "A";
        if (gpa >= 3.3) return "A-";
        if (gpa >= 3.0) return "B+";
        if (gpa >= 2.7) return "B";
        if (gpa >= 2.3) return "B-";
        if (gpa >= 2.0) return "C+";
        if (gpa >= 1.7) return "C";
        if (gpa >= 1.0) return "C-";
        if (gpa >= 0.5) return "D";
        return "F";
    }
}
