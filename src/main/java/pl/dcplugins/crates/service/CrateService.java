package pl.dcplugins.crates.service;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import pl.dcplugins.crates.config.CratesConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.model.CrateLocationRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CrateService {

    private final CratesConfig cratesConfig;
    private final CrateLocationRepository locationRepository;
    private final Map<String, CrateLocation> locationsByKey = new HashMap<>();

    public CrateService(CratesConfig cratesConfig, CrateLocationRepository locationRepository) {
        this.cratesConfig = cratesConfig;
        this.locationRepository = locationRepository;
    }

    public void loadLocations() {
        locationsByKey.clear();
        List<CrateLocation> all = locationRepository.loadAll();
        for (CrateLocation location : all) {
            locationsByKey.put(location.key(), location);
        }
    }

    public Crate get(String id) {
        return cratesConfig.get(id);
    }

    public Map<String, Crate> getAll() {
        return cratesConfig.getCrates();
    }

    public Crate create(String id, Material blockMaterial) {
        Crate crate = new Crate(id, id, blockMaterial, null);
        cratesConfig.put(crate);
        cratesConfig.save();
        return crate;
    }

    public void delete(String id) {
        cratesConfig.remove(id);
        cratesConfig.save();
    }

    public void save(Crate crate) {
        cratesConfig.put(crate);
        cratesConfig.save();
    }

    public boolean bindBlock(Block block, String crateId) {
        CrateLocation location = new CrateLocation(
                block.getWorld().getName(), block.getX(), block.getY(), block.getZ(), crateId
        );
        if (locationsByKey.containsKey(location.key())) {
            return false;
        }
        locationsByKey.put(location.key(), location);
        locationRepository.save(location);
        return true;
    }

    public void unbindBlock(Block block) {
        String key = keyOf(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        locationsByKey.remove(key);
        locationRepository.delete(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public CrateLocation getLocation(Block block) {
        return locationsByKey.get(keyOf(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()));
    }

    /** Lokalizacja po kluczu {@link CrateLocation#key()}; null, gdy nic tam nie jest powiązane. */
    public CrateLocation getLocation(String key) {
        return locationsByKey.get(key);
    }

    public Crate getCrateAt(Block block) {
        CrateLocation location = getLocation(block);
        if (location == null) return null;
        return get(location.getCrateId());
    }

    public List<CrateLocation> getAllLocations() {
        return locationsByKey.values().stream().toList();
    }

    public List<CrateLocation> getLocationsForCrate(String crateId) {
        return locationsByKey.values().stream().filter(l -> l.getCrateId().equals(crateId)).toList();
    }

    /**
     * Usuwa wszystkie fizyczne powiązania bloków z daną skrzynką (np. przed usunięciem
     * samej skrzynki), zwracając listę usuniętych lokalizacji, żeby wywołujący mógł
     * dodatkowo posprzątać powiązane hologramy.
     */
    public List<CrateLocation> unbindAllForCrate(String crateId) {
        List<CrateLocation> toRemove = getLocationsForCrate(crateId);
        for (CrateLocation location : toRemove) {
            locationsByKey.remove(location.key());
            locationRepository.delete(location.getWorld(), location.getX(), location.getY(), location.getZ());
        }
        return toRemove;
    }

    public Location toBukkitLocation(CrateLocation location) {
        org.bukkit.World world = org.bukkit.Bukkit.getWorld(location.getWorld());
        if (world == null) return null;
        return new Location(world, location.getX() + 0.5, location.getY(), location.getZ() + 0.5);
    }

    private String keyOf(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }
}
