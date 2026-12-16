package com.taskflow.dao;

import com.taskflow.model.Task;
import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class TaskDao {
    private final DataSource ds;

    public TaskDao(DataSource ds) {
        this.ds = ds;
    }

    private static final String SELECT = "SELECT t.*,p.name project_name,CONCAT(u.first_name,' ',u.last_name) assignee_name FROM tasks t JOIN projects p ON p.id=t.project_id JOIN users u ON u.id=t.assigned_user_id ";

    public long create(String title, String desc, long project, long assignee, long creator, String priority,
            String status, LocalDate due) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement(
                        "INSERT INTO tasks(title,description,project_id,assigned_user_id,created_by_id,priority,status,due_date) VALUES(?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, title);
            p.setString(2, desc);
            p.setLong(3, project);
            p.setLong(4, assignee);
            p.setLong(5, creator);
            p.setString(6, priority);
            p.setString(7, status);
            p.setDate(8, java.sql.Date.valueOf(due));
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                r.next();
                return r.getLong(1);
            }
        }
    }

    public Optional<Task> find(long id) throws SQLException {
        try (Connection c = ds.getConnection(); PreparedStatement p = c.prepareStatement(SELECT + " WHERE t.id=?")) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    public List<Task> search(long userId, String search, String status, String priority, Long project, Long assignee)
            throws SQLException {
        StringBuilder q = new StringBuilder(SELECT + " WHERE (p.owner_id=? OR t.assigned_user_id=?)");
        List<Object> args = new ArrayList<>(List.of(userId, userId));
        if (search != null && !search.isBlank()) {
            q.append(" AND (t.title LIKE ? OR t.description LIKE ?)");
            args.add("%" + search.trim() + "%");
            args.add("%" + search.trim() + "%");
        }
        if (status != null && !status.isBlank()) {
            q.append(" AND t.status=?");
            args.add(status);
        }
        if (priority != null && !priority.isBlank()) {
            q.append(" AND t.priority=?");
            args.add(priority);
        }
        if (project != null) {
            q.append(" AND t.project_id=?");
            args.add(project);
        }
        if (assignee != null) {
            q.append(" AND t.assigned_user_id=?");
            args.add(assignee);
        }
        q.append(" ORDER BY t.due_date ASC LIMIT 250");
        List<Task> out = new ArrayList<>();
        try (Connection c = ds.getConnection(); PreparedStatement p = c.prepareStatement(q.toString())) {
            for (int i = 0; i < args.size(); i++)
                p.setObject(i + 1, args.get(i));
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    out.add(map(r));
            }
        }
        return out;
    }

    public void update(long id, String title, String desc, long project, long assignee, String priority, String status,
            LocalDate due) throws SQLException {
        String q = "UPDATE tasks SET title=?,description=?,project_id=?,assigned_user_id=?,priority=?,status=?,due_date=? WHERE id=?";
        try (Connection c = ds.getConnection(); PreparedStatement p = c.prepareStatement(q)) {
            p.setString(1, title);
            p.setString(2, desc);
            p.setLong(3, project);
            p.setLong(4, assignee);
            p.setString(5, priority);
            p.setString(6, status);
            p.setDate(7, java.sql.Date.valueOf(due));
            p.setLong(8, id);
            if (p.executeUpdate() == 0)
                throw new SQLException("Task not found");
        }
    }

    public void updateStatus(long id, long assignee, String status) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c
                        .prepareStatement("UPDATE tasks SET status=? WHERE id=? AND assigned_user_id=?")) {
            p.setString(1, status);
            p.setLong(2, id);
            p.setLong(3, assignee);
            if (p.executeUpdate() == 0)
                throw new SecurityException("Task not found or user is not the assignee");
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement("DELETE FROM tasks WHERE id=?")) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    private Task map(ResultSet r) throws SQLException {
        return new Task(r.getLong("id"), r.getString("title"), r.getString("description"), r.getLong("project_id"),
                r.getString("project_name"), r.getLong("assigned_user_id"), r.getString("assignee_name"),
                r.getLong("created_by_id"), r.getString("priority"), r.getString("status"),
                r.getDate("due_date").toLocalDate());
    }
}
