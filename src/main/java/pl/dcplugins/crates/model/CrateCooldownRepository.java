package pl.dcplugins.crates.model;

import pl.dcplugins.crates.util.PluginLogger;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Czas ostatniego otwarcia skrzynek z cooldownem ({@code crate_cooldowns}): scope {@code global} albo UUID gracza.
 * Trzymane w pamięci (wczytane przy starcie), każda zmiana od razu zapisywana.
 */
public class CrateCooldownRepository {

    private final DatabaseManager db;
    private final PluginLogger logger;
    private final Map<String, Long> cache = new HashMap<>();

    public CrateCooldownRepository(DatabaseManager db, PluginLogger logger) {
        this.db = db;
        this.logger = logger;
    }

    public void load() {
        cache.clear();
        if (db.getConnection() == null) return;
        try (Statement statement = db.getConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT scope, crate_id, last_open FROM crate_cooldowns")) {
            while (rs.next()) {
                cache.put(key(rs.getString("scope"), rs.getString("crate_id")), rs.getLong("last_open"));
            }
        } catch (SQLException e) {
            logger.warn("Nie udało się wczytać cooldownów skrzynek: " + e.getMessage());
        }
    }

    /** Czas ostatniego otwarcia (ms) albo 0. */
    public long lastOpen(String scope, String crateId) {
        return cache.getOrDefault(key(scope, crateId), 0L);
    }

    public void setLastOpen(String scope, String crateId, long now) {
        cache.put(key(scope, crateId), now);
        String sql = """
                INSERT INTO crate_cooldowns (scope, crate_id, last_open) VALUES (?, ?, ?)
                ON CONFLICT(scope, crate_id) DO UPDATE SET last_open = excluded.last_open
                """;
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, scope);
            statement.setString(2, crateId);
            statement.setLong(3, now);
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się zapisać cooldownu skrzynki: " + e.getMessage());
        }
    }

    private static String key(String scope, String crateId) {
        return scope + "|" + crateId;
    }
}
