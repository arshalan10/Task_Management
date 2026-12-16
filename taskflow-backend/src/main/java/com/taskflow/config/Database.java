package com.taskflow.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import java.io.InputStream;
import java.util.Properties;

public final class Database {
    private static HikariDataSource source;

    private Database() {
    }

    public static synchronized DataSource getDataSource() {
        if (source == null) {
            try {
                Properties p = new Properties();
                try (InputStream in = Database.class.getClassLoader().getResourceAsStream("config.properties")) {
                    if (in != null)
                        p.load(in);
                }
                HikariConfig c = new HikariConfig();
                c.setJdbcUrl(value(p, "db.url", "jdbc:mysql://localhost:3306/taskflow"));
                c.setUsername(value(p, "db.username", "root"));
                c.setPassword(value(p, "db.password", ""));
                c.setMaximumPoolSize(Integer.parseInt(value(p, "db.pool.maximum", "10")));
                c.setPoolName("TaskFlowPool");
                source = new HikariDataSource(c);
            } catch (Exception e) {
                throw new IllegalStateException("Database configuration failed", e);
            }
        }
        return source;
    }

    private static String value(Properties p, String k, String d) {
        String env = System.getenv(k.toUpperCase().replace('.', '_'));
        return env != null ? env : p.getProperty(k, d);
    }

    public static synchronized void shutdown() {
        if (source != null)
            source.close();
    }
}
