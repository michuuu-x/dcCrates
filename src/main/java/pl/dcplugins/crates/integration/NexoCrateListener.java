package pl.dcplugins.crates.integration;

import com.nexomc.nexo.api.events.custom_block.NexoBlockBreakEvent;
import com.nexomc.nexo.api.events.custom_block.NexoBlockInteractEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurnitureBreakEvent;
import com.nexomc.nexo.api.events.furniture.NexoFurnitureInteractEvent;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Meble i bloki Nexo jako bloki skrzynek. Mebel należy do skrzynki, gdy blok pod jego encją jest z nią
 * powiązany ({@code /crates assign} albo "Powiąż blok" celując w mebel). Rejestrowany tylko przez
 * {@link NexoHook#registerCrateListener}, gdy Nexo jest na serwerze.
 */
final class NexoCrateListener implements Listener {

    private final NexoHook.CrateBlockHandler handler;

    NexoCrateListener(NexoHook.CrateBlockHandler handler) {
        this.handler = handler;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onFurnitureInteract(NexoFurnitureInteractEvent event) {
        Block block = event.getBaseEntity().getLocation().getBlock();
        if (!handler.isCrate(block)) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) {
            handler.click(event.getPlayer(), block);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onFurnitureBreak(NexoFurnitureBreakEvent event) {
        if (!handler.isCrate(event.getBaseEntity().getLocation().getBlock())) return;
        event.setCancelled(true);
        if (event.getPlayer() != null) handler.protectedBreak(event.getPlayer());
    }

    /** Klik w blok Nexo otwiera skrzynkę zwykły nasłuch bloków - tu tylko blokujemy akcję samego Nexo. */
    @EventHandler(priority = EventPriority.LOW)
    public void onBlockInteract(NexoBlockInteractEvent event) {
        if (handler.isCrate(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBlockBreak(NexoBlockBreakEvent event) {
        if (handler.isCrate(event.getBlock())) event.setCancelled(true);
    }
}
