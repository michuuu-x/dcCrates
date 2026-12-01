package pl.dcplugins.crates.storage;

import pl.dcplugins.crates.util.PluginLogger;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Przechowuje liczbę kluczy "wirtualnych" (niebędących fizycznym przedmiotem)
 * posiadanych przez każdego gracza - per typ klucza.
 */
public class VirtualKeyRepository {

    private final DatabaseManager db;
    private final PluginLogger logger;

    public VirtualKeyRepository(DatabaseManager db, PluginLogger logger) {
        this.db = db;
        this.logger = logger;
    }

    public int getAmount(UUID playerId, String keyId) {
        String sql = "SELECT amount FROM virtual_keys WHERE player_uuid = ? AND key_id = ?";
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, playerId.toString());
            statement.setString(2, keyId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("amount");
                }
            }
        } catch (SQLException e) {
            logger.warn("Nie udało się odczytać liczby kluczy wirtualnych: " + e.getMessage());
        }
        return 0;
    }

    public void setAmount(UUID playerId, String keyId, int amount) {
        String sql = """
                INSERT INTO virtual_keys (player_uuid, key_id, amount) VALUES (?, ?, ?)
                ON CONFLICT(player_uuid, key_id) DO UPDATE SET amount = excluded.amount
                """;
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, playerId.toString());
            statement.setString(2, keyId);
            statement.setInt(3, Math.max(0, amount));
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się zapisać liczby kluczy wirtualnych: " + e.getMessage());
        }
    }

    /**
     * Dodaje (lub odejmuje, przy ujemnym delta) do aktualnej liczby kluczy wirtualnych gracza.
     */
    public void addAmount(UUID playerId, String keyId, int delta) {
        int current = getAmount(playerId, keyId);
        setAmount(playerId, keyId, current + delta);
    }
}
