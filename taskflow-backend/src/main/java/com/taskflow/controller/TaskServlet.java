package com.taskflow.controller;

import com.taskflow.service.Services;
import com.taskflow.dao.TaskDao;
import com.taskflow.dao.UserDao;
import com.taskflow.config.Database;
import com.taskflow.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

@WebServlet("/api/tasks/*")
public class TaskServlet extends HttpServlet {
    public record TaskInput(String title, String description, Long projectId, Long assignedUserId, String priority,
            String status, String dueDate) {
    }

    protected void service(HttpServletRequest q, HttpServletResponse r) throws IOException {
        try {
            long uid = (Long) q.getSession(false).getAttribute("userId");
            String path = q.getPathInfo();
            TaskDao dao = new TaskDao(Database.getDataSource());
            if ("GET".equals(q.getMethod())) {
                if (path != null && path.length() > 1) {
                    Json.write(r, 200, dao.find(Long.parseLong(path.substring(1)))
                            .orElseThrow(() -> new java.util.NoSuchElementException("Task not found")));
                    return;
                }
                String a = q.getParameter("assignedUser");
                Json.write(r, 200, dao.search(uid, q.getParameter("search"), q.getParameter("status"),
                        q.getParameter("priority"), num(q.getParameter("project")), num(a)));
                return;
            }
            if ("POST".equals(q.getMethod()) && "/status".equals(path)) {
                record StatusInput(Long taskId, String status) {
                }
                StatusInput x = Json.read(q, StatusInput.class);
                Services.updateAssignedStatus(uid, x.taskId(), x.status());
                Json.write(r, 200, Map.of("message", "Task status updated"));
                return;
            }
            if ("POST".equals(q.getMethod())) {
                TaskInput x = Json.read(q, TaskInput.class);
                long id = Services.createTask(uid, x.title(), x.description(), x.projectId(), x.assignedUserId(),
                        x.priority(), x.status(), LocalDate.parse(x.dueDate()));
                Json.write(r, 201, Map.of("id", id));
                return;
            }
            if ("PUT".equals(q.getMethod())) {
                long id = Long.parseLong(path.substring(1));
                TaskInput x = Json.read(q, TaskInput.class);
                Services.updateTask(uid, id, x.title(), x.description(), x.projectId(), x.assignedUserId(),
                        x.priority(), x.status(), LocalDate.parse(x.dueDate()));
                Json.write(r, 200, Map.of("message", "Task updated"));
                return;
            }
            if ("DELETE".equals(q.getMethod())) {
                long id = Long.parseLong(path.substring(1));
                var t = dao.find(id).orElseThrow(() -> new java.util.NoSuchElementException("Task not found"));
                var p = new com.taskflow.dao.ProjectDao(Database.getDataSource()).find(t.projectId()).orElseThrow();
                if (p.ownerId() != uid)
                    throw new SecurityException("Only project owner can delete task");
                dao.delete(id);
                Json.write(r, 200, Map.of("message", "Task deleted"));
                return;
            }
            Json.error(r, 405, "Method not allowed");
        } catch (Exception e) {
            AuthServlet.handle(r, e);
        }
    }

    private Long num(String s) {
        return s == null || s.isBlank() ? null : Long.valueOf(s);
    }
}
