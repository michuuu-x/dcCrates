package pl.dcplugins.crates.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.model.Rarity;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Definicje poziomów rzadkości nagród (np. Common, Rare, Legendary) - plik startowy
 * z sensownymi wartościami domyślnymi, w pełni edytowalny przez admina.
 */
public class RaritiesConfig {

    private static final int CURRENT_VERSION = 1;

    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;
    private final Map<String, Rarity> rarities = new LinkedHashMap<>();

    public RaritiesConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "rarities.yml");
    }

    public void load() {
        if (!file.exists()) {
            plugin.saveResource("rarities.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        migrate();
        rarities.clear();

        ConfigurationSection section = config.getConfigurationSection("rarities");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;
            rarities.put(id, new Rarity(id, s.getString("display-name", id), s.getBoolean("glow", false), s.getDouble("weight", 1.0)));
        }
    }

    public void reload() {
        load();
    }

    private void migrate() {
        int version = config.getInt("version", 0);
        if (version < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
            save();
        }
    }

    public void save() {
        config.set("version", CURRENT_VERSION);
        for (Rarity rarity : rarities.values()) {
            String path = "rarities." + rarity.getId();
            config.set(path + ".display-name", rarity.getDisplayName());
            config.set(path + ".glow", rarity.isGlow());
            config.set(path + ".weight", rarity.getWeight());
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać rarities.yml: " + e.getMessage());
        }
    }

    public Map<String, Rarity> getRarities() {
        return rarities;
    }

    public Rarity get(String id) {
        return id == null ? null : rarities.get(id);
    }

    public void put(Rarity rarity) {
        rarities.put(rarity.getId(), rarity);
    }

    public void remove(String id) {
        rarities.remove(id);
        config.set("rarities." + id, null);
    }
}
