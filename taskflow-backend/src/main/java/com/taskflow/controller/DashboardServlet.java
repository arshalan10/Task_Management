package com.taskflow.controller;

import com.taskflow.config.Database;
import com.taskflow.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/api/dashboard")
public class DashboardServlet extends HttpServlet {
    protected void doGet(HttpServletRequest q, HttpServletResponse r) throws IOException {
        long uid = (Long) q.getSession(false).getAttribute("userId");
        String sql = "SELECT (SELECT COUNT(*) FROM projects WHERE owner_id=?) projects_owned,(SELECT COUNT(*) FROM tasks t JOIN projects p ON p.id=t.project_id WHERE p.owner_id=?) owned_tasks,(SELECT COUNT(*) FROM tasks WHERE assigned_user_id=?) assigned_tasks,(SELECT COUNT(*) FROM tasks t JOIN projects p ON p.id=t.project_id WHERE p.owner_id=? AND t.due_date<CURDATE() AND t.status<>'Completed') overdue_tasks";
        try (Connection c = Database.getDataSource().getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++)
                p.setLong(i, uid);
            try (ResultSet x = p.executeQuery()) {
                x.next();
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("projectsOwned", x.getLong("projects_owned"));
                out.put("tasksInOwnedProjects", x.getLong("owned_tasks"));
                out.put("assignedToMe", x.getLong("assigned_tasks"));
                out.put("overdueTasks", x.getLong("overdue_tasks"));
                Map<String, Long> byStatus = new LinkedHashMap<>();
                try (PreparedStatement s = c.prepareStatement(
                        "SELECT status,COUNT(*) n FROM tasks WHERE assigned_user_id=? GROUP BY status")) {
                    s.setLong(1, uid);
                    try (ResultSet z = s.executeQuery()) {
                        while (z.next())
                            byStatus.put(z.getString("status"), z.getLong("n"));
                    }
                }
                out.put("assignedTasksByStatus", byStatus);
                Json.write(r, 200, out);
            }
        } catch (Exception e) {
            AuthServlet.handle(r, e);
        }
    }
}
