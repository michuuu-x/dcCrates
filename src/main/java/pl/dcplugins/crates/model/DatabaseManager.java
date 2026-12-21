package pl.dcplugins.crates.model;

import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.util.PluginLogger;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private final JavaPlugin plugin;
    private final PluginLogger logger;
    private final String fileName;
    private Connection connection;

    public DatabaseManager(JavaPlugin plugin, PluginLogger logger, String fileName) {
        this.plugin = plugin;
        this.logger = logger;
        this.fileName = fileName;
    }

    public void connect() {
        try {
            Class.forName("org.sqlite.JDBC");
            File dbFile = new File(plugin.getDataFolder(), fileName);
            if (!dbFile.getParentFile().exists()) {
                dbFile.getParentFile().mkdirs();
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            createTables();
        } catch (ClassNotFoundException | SQLException e) {
            logger.warn("Nie udało się połączyć z bazą danych SQLite: " + e.getMessage());
        }
    }

    private void createTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS crate_locations (
                        world TEXT NOT NULL,
                        x INTEGER NOT NULL,
                        y INTEGER NOT NULL,
                        z INTEGER NOT NULL,
                        crate_id TEXT NOT NULL,
                        PRIMARY KEY (world, x, y, z)
                    );
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS virtual_keys (
                        player_uuid TEXT NOT NULL,
                        key_id TEXT NOT NULL,
                        amount INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (player_uuid, key_id)
                    );
                    """);
            // Wygrane nagród z limitem/cooldownem; scope = "global" albo UUID gracza
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS reward_stats (
                        scope TEXT NOT NULL,
                        crate_id TEXT NOT NULL,
                        reward_id TEXT NOT NULL,
                        wins INTEGER NOT NULL DEFAULT 0,
                        last_win INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (scope, crate_id, reward_id)
                    );
                    """);
            // Ostatnie otwarcie skrzynki z cooldownem; scope = "global" albo UUID gracza
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS crate_cooldowns (
                        scope TEXT NOT NULL,
                        crate_id TEXT NOT NULL,
                        last_open INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (scope, crate_id)
                    );
                    """);
            // Klucze, które nie zmieściły się w ekwipunku albo zostały dane graczowi offline
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS unclaimed_keys (
                        player_uuid TEXT NOT NULL,
                        key_id TEXT NOT NULL,
                        amount INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (player_uuid, key_id)
                    );
                    """);
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            logger.warn("Błąd podczas zamykania połączenia z bazą danych: " + e.getMessage());
        }
    }
}
