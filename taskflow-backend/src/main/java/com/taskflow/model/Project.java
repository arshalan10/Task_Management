package com.taskflow.model;

import java.time.LocalDate;

public record Project(long id, 
    String name, 
    String description, 
    long ownerId, String ownerName, 
    LocalDate startDate,
    LocalDate endDate, 
    String status) {
}
