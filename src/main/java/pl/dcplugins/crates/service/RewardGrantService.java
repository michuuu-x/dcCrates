package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.api.event.RewardWinEvent;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.RewardType;

import java.util.HashMap;
import java.util.Map;

/**
 * Wydanie wylosowanej nagrody: przedmiot albo komendy, ogłoszenie na czacie (nagrody z włączonym
 * "Ogłoszeniem"), wpis w historii otwarć i zdarzenie {@link RewardWinEvent}.
 */
public class RewardGrantService {

    private final MessagesManager messages;
    private final RewardPresentationService presentation;
    private final OpenHistoryService history;

    public RewardGrantService(MessagesManager messages, RewardPresentationService presentation, OpenHistoryService history) {
        this.messages = messages;
        this.presentation = presentation;
        this.history = history;
    }

    /**
     * ITEM - czysty przedmiot do ekwipunku (nadmiar ląduje na ziemi), COMMAND - komendy z konsoli
     * z {@code %player%} zamienionym na nick gracza.
     */
    public void grant(Player player, Crate crate, CrateReward reward) {
        if (reward.getRewardType() == RewardType.COMMAND) {
            runCommands(player, reward.getCommands().toArray(String[]::new));
        } else {
            player.getInventory().addItem(reward.getDisplayItem().clone()).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
        if (reward.isBroadcast()) {
            broadcast(player, crate, reward);
        }
        history.log(player, crate, reward);
        Bukkit.getPluginManager().callEvent(new RewardWinEvent(player, crate, reward));
    }

    /** Komendy skrzyni ("Komendy po otwarciu"), wykonywane raz na otwarcie. */
    public void runOpenCommands(Player player, Crate crate) {
        runCommands(player, crate.getOpenCommands().toArray(String[]::new));
    }

    private void runCommands(Player player, String[] commands) {
        for (String command : commands) {
            if (command == null || command.isBlank()) continue;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
        }
    }

    /** {@code reward.broadcast} do każdego gracza online (z jego placeholderami PAPI). */
    private void broadcast(Player winner, Crate crate, CrateReward reward) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", winner.getName());
        placeholders.put("reward", reward.getDisplayName());
        placeholders.put("crate", crate.getDisplayName());
        placeholders.put("chance", presentation.formatChance(crate, reward));
        for (Player online : Bukkit.getOnlinePlayers()) {
            messages.send(online, "reward.broadcast", placeholders);
        }
    }
}
