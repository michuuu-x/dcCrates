package pl.dcplugins.crates.listener;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.service.CrateOpenService;
import pl.dcplugins.crates.service.CratePreviewService;
import pl.dcplugins.crates.service.CrateService;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Prawy klik w blok skrzynki (także jej model ModelEngine i mebel / blok Nexo): uprawnienia, odrzucenie,
 * blokada szybkiego klikania ({@code crate.interact-cooldown-ms}), szybkie otwieranie (SHIFT + PPM) i podgląd.
 * Bloki skrzynek są chronione przed zniszczeniem.
 */
public class BlockInteractListener implements Listener {

    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final CrateService crateService;
    private final CrateOpenService crateOpenService;
    private final CratePreviewService previewService;
    /** Czas ostatniego kliknięcia skrzynki przez gracza (ms) - blokada spamu. */
    private final Map<UUID, Long> lastClick = new HashMap<>();

    public BlockInteractListener(ConfigManager configManager, MessagesManager messages, CrateService crateService,
                                 CrateOpenService crateOpenService, CratePreviewService previewService) {
        this.configManager = configManager;
        this.messages = messages;
        this.crateService = crateService;
        this.crateOpenService = crateOpenService;
        this.previewService = previewService;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;
        if (crateService.getCrateAt(event.getClickedBlock()) == null) return;

        event.setCancelled(true);
        handleCrateClick(event.getPlayer(), event.getClickedBlock());
    }

    /** Prawy klik gracza w skrzynkę na danym bloku: sam blok, model ModelEngine albo mebel / blok Nexo. */
    public void handleCrateClick(Player player, Block block) {
        Crate crate = crateService.getCrateAt(block);
        if (crate == null || isClickSpam(player)) return;

        if (!player.hasPermission("dccrates.open")
                || (crate.isPermissionRequired() && !player.hasPermission(crate.getPermissionNode()))) {
            messages.send(player, "general.no-permission");
            if (crate.isKnockbackEnabled()) {
                applyKnockback(player, block);
            }
            return;
        }

        // Odrzucenie od bloku (opcjonalne, per-skrzynka): gracz bez klucza nie zobaczy podglądu
        if (crate.isKnockbackEnabled() && !crateOpenService.hasKey(player, crate)) {
            messages.send(player, "crate.no-key");
            applyKnockback(player, block);
            return;
        }

        // SHIFT + PPM: od razu za wszystkie klucze, bez podglądu i animacji (nagrody wypisane na czacie)
        if (player.isSneaking() && configManager.isQuickOpenEnabled() && player.hasPermission("dccrates.quickopen")) {
            previewService.quickOpen(player, crate, block);
            return;
        }
        previewService.openPreview(player, crate, block);
    }

    /** Czy gracz klika skrzynkę szybciej niż {@code crate.interact-cooldown-ms} (wtedy klik jest ignorowany). */
    private boolean isClickSpam(Player player) {
        long cooldown = configManager.getInteractCooldownMillis();
        if (cooldown <= 0) return false;
        long now = System.currentTimeMillis();
        Long last = lastClick.get(player.getUniqueId());
        if (last != null && now - last < cooldown) return true;
        lastClick.put(player.getUniqueId(), now);
        return false;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastClick.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Odpycha gracza od bloku skrzyni (od bloku do gracza, z wektorem pionowym), gdy nie spełnia wymagań
     * do otwarcia, a "Odrzucenie od bloku" jest włączone. Siła z config.yml.
     */
    private void applyKnockback(Player player, Block block) {
        Vector blockCenter = block.getLocation().toVector().add(new Vector(0.5, 0.5, 0.5));
        Vector direction = player.getLocation().toVector().subtract(blockCenter);
        if (direction.lengthSquared() == 0) {
            direction = new Vector(1, 0, 0);
        }
        direction.setY(0).normalize();

        double horizontal = configManager.getKnockbackHorizontalStrength();
        double vertical = configManager.getKnockbackVerticalStrength();
        player.setVelocity(new Vector(direction.getX() * horizontal, vertical, direction.getZ() * horizontal));
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (crateService.getCrateAt(event.getBlock()) == null) return;
        // Blok skrzynki jest zawsze chroniony - powiązanie usuwa tylko "Odepnij blok" w edytorze
        event.setCancelled(true);
        messages.send(event.getPlayer(), "crate.block-protected");
    }
}
