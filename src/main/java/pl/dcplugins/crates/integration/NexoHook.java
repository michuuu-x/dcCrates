package pl.dcplugins.crates.integration;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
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

    /** ID przedmiotu Nexo (bez prefiksu) albo {@code null} (zwykły przedmiot lub brak Nexo). */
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

    /**
     * Blok, na którym stoi mebel Nexo, w który celuje gracz (encja albo jej hitbox z barier), albo {@code null}
     * - wtedy skrzynkę wiąże się ze zwykłym blokiem (także blokiem Nexo, który jest prawdziwym blokiem).
     */
    public @Nullable Block targetedFurnitureBlock(Player player, int range) {
        if (!available()) return null;
        try {
            return Bridge.furnitureBlock(player, range);
        } catch (RuntimeException | NoClassDefFoundError e) {
            return null;
        }
    }

    /**
     * Rejestruje nasłuch mebli i bloków Nexo: klik w mebel stojący na bloku skrzynki otwiera ją jak klik w blok,
     * a niszczenie mebli i bloków Nexo powiązanych ze skrzynkami jest blokowane. Bez Nexo nic nie robi.
     *
     * @return czy nasłuch został zarejestrowany
     */
    public boolean registerCrateListener(JavaPlugin plugin, CrateBlockHandler handler) {
        if (!available()) return false;
        try {
            Listener listener = new NexoCrateListener(handler);
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
            return true;
        } catch (RuntimeException | NoClassDefFoundError e) {
            return false;
        }
    }

    /** Wywołania z nasłuchu Nexo do pluginu (bez klas Nexo w sygnaturach). */
    public interface CrateBlockHandler {
        /** Czy blok jest powiązany ze skrzynką. */
        boolean isCrate(Block block);

        /** Prawy klik gracza w skrzynkę na bloku. */
        void click(Player player, Block block);

        /** Próba zniszczenia skrzynki - komunikat dla gracza. */
        void protectedBreak(Player player);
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

        static @Nullable Block furnitureBlock(Player player, int range) {
            ItemDisplay base = null;
            Entity entity = player.getTargetEntity(range);
            if (entity instanceof ItemDisplay display && com.nexomc.nexo.api.NexoFurniture.isFurniture(display)) {
                base = display;
            } else if (entity != null) {
                base = com.nexomc.nexo.api.NexoFurniture.baseEntity(entity.getLocation());
            }
            if (base == null) {
                Block block = player.getTargetBlockExact(range);
                if (block != null) base = com.nexomc.nexo.api.NexoFurniture.baseEntity(block);
            }
            return base == null ? null : base.getLocation().getBlock();
        }
    }
}
