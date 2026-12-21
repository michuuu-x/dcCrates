package pl.dcplugins.crates.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.service.KeyDeliveryService;
import pl.dcplugins.crates.service.NumberFormatter;

import java.util.Map;

/**
 * Po wejściu na serwer: odbiór nieodebranych kluczy ({@code keys.auto-redeem-on-join}) albo przypomnienie
 * o komendzie {@code /crates key redeem}.
 */
public class UnclaimedKeysListener implements Listener {

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final MessagesManager messages;
    private final KeyDeliveryService delivery;
    private final NumberFormatter numbers;

    public UnclaimedKeysListener(JavaPlugin plugin, ConfigManager config, MessagesManager messages,
                                 KeyDeliveryService delivery, NumberFormatter numbers) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.delivery = delivery;
        this.numbers = numbers;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            int waiting = delivery.unclaimed(player.getUniqueId()).values().stream().mapToInt(Integer::intValue).sum();
            if (waiting <= 0) return;
            if (!config.isKeysAutoRedeemOnJoin()) {
                messages.send(player, "key.unclaimed-notify", Map.of("amount", numbers.format(waiting)));
                return;
            }
            int given = delivery.redeem(player);
            if (given > 0) {
                messages.send(player, "key.redeemed", Map.of("amount", numbers.format(given)));
            }
            if (given < waiting) {
                messages.send(player, "key.redeem-partial", Map.of("amount", numbers.format(waiting - given)));
            }
        }, config.getKeysRedeemDelayTicks());
    }
}
