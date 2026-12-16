package com.taskflow.util;

import java.time.LocalDate;
import java.util.Set;

public final class Validation {
    public static final Set<String> PROJECT_STATUSES = Set.of("Planned", "Active", "Completed", "On Hold");
    public static final Set<String> TASK_STATUSES = Set.of("To Do", "In Progress", "Completed", "Blocked");
    public static final Set<String> PRIORITIES = Set.of("Low", "Medium", "High", "Critical");

    private Validation() {
    }

    public static String required(String s, String field) {
        if (s == null || s.trim().isEmpty())
            throw new IllegalArgumentException(field + " is required");
        return s.trim();
    }

    public static void projectDates(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start))
            throw new IllegalArgumentException("End date must be on or after start date");
    }

    public static void taskDate(LocalDate due, LocalDate start, LocalDate end) {
        if (due == null || due.isBefore(start) || due.isAfter(end))
            throw new IllegalArgumentException("Task due date must be within the project date range");
    }
}
