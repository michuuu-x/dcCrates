package pl.dcplugins.crates.model;

import pl.dcplugins.crates.util.PluginLogger;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Nieodebrane klucze ({@code unclaimed_keys}): fizyczne klucze, które nie zmieściły się w ekwipunku,
 * albo dane graczowi offline. Gracz odbiera je komendą {@code /crates key redeem} (albo po wejściu na serwer).
 */
public class UnclaimedKeyRepository {

    private final DatabaseManager db;
    private final PluginLogger logger;

    public UnclaimedKeyRepository(DatabaseManager db, PluginLogger logger) {
        this.db = db;
        this.logger = logger;
    }

    /** Wszystkie nieodebrane klucze gracza: ID klucza -> ilość. */
    public Map<String, Integer> getAll(UUID playerId) {
        Map<String, Integer> result = new LinkedHashMap<>();
        if (db.getConnection() == null) return result;
        String sql = "SELECT key_id, amount FROM unclaimed_keys WHERE player_uuid = ? AND amount > 0";
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, playerId.toString());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString("key_id"), rs.getInt("amount"));
                }
            }
        } catch (SQLException e) {
            logger.warn("Nie udało się odczytać nieodebranych kluczy: " + e.getMessage());
        }
        return result;
    }

    public int getAmount(UUID playerId, String keyId) {
        return getAll(playerId).getOrDefault(keyId, 0);
    }

    public void setAmount(UUID playerId, String keyId, int amount) {
        String sql = """
                INSERT INTO unclaimed_keys (player_uuid, key_id, amount) VALUES (?, ?, ?)
                ON CONFLICT(player_uuid, key_id) DO UPDATE SET amount = excluded.amount
                """;
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, playerId.toString());
            statement.setString(2, keyId);
            statement.setInt(3, Math.max(0, amount));
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się zapisać nieodebranych kluczy: " + e.getMessage());
        }
    }

    public void addAmount(UUID playerId, String keyId, int delta) {
        setAmount(playerId, keyId, getAmount(playerId, keyId) + delta);
    }
}
