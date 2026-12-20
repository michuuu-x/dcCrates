package pl.dcplugins.crates.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.model.CrateKey;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class KeysConfig {

    private static final int CURRENT_VERSION = 2;

    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;
    private final Map<String, CrateKey> keys = new LinkedHashMap<>();

    public KeysConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "keys.yml");
    }

    public void load() {
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Nie udało się utworzyć keys.yml: " + e.getMessage());
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        migrate();
        keys.clear();

        ConfigurationSection section = config.getConfigurationSection("keys");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;
            // material: zwykły materiał albo nexo:<id> (wtedy materiał zapasowy to TRIPWIRE_HOOK)
            String materialSpec = s.getString("material", "TRIPWIRE_HOOK");
            String nexoId = NexoHook.configId(materialSpec);
            Material material = nexoId == null ? Material.matchMaterial(materialSpec) : null;
            if (material == null) material = Material.TRIPWIRE_HOOK;

            CrateKey key = new CrateKey(
                    id,
                    material,
                    s.getString("display-name"), // brak = szablon key-template z config.yml
                    s.isList("lore") ? s.getStringList("lore") : null,
                    s.getBoolean("glow", false),
                    s.getString("linked-crate-id")
            );
            key.setNexoId(nexoId);
            key.setVirtual(s.getBoolean("virtual", false));
            key.setStackable(s.getBoolean("stackable", true));
            keys.put(id, key);
        }
    }

    public void reload() {
        load();
    }

    private void migrate() {
        int version = config.getInt("version", 0);
        if (version < 2) {
            migrateToTemplate();
        }
        if (version < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
            try {
                config.save(file);
            } catch (IOException e) {
                plugin.getLogger().warning("Nie udało się zapisać keys.yml: " + e.getMessage());
            }
        }
    }

    /**
     * v1 -> v2: nieedytowana nazwa (równa ID klucza) i puste lore - wartości, z którymi klucz powstawał -
     * są usuwane, żeby klucz używał szablonu key-template z config.yml.
     */
    private void migrateToTemplate() {
        ConfigurationSection section = config.getConfigurationSection("keys");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;
            if (id.equals(s.getString("display-name"))) s.set("display-name", null);
            if (s.getStringList("lore").isEmpty()) s.set("lore", null);
        }
    }

    public void save() {
        config.set("version", CURRENT_VERSION);
        for (CrateKey key : keys.values()) {
            String path = "keys." + key.getId();
            config.set(path + ".material", key.getNexoId() != null
                    ? NexoHook.PREFIX + key.getNexoId() : key.getMaterial().name());
            config.set(path + ".display-name", key.getDisplayName());
            config.set(path + ".lore", key.getLore());
            config.set(path + ".glow", key.isGlow());
            config.set(path + ".linked-crate-id", key.getLinkedCrateId());
            config.set(path + ".virtual", key.isVirtual());
            config.set(path + ".stackable", key.isStackable());
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać keys.yml: " + e.getMessage());
        }
    }

    public Map<String, CrateKey> getKeys() {
        return keys;
    }

    public CrateKey get(String id) {
        return keys.get(id);
    }

    public void put(CrateKey key) {
        keys.put(key.getId(), key);
    }

    public void remove(String id) {
        keys.remove(id);
        config.set("keys." + id, null);
    }
}
