package pl.dcplugins.crates.integration;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

/**
 * Jedyne miejsce w pluginie, które rozmawia z PlaceholderAPI (opcjonalna zależność).
 * Bez PlaceholderAPI na serwerze tekst wraca bez zmian.
 */
public class PlaceholderApiHook {

    private static final String PLUGIN_NAME = "PlaceholderAPI";

    public boolean available() {
        return Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }

    /** Podstawia placeholdery %...%; {@code player} może być null (placeholdery serwerowe). */
    public String apply(OfflinePlayer player, String text) {
        if (text == null || text.indexOf('%') < 0 || !available()) {
            return text;
        }
        try {
            return PlaceholderAPI.setPlaceholders(player, text);
        } catch (NoClassDefFoundError error) {
            return text;
        }
    }
}
