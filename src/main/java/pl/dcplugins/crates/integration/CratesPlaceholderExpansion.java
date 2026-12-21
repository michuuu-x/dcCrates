package pl.dcplugins.crates.integration;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiFunction;

/** Rozszerzenie PlaceholderAPI {@code %dccrates_...%}; wartości liczy serwis podany przez {@link PlaceholderApiHook}. */
final class CratesPlaceholderExpansion extends PlaceholderExpansion {

    private final JavaPlugin plugin;
    private final BiFunction<OfflinePlayer, String, String> resolver;

    CratesPlaceholderExpansion(JavaPlugin plugin, BiFunction<OfflinePlayer, String, String> resolver) {
        this.plugin = plugin;
        this.resolver = resolver;
    }

    @Override
    public @NotNull String getIdentifier() {
        return PlaceholderApiHook.IDENTIFIER;
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        return resolver.apply(player, params);
    }
}
