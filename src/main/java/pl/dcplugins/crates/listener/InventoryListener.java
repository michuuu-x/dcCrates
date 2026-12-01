package pl.dcplugins.crates.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import pl.dcplugins.crates.gui.CrateGui;

/**
 * Centralny listener kliknięć/zamknięć dla wszystkich menu pluginu (podgląd skrzynki,
 * masowe otwieranie, edytory admina). Rozpoznaje nasze GUI po InventoryHolder.
 */
public class InventoryListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CrateGui gui)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        gui.onClick(event, player);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof CrateGui) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof CrateGui gui)) {
            return;
        }
        if (event.getPlayer() instanceof Player player) {
            gui.onClose(player);
        }
    }
}
