package com.taskflow.service;

import com.taskflow.config.Database;
import com.taskflow.dao.*;
import com.taskflow.model.*;
import com.taskflow.util.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public final class Services {
    public static final UserDao users = new UserDao(Database.getDataSource());
    public static final ProjectDao projects = new ProjectDao(Database.getDataSource());
    public static final TaskDao tasks = new TaskDao(Database.getDataSource());

    private Services() {
    }

    public static long register(String fn, String ln, String username, String email, String password) throws Exception {
        fn = Validation.required(fn, "First name");
        ln = Validation.required(ln, "Last name");
        username = Validation.required(username, "Username");
        email = Validation.required(email, "Email");
        if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new IllegalArgumentException("Enter a valid email");
        if (password == null || password.length() < 8)
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        if (users.findByIdentity(username).isPresent() || users.findByIdentity(email).isPresent())
            throw new IllegalArgumentException("Username or email is already registered");
        return users.create(fn, ln, username, email, PasswordUtil.hash(password));
    }

    public static Optional<User> authenticate(String identity, String password) throws SQLException {
        Optional<String> hash = users.passwordHash(identity);
        if (hash.isEmpty() || !PasswordUtil.verify(password, hash.get()))
            return Optional.empty();
        return users.findByIdentity(identity);
    }

    public static long createProject(long uid, String name, String desc, LocalDate start, LocalDate end, String status)
            throws Exception {
        name = Validation.required(name, "Project name");
        Validation.projectDates(start, end);
        if (!Validation.PROJECT_STATUSES.contains(status))
            throw new IllegalArgumentException("Invalid project status");
        return projects.create(name, desc, uid, start, end, status);
    }

    public static void updateProject(long uid, long id, String name, String desc, LocalDate start, LocalDate end,
            String status) throws Exception {
        Project p = projects.find(id).orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (p.ownerId() != uid)
            throw new SecurityException("Only the project owner can modify this project");
        name = Validation.required(name, "Project name");
        Validation.projectDates(start, end);
        if (!Validation.PROJECT_STATUSES.contains(status))
            throw new IllegalArgumentException("Invalid project status");
        tasks.search(uid, null, null, null, id, null).forEach(t -> Validation.taskDate(t.dueDate(), start, end));
        projects.update(id, name, desc, start, end, status);
    }

    public static void deleteProject(long uid, long id) throws Exception {
        Project p = projects.find(id).orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (p.ownerId() != uid)
            throw new SecurityException("Only the project owner can delete this project");
        projects.delete(id); // FK cascade deletes project tasks
    }

    public static long createTask(long uid, String title, String desc, long projectId, long assignee, String priority,
            String status, LocalDate due) throws Exception {
        Project p = projects.find(projectId).orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (p.ownerId() != uid)
            throw new SecurityException("Only the project owner can create tasks");
        if (users.find(assignee).isEmpty())
            throw new IllegalArgumentException("Assignee does not exist");
        title = Validation.required(title, "Task title");
        Validation.taskDate(due, p.startDate(), p.endDate());
        if (!Validation.PRIORITIES.contains(priority) || !Validation.TASK_STATUSES.contains(status))
            throw new IllegalArgumentException("Invalid task priority or status");
        return tasks.create(title, desc, projectId, assignee, uid, priority, status, due);
    }

    public static void updateTask(long uid, long id, String title, String desc, long projectId, long assignee,
            String priority, String status, LocalDate due) throws Exception {
        Task t = tasks.find(id).orElseThrow(() -> new NoSuchElementException("Task not found"));
        Project old = projects.find(t.projectId()).orElseThrow();
        if (old.ownerId() != uid)
            throw new SecurityException("Only the project owner can edit this task");
        Project p = projects.find(projectId).orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (p.ownerId() != uid)
            throw new SecurityException("You must own the selected project");
        if (users.find(assignee).isEmpty())
            throw new IllegalArgumentException("Assignee does not exist");
        title = Validation.required(title, "Task title");
        Validation.taskDate(due, p.startDate(), p.endDate());
        if (!Validation.PRIORITIES.contains(priority) || !Validation.TASK_STATUSES.contains(status))
            throw new IllegalArgumentException("Invalid task priority or status");
        tasks.update(id, title, desc, projectId, assignee, priority, status, due);
    }

    public static void updateAssignedStatus(long uid, long id, String status) throws Exception {
        if (!Validation.TASK_STATUSES.contains(status))
            throw new IllegalArgumentException("Invalid task status");
        tasks.updateStatus(id, uid, status);
    }
}
