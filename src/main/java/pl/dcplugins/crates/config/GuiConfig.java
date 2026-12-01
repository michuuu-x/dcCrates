package pl.dcplugins.crates.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

public class GuiConfig {

    private static final int CURRENT_VERSION = 1;

    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;

    public GuiConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "gui.yml");
    }

    public void load() {
        if (!file.exists()) {
            plugin.saveResource("gui.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        migrate();
    }

    public void reload() {
        load();
    }

    private void migrate() {
        boolean changed = YamlUpdater.addMissing(plugin, "gui.yml", config);
        if (config.getInt("version", 0) < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
            changed = true;
        }
        if (changed) {
            save();
        }
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać gui.yml: " + e.getMessage());
        }
    }

    public FileConfiguration raw() {
        return config;
    }
}
