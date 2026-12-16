package com.taskflow.model;

import java.time.LocalDate;

public record Task(long id, 
    String title, 
    String description, 
    long projectId, 
    String projectName, 
    long assignedUserId,
    String assignedUserName, 
    long createdById, 
    String priority, 
    String status, 
    LocalDate dueDate) {
}
