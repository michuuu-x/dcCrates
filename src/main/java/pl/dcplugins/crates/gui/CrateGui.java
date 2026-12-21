package pl.dcplugins.crates.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

/**
 * Wspólny interfejs dla wszystkich menu pluginu, obsługiwanych centralnie
 * przez InventoryClickListener na podstawie InventoryHolder.
 */
public interface CrateGui {

    Inventory getInventory();

    void onClick(InventoryClickEvent event, Player player);

    default void onClose(Player player) {
    }

    /** Zamknięcie z podanego powodu - domyślnie zwykłe {@link #onClose(Player)}. */
    default void onClose(Player player, InventoryCloseEvent.Reason reason) {
        onClose(player);
    }
}
