package com.horizont.quests.util;

import java.nio.file.Path;
import java.sql.*;
import java.util.logging.Logger;

public class Database {
    private static final Logger log = Logger.getLogger("HorizontQuests.Database");
    private Connection connection;

    public Database(Path dbFile) {
        try {
            String url = "jdbc:sqlite:" + dbFile.toAbsolutePath().toString();
            this.connection = DriverManager.getConnection(url);
            // Enable WAL mode for better concurrency
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL;");
                stmt.execute("PRAGMA busy_timeout=5000;");
                stmt.execute("PRAGMA foreign_keys=ON;");
            }
            log.info("§aБаза данных подключена: " + dbFile.getFileName());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to connect to database", e);
        }
    }

    public void initTables() {
        String sql = """
            CREATE TABLE IF NOT EXISTS player_quests (
                player_uuid TEXT NOT NULL,
                quest_id TEXT NOT NULL,
                status TEXT NOT NULL,
                started_at TEXT NOT NULL,
                completed_at TEXT,
                progress_data TEXT,
                PRIMARY KEY (player_uuid, quest_id)
            );
            
            CREATE TABLE IF NOT EXISTS quest_cooldowns (
                player_uuid TEXT NOT NULL,
                quest_id TEXT NOT NULL,
                expires_at INTEGER NOT NULL,
                PRIMARY KEY (player_uuid, quest_id)
            );
            
            CREATE TABLE IF NOT EXISTS quest_boards (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                location TEXT NOT NULL,
                category TEXT NOT NULL,
                quest_ids TEXT
            );
            
            CREATE TABLE IF NOT EXISTS npc_data (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                location TEXT NOT NULL,
                skin TEXT,
                traits TEXT,
                quest_ids TEXT
            );
            
            CREATE TABLE IF NOT EXISTS player_variables (
                player_uuid TEXT NOT NULL,
                key TEXT NOT NULL,
                value TEXT,
                PRIMARY KEY (player_uuid, key)
            );
            
            CREATE INDEX IF NOT EXISTS idx_player_quests_status ON player_quests(status);
            CREATE INDEX IF NOT EXISTS idx_cooldowns_expires ON quest_cooldowns(expires_at);
            """;
        
        try (Statement stmt = connection.createStatement()) {
            for (String s : sql.split(";")) {
                String trimmed = s.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
            log.info("§aТаблицы базы данных инициализированы");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize tables", e);
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                log.info("§cБаза данных закрыта");
            }
        } catch (SQLException e) {
            log.severe("Ошибка закрытия БД: " + e.getMessage());
        }
    }

    // Helper methods for common operations
    public void executeUpdate(String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.executeUpdate();
        }
    }

    public ResultSet executeQuery(String sql, Object... params) throws SQLException {
        PreparedStatement stmt = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
        return stmt.executeQuery();
    }

    public boolean tableExists(String tableName) {
        try (ResultSet rs = connection.getMetaData().getTables(null, null, tableName, null)) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }
}