package pl.dcplugins.crates.storage;

import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.util.PluginLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CrateLocationRepository {

    private final DatabaseManager db;
    private final PluginLogger logger;

    public CrateLocationRepository(DatabaseManager db, PluginLogger logger) {
        this.db = db;
        this.logger = logger;
    }

    public List<CrateLocation> loadAll() {
        List<CrateLocation> result = new ArrayList<>();
        String sql = "SELECT world, x, y, z, crate_id FROM crate_locations";
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add(new CrateLocation(
                        rs.getString("world"),
                        rs.getInt("x"),
                        rs.getInt("y"),
                        rs.getInt("z"),
                        rs.getString("crate_id")
                ));
            }
        } catch (SQLException e) {
            logger.warn("Nie udało się wczytać lokalizacji skrzynek: " + e.getMessage());
        }
        return result;
    }

    public void save(CrateLocation location) {
        String sql = """
                INSERT INTO crate_locations (world, x, y, z, crate_id) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(world, x, y, z) DO UPDATE SET crate_id = excluded.crate_id
                """;
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, location.getWorld());
            statement.setInt(2, location.getX());
            statement.setInt(3, location.getY());
            statement.setInt(4, location.getZ());
            statement.setString(5, location.getCrateId());
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się zapisać lokalizacji skrzynki: " + e.getMessage());
        }
    }

    public void delete(String world, int x, int y, int z) {
        String sql = "DELETE FROM crate_locations WHERE world = ? AND x = ? AND y = ? AND z = ?";
        try (PreparedStatement statement = db.getConnection().prepareStatement(sql)) {
            statement.setString(1, world);
            statement.setInt(2, x);
            statement.setInt(3, y);
            statement.setInt(4, z);
            statement.executeUpdate();
        } catch (SQLException e) {
            logger.warn("Nie udało się usunąć lokalizacji skrzynki: " + e.getMessage());
        }
    }
}
