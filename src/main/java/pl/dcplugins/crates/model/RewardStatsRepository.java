package pl.dcplugins.crates.model;

import pl.dcplugins.crates.util.PluginLogger;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Wygrane nagród z limitem albo cooldownem ({@code reward_stats}). Wszystkie wiersze są trzymane w pamięci
 * (wczytane przy starcie), więc losowanie nie czyta bazy; każda wygrana jest od razu zapisywana.
 */
public class RewardStatsRepository {

    /** Scope wierszy liczonych dla całego serwera (dla gracza scope = jego UUID). */
    public static final String GLOBAL = "global";

    /** Liczba wygranych i czas ostatniej (ms). */
    public record Stat(int wins, long lastWin) {
        public static final Stat EMPTY = new Stat(0, 0);
    }

    private final DatabaseManager db;
    private final PluginLogger logger;
    private final Map<String, Stat> cache = new HashMap<>();

    public RewardStatsRepository(DatabaseManager db, PluginLogger logger) {
        this.db = db;
        this.logger = logger;
    }

    public void load() {
        cache.clear();
        if (db.getConnection() == null) return;
        try (Statement statement = db.getConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT scope, crate_id, reward_id, wins, last_win FROM reward_stats")) {
            while (rs.next()) {
                cache.put(key(rs.getString("scope"), rs.getString("crate_id"), rs.getString("reward_id")),
                        new Stat(rs.getInt("wins"), rs.getLong("last_win")));
            }
        } catch (SQLException e) {
            logger.warn("Nie udało się wczytać statystyk nagród: " + e.getMessage());
        }
    }

    public Stat get(String scope, String crateId, String rewardId) {
        return cache.getOrDefault(key(scope, crateId, rewardId), Stat.EMPTY);
    }

    /** Dolicza wygraną w danym scope. */
    public void recordWin(String scope, String crateId, String rewardId, long now) {
        Stat stat = new Stat(get(scope, crateId, rewardId).wins() + 1, now);
        cache.put(key(scope, crateId, rewardId), stat);
        String sql = """
                INSERT INTO reward_stats (scope, crate_id, reward_id, wins, last_win) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(scope, crate_id, reward_id) DO UPDATE SET wins = excluded.wins, last_win = excluded.last_win
                """;
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, scope);
            statement.setString(2, crateId);
            statement.setString(3, rewardId);
            statement.setInt(4, stat.wins());
            statement.setLong(5, stat.lastWin());
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się zapisać wygranej nagrody: " + e.getMessage());
        }
    }

    /** Zeruje limity i cooldowny nagrody (wszystkie scope). */
    public void reset(String crateId, String rewardId) {
        cache.keySet().removeIf(key -> key.endsWith("|" + crateId + "|" + rewardId));
        try (PreparedStatement statement = db.getConnection().prepareStatement(
                "DELETE FROM reward_stats WHERE crate_id = ? AND reward_id = ?")) {
            statement.setString(1, crateId);
            statement.setString(2, rewardId);
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się wyzerować statystyk nagrody: " + e.getMessage());
        }
    }

    private static String key(String scope, String crateId, String rewardId) {
        return scope + "|" + crateId + "|" + rewardId;
    }
}
