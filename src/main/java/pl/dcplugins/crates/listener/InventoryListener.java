package pl.dcplugins.crates.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import pl.dcplugins.crates.gui.AbstractCrateGui;
import pl.dcplugins.crates.gui.CrateGui;

import java.util.function.Consumer;

/**
 * Centralny listener kliknięć/zamknięć dla wszystkich menu pluginu (podgląd skrzynki,
 * masowe otwieranie, edytory admina). Rozpoznaje nasze GUI po InventoryHolder.
 */
public class InventoryListener implements Listener {

    private final Consumer<Player> openMainMenu;

    /** @param openMainMenu otwiera menu główne edytora (przycisk powrotu w menu edytora) */
    public InventoryListener(Consumer<Player> openMainMenu) {
        this.openMainMenu = openMainMenu;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CrateGui gui)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (gui instanceof AbstractCrateGui menu && menu.isMainMenuSlot(event.getRawSlot())) {
            event.setCancelled(true);
            openMainMenu.accept(player);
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
            gui.onClose(player, event.getReason());
        }
    }
}
