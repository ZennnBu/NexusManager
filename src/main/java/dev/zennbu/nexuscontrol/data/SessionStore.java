package dev.zennbu.nexuscontrol.data;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SessionStore implements AutoCloseable {
    private final String jdbcUrl;
    private Connection connection;

    public SessionStore(File databaseFile) {
        this.jdbcUrl = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
    }

    public synchronized void initialize() throws SQLException {
        connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS player_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, player_name TEXT NOT NULL, event TEXT NOT NULL CHECK(event IN ('JOIN','LEAVE')), event_time INTEGER NOT NULL)");
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_player_sessions_uuid_time ON player_sessions(uuid, event_time)");
        }
    }

    public synchronized void record(UUID uuid, String name, String event, long timestamp) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO player_sessions(uuid, player_name, event, event_time) VALUES(?,?,?,?)")) {
            statement.setString(1, uuid.toString());
            statement.setString(2, name);
            statement.setString(3, event);
            statement.setLong(4, timestamp);
            statement.executeUpdate();
        }
    }

    public synchronized List<SessionEvent> queryRecent(int limit) throws SQLException {
        List<SessionEvent> events = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT uuid, player_name, event, event_time FROM player_sessions ORDER BY event_time DESC LIMIT ?")) {
            statement.setInt(1, Math.max(1, Math.min(limit, 200)));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    events.add(new SessionEvent(UUID.fromString(rs.getString("uuid")),
                            rs.getString("player_name"), rs.getString("event"), rs.getLong("event_time")));
                }
            }
        }
        return List.copyOf(events);
    }

    public record SessionEvent(UUID uuid, String playerName, String event, long timestamp) { }

    @Override public synchronized void close() {
        if (connection != null) {
            try { connection.close(); } catch (SQLException ignored) { }
        }
    }
}
