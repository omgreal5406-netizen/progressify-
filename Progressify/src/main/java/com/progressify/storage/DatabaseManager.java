package com.progressify.storage;

import com.progressify.ProgressifyPlugin;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseManager {
    private final ProgressifyPlugin plugin;
    private final String type;
    private final String url;
    private final String user;
    private final String password;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Progressify-DB");
        t.setDaemon(true);
        return t;
    });

    public DatabaseManager(ProgressifyPlugin plugin) {
        this.plugin = plugin;
        FileConfiguration config = plugin.getConfig();
        this.type = config.getString("database.type", "sqlite").toLowerCase();
        if ("mysql".equals(type)) {
            String host = config.getString("database.mysql.host", "localhost");
            int port = config.getInt("database.mysql.port", 3306);
            String db = config.getString("database.mysql.database", "progressify");
            this.user = config.getString("database.mysql.username", "root");
            this.password = config.getString("database.mysql.password", "");
            this.url = "jdbc:mysql://" + host + ":" + port + "/" + db
                + "?useSSL=false&characterEncoding=utf8&serverTimezone=UTC";
        } else {
            this.user = null;
            this.password = null;
            File dbFile = new File(plugin.getDataFolder(), config.getString("database.sqlite-file", "progress.db"));
            this.url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        }
    }

    private Connection open() throws SQLException {
        Connection conn;
        if ("mysql".equals(type)) {
            conn = DriverManager.getConnection(url, user, password);
        } else {
            conn = DriverManager.getConnection(url);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL");
                stmt.execute("PRAGMA synchronous=NORMAL");
            }
        }
        return conn;
    }

    public void init() {
        executor.execute(() -> {
            boolean mysql = "mysql".equals(type);
            String autoId = mysql ? "INTEGER PRIMARY KEY AUTO_INCREMENT" : "INTEGER PRIMARY KEY AUTOINCREMENT";
            try (Connection conn = open(); Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS progressify_progress ("
                    + "uuid VARCHAR(36) NOT NULL,"
                    + "task_id VARCHAR(64) NOT NULL,"
                    + "progress BIGINT NOT NULL DEFAULT 0,"
                    + "PRIMARY KEY (uuid, task_id))");
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS progressify_ranks ("
                    + "uuid VARCHAR(36) PRIMARY KEY,"
                    + "rank VARCHAR(64) NOT NULL,"
                    + "promoted_at BIGINT NOT NULL)");
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS progressify_rank_history ("
                    + "id " + autoId + ","
                    + "uuid VARCHAR(36) NOT NULL,"
                    + "old_rank VARCHAR(64),"
                    + "new_rank VARCHAR(64),"
                    + "promoted_at BIGINT NOT NULL)");
                plugin.getLogger().info("Database initialized (" + type + ").");
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            }
        });
    }

    public void loadPlayerProgress(UUID uuid, java.util.function.Consumer<Map<String, Long>> callback) {
        executor.execute(() -> {
            Map<String, Long> result = new HashMap<>();
            try (Connection conn = open();
                 PreparedStatement ps = conn.prepareStatement(
                     "SELECT task_id, progress FROM progressify_progress WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.put(rs.getString(1), rs.getLong(2));
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().warning("Failed to load progress for " + uuid + ": " + e.getMessage());
            }
            Map<String, Long> immutable = Map.copyOf(result);
            plugin.getServer().getScheduler().runTask(plugin, () -> callback.accept(immutable));
        });
    }

    public void savePlayerProgress(UUID uuid, Map<String, Long> progress) {
        if (progress.isEmpty()) return;
        boolean mysql = "mysql".equals(type);
        String sql = mysql
            ? "INSERT INTO progressify_progress (uuid, task_id, progress) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE progress = VALUES(progress)"
            : "INSERT OR REPLACE INTO progressify_progress (uuid, task_id, progress) VALUES (?, ?, ?)";
        executor.execute(() -> {
            try (Connection conn = open();
                 PreparedStatement upsert = conn.prepareStatement(sql)) {
                for (Map.Entry<String, Long> entry : progress.entrySet()) {
                    upsert.setString(1, uuid.toString());
                    upsert.setString(2, entry.getKey());
                    upsert.setLong(3, entry.getValue());
                    upsert.addBatch();
                }
                upsert.executeBatch();
            } catch (SQLException e) {
                plugin.getLogger().warning("Failed to save progress for " + uuid + ": " + e.getMessage());
            }
        });
    }

    public void recordRankHistory(UUID uuid, String oldRank, String newRank) {
        executor.execute(() -> {
            try (Connection conn = open();
                 PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO progressify_rank_history (uuid, old_rank, new_rank, promoted_at) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, uuid.toString());
                ps.setString(2, oldRank);
                ps.setString(3, newRank);
                ps.setLong(4, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().warning("Failed to record rank history: " + e.getMessage());
            }
        });
    }

    public void shutdown() {
        executor.shutdown();
    }
}
