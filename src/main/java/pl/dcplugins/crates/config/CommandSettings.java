package pl.dcplugins.crates.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * command-settings.yml: nazwa, opis i aliasy komendy oraz aliasy jej podkomend.
 */
public class CommandSettings {

    private static final int CURRENT_VERSION = 1;
    private static final String RESOURCE = "command-settings.yml";

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final File file;
    private FileConfiguration config;
    private final Map<String, String> subcommandAliases = new HashMap<>();
    private final Map<String, String> keySubcommandAliases = new HashMap<>();

    public CommandSettings(JavaPlugin plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.file = new File(plugin.getDataFolder(), RESOURCE);
    }

    public void load() {
        boolean created = !file.exists();
        if (created) {
            plugin.saveResource(RESOURCE, false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        boolean changed = created && takeOverLegacyCommandSection();
        changed |= YamlUpdater.addMissing(plugin, RESOURCE, config);
        if (config.getInt("version", 0) < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
            changed = true;
        }
        if (changed) {
            save();
        }
        readAliases("subcommands", subcommandAliases);
        readAliases("key-subcommands", keySubcommandAliases);
    }

    /** Przenosi opis i aliasy z dawnej sekcji "command" w config.yml (do wersji 0.1.0). */
    private boolean takeOverLegacyCommandSection() {
        FileConfiguration legacy = configManager.raw();
        ConfigurationSection section = legacy.getConfigurationSection("command");
        if (section == null) {
            return false;
        }
        if (section.contains("description")) {
            config.set("command.description", section.getString("description"));
        }
        if (section.contains("aliases")) {
            config.set("command.aliases", section.getStringList("aliases"));
        }
        legacy.set("command", null);
        configManager.save();
        return true;
    }

    private void readAliases(String root, Map<String, String> target) {
        target.clear();
        ConfigurationSection section = config.getConfigurationSection(root);
        if (section == null) {
            return;
        }
        for (String name : section.getKeys(false)) {
            for (String alias : section.getStringList(name + ".aliases")) {
                target.put(alias.toLowerCase(Locale.ROOT), name);
            }
        }
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać " + RESOURCE + ": " + e.getMessage());
        }
    }

    public String getName() {
        return config.getString("command.name", "crates");
    }

    public String getDescription() {
        return config.getString("command.description", "");
    }

    public List<String> getAliases() {
        return config.getStringList("command.aliases");
    }

    /** Zamienia alias podkomendy na jej nazwę (bez zmian, jeśli to nie alias). */
    public String resolveSubcommand(String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        return subcommandAliases.getOrDefault(lower, lower);
    }

    /** Zamienia alias akcji /crates key ... na jej nazwę. */
    public String resolveKeySubcommand(String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        return keySubcommandAliases.getOrDefault(lower, lower);
    }
}
