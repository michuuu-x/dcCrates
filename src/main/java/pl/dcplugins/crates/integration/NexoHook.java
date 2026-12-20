package pl.dcplugins.crates.integration;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Jedyne wejście pluginu do Nexo (opcjonalna zależność): przedmioty Nexo jako wygląd kluczy
 * ({@code material: nexo:<id>} w keys.yml). Klasy Nexo są dotykane tylko w {@link Bridge}, więc bez Nexo
 * plugin działa normalnie. Dostępność jest sprawdzana przy każdym wywołaniu, bo Nexo włącza się po dcCrates
 * i wczytuje przedmioty asynchronicznie.
 */
public class NexoHook {

    public static final String PLUGIN_NAME = "Nexo";
    /** Prefiks przedmiotu Nexo w configach, np. {@code nexo:golden_key}. */
    public static final String PREFIX = "nexo:";

    /** Id z wpisu configu {@code nexo:<id>} (bez prefiksu) albo {@code null}, gdy to nie wpis Nexo. */
    public static @Nullable String configId(@Nullable String spec) {
        if (spec == null) return null;
        String trimmed = spec.trim();
        if (!trimmed.toLowerCase(Locale.ROOT).startsWith(PREFIX)) return null;
        String id = trimmed.substring(PREFIX.length()).trim();
        return id.isEmpty() ? null : id;
    }

    public boolean available() {
        return Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }

    /** Przedmiot Nexo o danym id albo {@code null} (brak Nexo, nieznane id, przedmioty jeszcze niewczytane). */
    public @Nullable ItemStack item(@Nullable String id) {
        if (id == null || id.isBlank() || !available()) return null;
        try {
            return Bridge.item(id.trim());
        } catch (RuntimeException | NoClassDefFoundError e) {
            return null;
        }
    }

    /** Id przedmiotu Nexo (bez prefiksu) albo {@code null} (zwykły przedmiot lub brak Nexo). */
    public @Nullable String idOf(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !available()) return null;
        try {
            return Bridge.idOf(item);
        } catch (RuntimeException | NoClassDefFoundError e) {
            return null;
        }
    }

    /** Id wszystkich wczytanych przedmiotów Nexo, alfabetycznie (pusta lista bez Nexo). */
    public List<String> itemIds() {
        if (!available()) return List.of();
        try {
            return Bridge.itemIds();
        } catch (RuntimeException | NoClassDefFoundError e) {
            return List.of();
        }
    }

    /** Jedyne miejsce, które używa klas Nexo. */
    private static final class Bridge {

        private Bridge() {}

        static @Nullable ItemStack item(String id) {
            var builder = com.nexomc.nexo.api.NexoItems.itemFromId(id);
            return builder == null ? null : builder.build();
        }

        static @Nullable String idOf(ItemStack item) {
            return com.nexomc.nexo.api.NexoItems.idFromItem(item);
        }

        static List<String> itemIds() {
            return com.nexomc.nexo.api.NexoItems.itemNames().stream().sorted().toList();
        }
    }
}
