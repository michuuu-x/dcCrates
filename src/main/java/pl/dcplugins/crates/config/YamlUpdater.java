package pl.dcplugins.crates.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Dopisuje do pliku na serwerze brakujące klucze z domyślnego pliku w jarze (razem z komentarzami).
 * Istniejących wartości nie rusza. Klucz pomijany jest też wtedy, gdy któryś z jego rodziców
 * jest na serwerze zwykłą wartością, a nie sekcją (np. stara wiadomość jako string zamiast
 * sekcji z kanałami) - taki skrócony zapis jest wciąż obsługiwany.
 */
public final class YamlUpdater {

    private YamlUpdater() {
    }

    /** @return true, jeśli coś dopisano (plik trzeba zapisać) */
    public static boolean addMissing(JavaPlugin plugin, String resource, FileConfiguration config) {
        YamlConfiguration defaults = loadResource(plugin, resource);
        if (defaults == null) {
            return false;
        }
        boolean changed = false;
        for (String path : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(path) || config.contains(path) || blockedByValue(config, path)) {
                continue;
            }
            config.set(path, defaults.get(path));
            config.setComments(path, defaults.getComments(path));
            config.setInlineComments(path, defaults.getInlineComments(path));
            changed = true;
        }
        return changed;
    }

    public static YamlConfiguration loadResource(JavaPlugin plugin, String resource) {
        InputStream stream = plugin.getResource(resource);
        if (stream == null) {
            return null;
        }
        return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    private static boolean blockedByValue(ConfigurationSection config, String path) {
        int dot = path.indexOf('.');
        while (dot >= 0) {
            String parent = path.substring(0, dot);
            if (config.contains(parent) && !config.isConfigurationSection(parent)) {
                return true;
            }
            dot = path.indexOf('.', dot + 1);
        }
        return false;
    }
}
