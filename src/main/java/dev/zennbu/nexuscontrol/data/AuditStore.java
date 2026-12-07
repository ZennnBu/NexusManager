package dev.zennbu.nexuscontrol.data;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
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
            p.setString(1, uuid == null ? null : uuid.toString());
            p.setString(2, name);
            p.setString(3, action);
            p.setString(4, detail);
            p.setLong(5, System.currentTimeMillis());
            p.executeUpdate();
        }
    }

    public synchronized List<AuditEntry> recent(int limit) throws SQLException {
        List<AuditEntry> entries = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT actor_name, action, detail, created_at FROM audit_events ORDER BY created_at DESC LIMIT ?")) {
            p.setInt(1, Math.max(1, Math.min(limit, 200)));
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    entries.add(new AuditEntry(rs.getString("actor_name"), rs.getString("action"),
                            rs.getString("detail"), rs.getLong("created_at")));
                }
            }
        }
        return List.copyOf(entries);
    }


    public synchronized List<StaffSummary> staffSummarySince(long since) throws SQLException {
        List<StaffSummary> result = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT actor_name, COUNT(*) AS total, MAX(created_at) AS last_action FROM audit_events WHERE created_at >= ? GROUP BY actor_name ORDER BY total DESC LIMIT 30")) {
            p.setLong(1, since);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) result.add(new StaffSummary(rs.getString("actor_name"),
                        rs.getInt("total"), rs.getLong("last_action")));
            }
        }
        return List.copyOf(result);
    }

    public record StaffSummary(String actor, int actions, long lastAction) { }

    public record AuditEntry(String actor, String action, String detail, long timestamp) { }

    @Override public synchronized void close() {
        if (connection != null) try { connection.close(); } catch (SQLException ignored) { }
    }
}
