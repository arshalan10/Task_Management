package com.taskflow.dao;

import com.taskflow.model.User;
import javax.sql.DataSource;
import java.sql.*;
import java.util.Optional;

public class UserDao {
    private final DataSource ds;

    public UserDao(DataSource ds) {
        this.ds = ds;
    }

    public long create(String fn, String ln, String username, String email, String hash) throws SQLException {
        String q = "INSERT INTO users(first_name,last_name,username,email,password_hash) VALUES(?,?,?,?,?)";
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement(q, Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, fn);
            p.setString(2, ln);
            p.setString(3, username);
            p.setString(4, email);
            p.setString(5, hash);
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                r.next();
                return r.getLong(1);
            }
        }
    }

    public Optional<String> passwordHash(String identity) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c
                        .prepareStatement("SELECT password_hash FROM users WHERE username=? OR email=?")) {
            p.setString(1, identity);
            p.setString(2, identity);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(r.getString(1)) : Optional.empty();
            }
        }
    }

    public Optional<User> findByIdentity(String identity) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement(
                        "SELECT id,first_name,last_name,username,email FROM users WHERE username=? OR email=?")) {
            p.setString(1, identity);
            p.setString(2, identity);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    public Optional<User> find(long id) throws SQLException {
        try (Connection c = ds.getConnection();
                PreparedStatement p = c
                        .prepareStatement("SELECT id,first_name,last_name,username,email FROM users WHERE id=?")) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    public java.util.List<User> list() throws SQLException {
        var out = new java.util.ArrayList<User>();
        try (Connection c = ds.getConnection();
                PreparedStatement p = c.prepareStatement(
                        "SELECT id,first_name,last_name,username,email FROM users ORDER BY first_name,last_name");
                ResultSet r = p.executeQuery()) {
            while (r.next())
                out.add(map(r));
        }
        return out;
    }

    private User map(ResultSet r) throws SQLException {
        return new User(r.getLong("id"), r.getString("first_name"), r.getString("last_name"), r.getString("username"),
                r.getString("email"));
    }
}
