package pl.dcplugins.crates.listener;

import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import pl.dcplugins.crates.gui.RollView;
import pl.dcplugins.crates.service.RollService;

import java.util.Set;

/** Przyciski okna animacji ROLL i wydanie nagród graczowi, który wychodzi w trakcie. */
public class RollListener implements Listener {

    private static final Set<Key> KEYS = Set.of(RollView.SKIP, RollView.CLAIM, RollView.OPEN_AGAIN);

    private final Plugin plugin;
    private final RollService rollService;

    public RollListener(Plugin plugin, RollService rollService) {
        this.plugin = plugin;
        this.rollService = rollService;
    }

    @EventHandler
    public void onCustomClick(PlayerCustomClickEvent event) {
        Key key = event.getIdentifier();
        if (!KEYS.contains(key) || !(event.getCommonConnection() instanceof PlayerGameConnection connection)) return;
        Player player = connection.getPlayer();
        if (plugin.getServer().isPrimaryThread()) {
            rollService.handleClick(player, key);
        } else {
            // Kliknięcie obsługujemy na wątku gracza (stan okna i ekwipunek)
            player.getScheduler().run(plugin, task -> rollService.handleClick(player, key), null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        rollService.handleQuit(event.getPlayer());
    }
}
