package dev.zennbu.nexuscontrol.data;

import java.io.File;
import java.sql.*;
import java.util.UUID;

public final class AuditStore implements AutoCloseable {
    private final String url;
    private Connection connection;
    public AuditStore(File file) { url = "jdbc:sqlite:" + file.getAbsolutePath(); }
    public synchronized void initialize() throws SQLException {
        connection = DriverManager.getConnection(url);
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS audit_events(id INTEGER PRIMARY KEY AUTOINCREMENT, actor_uuid TEXT, actor_name TEXT NOT NULL, action TEXT NOT NULL, detail TEXT NOT NULL, created_at INTEGER NOT NULL)");
            s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_events(created_at DESC)");
        }
    }
    public synchronized void record(UUID uuid, String name, String action, String detail) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("INSERT INTO audit_events(actor_uuid,actor_name,action,detail,created_at) VALUES(?,?,?,?,?)")) {
            p.setString(1, uuid == null ? null : uuid.toString()); p.setString(2, name); p.setString(3, action);
            p.setString(4, detail); p.setLong(5, System.currentTimeMillis()); p.executeUpdate();
        }
    }
    @Override public synchronized void close() { if (connection != null) try { connection.close(); } catch (SQLException ignored) {} }
}