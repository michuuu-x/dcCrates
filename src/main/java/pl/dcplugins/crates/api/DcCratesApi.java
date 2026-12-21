package pl.dcplugins.crates.api;

import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;

import java.util.Collection;

/**
 * Publiczne API dcCrates dla innych pluginów. Pobieranie:
 * {@code Bukkit.getServicesManager().load(DcCratesApi.class)}. Zdarzenia: {@code api.event.CrateOpenEvent}
 * (anulowalne, przed otwarciem) i {@code api.event.RewardWinEvent} (po wydaniu nagrody).
 */
public interface DcCratesApi {

    /** Wszystkie skrzynki. */
    Collection<Crate> getCrates();

    /** Skrzynka po ID albo null. */
    @Nullable Crate getCrate(String id);

    /** Skrzynka przypisana do bloku albo null. */
    @Nullable Crate getCrateAt(Block block);

    /** Klucze gracza: wirtualne (także offline) albo w ekwipunku (tylko online). */
    int getKeys(OfflinePlayer player, String keyId);

    /**
     * Daje klucze; gdy gracz jest offline albo nie ma miejsca, trafiają do nieodebranych.
     *
     * @return false, gdy klucz nie istnieje
     */
    boolean giveKeys(OfflinePlayer player, String keyId, int amount);

    /** Zabiera do {@code amount} kluczy; zwraca, ile faktycznie zabrano. */
    int takeKeys(OfflinePlayer player, String keyId, int amount);

    /** Losuje nagrodę dla gracza (z limitami i nagrodami zastępczymi) bez wydawania jej; null, gdy brak. */
    @Nullable CrateReward roll(Player player, Crate crate);

    /** Otwiera skrzynkę za darmo (bez klucza), z animacją skrzynki. */
    void openCrate(Player player, Crate crate);
}
