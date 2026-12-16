package com.taskflow.dao;

import com.taskflow.model.Project;
import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class ProjectDao {
    private final DataSource ds;

    public ProjectDao(DataSource ds) {
        this.ds = ds;
    }

    public long create(String name, String desc, long owner, LocalDate start, LocalDate end, String status)
            throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement(
                        "INSERT INTO projects(name,description,owner_id,start_date,end_date,status) VALUES(?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, name);
            p.setString(2, desc);
            p.setLong(3, owner);
            p.setDate(4, java.sql.Date.valueOf(start));
            p.setDate(5, java.sql.Date.valueOf(end));
            p.setString(6, status);
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                r.next();
                return r.getLong(1);
            }
        }
    }

    public Optional<Project> find(long id) throws SQLException {
        String q = "SELECT p.*,CONCAT(u.first_name,' ',u.last_name) owner_name FROM projects p JOIN users u ON u.id=p.owner_id WHERE p.id=?";
        try (Connection c = ds.getConnection(); PreparedStatement p = c.prepareStatement(q)) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    public List<Project> list(String status) throws SQLException {
        String q = "SELECT p.*,CONCAT(u.first_name,' ',u.last_name) owner_name FROM projects p JOIN users u ON u.id=p.owner_id WHERE (? IS NULL OR p.status=?) ORDER BY p.created_at DESC";
        List<Project> out = new ArrayList<>();
        try (Connection c = ds.getConnection(); PreparedStatement p = c.prepareStatement(q)) {
            p.setString(1, status);
            p.setString(2, status);
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    out.add(map(r));
            }
        }
        return out;
    }

    public void update(long id, String name, String desc, LocalDate start, LocalDate end, String status)
            throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement(
                        "UPDATE projects SET name=?,description=?,start_date=?,end_date=?,status=? WHERE id=?")) {
            p.setString(1, name);
            p.setString(2, desc);
            p.setDate(3, java.sql.Date.valueOf(start));
            p.setDate(4, java.sql.Date.valueOf(end));
            p.setString(5, status);
            p.setLong(6, id);
            if (p.executeUpdate() == 0)
                throw new SQLException("Project not found");
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement("DELETE FROM projects WHERE id=?")) {
            p.setLong(1, id);
            p.executeUpdate();
        }
    }

    private Project map(ResultSet r) throws SQLException {
        return new Project(r.getLong("id"), r.getString("name"), r.getString("description"), r.getLong("owner_id"),
                r.getString("owner_name"), r.getDate("start_date").toLocalDate(), r.getDate("end_date").toLocalDate(),
                r.getString("status"));
    }
}
