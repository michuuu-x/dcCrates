package pl.dcplugins.crates.util;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** Wyszukiwanie graczy podanych w komendach. */
public final class CommandTargets {

    private CommandTargets() {
    }

    /** Gracz online o tym nicku albo gracz, który był już na serwerze (bez zapytań do Mojang); inaczej {@code null}. */
    public static @Nullable OfflinePlayer findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        return Bukkit.getOfflinePlayerIfCached(name);
    }
}
