package com.taskflow.model;

public record User(long id, 
    String firstName, 
    String lastName, 
    String username, 
    String email) {
    public String displayName() {
        return firstName + " " + lastName;
    }
}
