package pl.dcplugins.crates.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.service.CrateBlockBinder;
import pl.dcplugins.crates.service.CratePreviewService;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.KeyDeliveryService;
import pl.dcplugins.crates.service.NumberFormatter;
import pl.dcplugins.crates.util.CommandTargets;

import java.util.HashMap;
import java.util.Map;

/**
 * Podkomendy działające na skrzynkach i kluczach graczy: {@code open}, {@code preview}, {@code assign},
 * {@code key remove} i {@code key redeem}. Wydzielone z {@link CratesCommand}, który tylko je wywołuje.
 */
public class CrateActionCommand {

    public static final String PERMISSION_OPEN = "dccrates.command.open";
    public static final String PERMISSION_PREVIEW = "dccrates.preview";
    public static final String PERMISSION_PREVIEW_OTHERS = "dccrates.preview.others";
    public static final String PERMISSION_ADMIN = "dccrates.admin";
    public static final String PERMISSION_TAKE = "dccrates.take";
    public static final String PERMISSION_REDEEM = "dccrates.redeem";

    private final MessagesManager messages;
    private final CrateService crateService;
    private final KeysConfig keysConfig;
    private final CratePreviewService previewService;
    private final CrateBlockBinder binder;
    private final KeyDeliveryService keyDelivery;
    private final NumberFormatter numbers;

    public CrateActionCommand(MessagesManager messages, CrateService crateService, KeysConfig keysConfig,
                              CratePreviewService previewService, CrateBlockBinder binder,
                              KeyDeliveryService keyDelivery, NumberFormatter numbers) {
        this.messages = messages;
        this.crateService = crateService;
        this.keysConfig = keysConfig;
        this.previewService = previewService;
        this.binder = binder;
        this.keyDelivery = keyDelivery;
        this.numbers = numbers;
    }

    /** /crates open &lt;skrzynka&gt; [gracz] - otwiera skrzynkę z animacją, bez klucza. */
    public void open(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMISSION_OPEN)) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.usage-open");
            return;
        }
        Crate crate = crate(sender, args[1]);
        Player target = target(sender, args, 2);
        if (crate == null || target == null) return;
        previewService.openFree(target, crate);
        if (target != sender) {
            messages.send(sender, "command.opened-for", Map.of("player", target.getName(), "crate", crate.getDisplayName()));
        }
    }

    /** /crates preview &lt;skrzynka&gt; [gracz] - podgląd skrzynki (otwieranie z niego zużywa klucze). */
    public void preview(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMISSION_PREVIEW)) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.usage-preview");
            return;
        }
        if (args.length >= 3 && !sender.hasPermission(PERMISSION_PREVIEW_OTHERS)) {
            messages.send(sender, "general.no-permission");
            return;
        }
        Crate crate = crate(sender, args[1]);
        Player target = target(sender, args, 2);
        if (crate == null || target == null) return;
        previewService.openPreview(target, crate, null);
    }

    /** /crates assign &lt;skrzynka&gt; - wiąże ze skrzynką blok albo mebel Nexo, w który celuje gracz. */
    public void assign(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMISSION_ADMIN)) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.usage-assign");
            return;
        }
        Crate crate = crate(sender, args[1]);
        if (crate == null) return;
        Block block = binder.target(player);
        if (block == null) {
            messages.send(player, "crate.block-not-found");
            return;
        }
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("id", crate.getId());
        messages.send(player, binder.bind(block, crate) ? "crate.bound" : "crate.block-already-bound", placeholders);
    }

    /** /crates key remove &lt;gracz&gt; &lt;klucz&gt; &lt;ilość&gt; - zabiera klucze (wirtualne także offline). */
    public void keyRemove(CommandSender sender, String[] args) {
        if (!sender.hasPermission(PERMISSION_TAKE)) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 5) {
            messages.send(sender, "command.usage-key-remove");
            return;
        }
        OfflinePlayer target = CommandTargets.findPlayer(args[2]);
        if (target == null) {
            messages.send(sender, "command.player-not-found", Map.of("player", args[2]));
            return;
        }
        CrateKey key = keysConfig.get(args[3].toLowerCase());
        if (key == null) {
            messages.send(sender, "general.unknown-key", Map.of("id", args[3]));
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[4]);
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (amount <= 0) {
            messages.send(sender, "general.invalid-number");
            return;
        }
        int taken = keyDelivery.take(target, key, amount);
        String name = target.getName() == null ? args[2] : target.getName();
        messages.send(sender, "key.removed", Map.of("amount", numbers.format(taken), "id", key.getId(), "player", name));
        Player online = target.getPlayer();
        if (online != null && taken > 0) {
            messages.send(online, "key.removed-target", Map.of("amount", numbers.format(taken), "id", key.getId()));
        }
    }

    /** /crates key redeem - odbiera nieodebrane klucze (ile zmieści ekwipunek). */
    public void keyRedeem(CommandSender sender) {
        if (!sender.hasPermission(PERMISSION_REDEEM)) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        int waiting = keyDelivery.unclaimed(player.getUniqueId()).values().stream().mapToInt(Integer::intValue).sum();
        if (waiting <= 0) {
            messages.send(player, "key.nothing-to-redeem");
            return;
        }
        int given = keyDelivery.redeem(player);
        if (given > 0) {
            messages.send(player, "key.redeemed", Map.of("amount", numbers.format(given)));
        }
        if (given < waiting) {
            messages.send(player, "key.redeem-partial", Map.of("amount", numbers.format(waiting - given)));
        }
    }

    private Crate crate(CommandSender sender, String id) {
        Crate crate = crateService.get(id.toLowerCase());
        if (crate == null) {
            messages.send(sender, "general.unknown-crate", Map.of("id", id));
        }
        return crate;
    }

    /** Gracz z argumentu {@code index} (musi być online) albo nadawca komendy. */
    private Player target(CommandSender sender, String[] args, int index) {
        if (args.length > index) {
            Player target = Bukkit.getPlayerExact(args[index]);
            if (target == null) {
                messages.send(sender, "command.player-must-be-online");
            }
            return target;
        }
        if (sender instanceof Player player) {
            return player;
        }
        messages.send(sender, "general.player-only");
        return null;
    }
}
