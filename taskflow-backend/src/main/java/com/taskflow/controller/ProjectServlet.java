package com.taskflow.controller;

import com.taskflow.service.Services;
import com.taskflow.dao.ProjectDao;
import com.taskflow.config.Database;
import com.taskflow.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

@WebServlet("/api/projects/*")
public class ProjectServlet extends HttpServlet {
    public record ProjectInput(String name, String description, String startDate, String endDate, String status) {
    }

    protected void service(HttpServletRequest q, HttpServletResponse r) throws IOException {
        try {
            long uid = (Long) q.getSession(false).getAttribute("userId");
            String path = q.getPathInfo();
            if ("GET".equals(q.getMethod())) {
                if (path == null || "/".equals(path)) {
                    Json.write(r, 200, new ProjectDao(Database.getDataSource()).list(q.getParameter("status")));
                    return;
                }
                long id = Long.parseLong(path.substring(1));
                Json.write(r, 200, new ProjectDao(Database.getDataSource()).find(id)
                        .orElseThrow(() -> new java.util.NoSuchElementException("Project not found")));
                return;
            }
            if ("POST".equals(q.getMethod())) {
                ProjectInput x = Json.read(q, ProjectInput.class);
                long id = Services.createProject(uid, x.name(), x.description(), LocalDate.parse(x.startDate()),
                        LocalDate.parse(x.endDate()), x.status());
                Json.write(r, 201, Map.of("id", id));
                return;
            }
            if ("PUT".equals(q.getMethod())) {
                long id = Long.parseLong(path.substring(1));
                ProjectInput x = Json.read(q, ProjectInput.class);
                Services.updateProject(uid, id, x.name(), x.description(), LocalDate.parse(x.startDate()),
                        LocalDate.parse(x.endDate()), x.status());
                Json.write(r, 200, Map.of("message", "Project updated"));
                return;
            }
            if ("DELETE".equals(q.getMethod())) {
                long id = Long.parseLong(path.substring(1));
                Services.deleteProject(uid, id);
                Json.write(r, 200, Map.of("message", "Project deleted"));
                return;
            }
            Json.error(r, 405, "Method not allowed");
        } catch (Exception e) {
            AuthServlet.handle(r, e);
        }
    }
}
