package pl.dcplugins.crates.integration;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Jedyne miejsce w pluginie, które rozmawia z PlaceholderAPI (opcjonalna zależność). Rejestruje też własne
 * placeholdery {@code %dccrates_...%}; bez PlaceholderAPI na serwerze podstawia tylko je (wewnętrznie).
 */
public class PlaceholderApiHook {

    static final String IDENTIFIER = "dccrates";
    private static final String PLUGIN_NAME = "PlaceholderAPI";
    private static final Pattern INTERNAL = Pattern.compile("%" + IDENTIFIER + "_([^%]+)%");

    private BiFunction<OfflinePlayer, String, String> internal;

    public boolean available() {
        return Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }

    /** Ustawia źródło placeholderów %dccrates_...% i rejestruje je w PlaceholderAPI, jeśli jest. */
    public void registerExpansion(JavaPlugin plugin, BiFunction<OfflinePlayer, String, String> resolver) {
        this.internal = resolver;
        if (!available()) return;
        try {
            new CratesPlaceholderExpansion(plugin, resolver).register();
        } catch (NoClassDefFoundError error) {
            // PlaceholderAPI bez wymaganego API - zostaje podstawianie wewnętrzne.
        }
    }

    /** Podstawia placeholdery %...%; {@code player} może być null (placeholdery serwerowe). */
    public String apply(OfflinePlayer player, String text) {
        if (text == null || text.indexOf('%') < 0) {
            return text;
        }
        if (available()) {
            try {
                return PlaceholderAPI.setPlaceholders(player, text);
            } catch (NoClassDefFoundError error) {
                // spadamy do podstawiania wewnętrznego
            }
        }
        return applyInternal(player, text);
    }

    private String applyInternal(OfflinePlayer player, String text) {
        if (internal == null) return text;
        Matcher matcher = INTERNAL.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String value = internal.apply(player, matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? matcher.group() : value));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
