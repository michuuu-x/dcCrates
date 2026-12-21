package pl.dcplugins.crates.command;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.config.CommandSettings;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.gui.CrateEditorGui;
import pl.dcplugins.crates.gui.CrateListGui;
import pl.dcplugins.crates.gui.KeyEditorGui;
import pl.dcplugins.crates.gui.KeyListGui;
import pl.dcplugins.crates.gui.MainMenuGui;
import pl.dcplugins.crates.gui.RarityListGui;
import pl.dcplugins.crates.service.KeyDeliveryService;
import pl.dcplugins.crates.util.CommandTargets;
import org.bukkit.OfflinePlayer;
import pl.dcplugins.crates.service.HologramManager;
import pl.dcplugins.crates.service.CrateModelManager;
import pl.dcplugins.crates.service.CrateNexoModelManager;
import pl.dcplugins.crates.service.CrateEffectsManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.KeyService;
import pl.dcplugins.crates.service.ResourcePackService;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.util.Keys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CratesCommand implements CommandExecutor, TabCompleter {

    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final GuiConfig guiConfig;
    private final CrateService crateService;
    private final KeyService keyService;
    private final KeysConfig keysConfig;
    private final RaritiesConfig raritiesConfig;
    private final RewardPresentationService presentationService;
    private final HologramManager hologramManager;
    private final CrateModelManager crateModelManager;
    private final CrateNexoModelManager nexoModelManager;
    private final InputRequestService inputService;
    private final Keys keys;
    private final Runnable reloadAll;
    private final CommandSettings commandSettings;
    private final ResourcePackService packService;
    private final CrateEffectsManager effectsManager;
    private final CommandExtras extras;

    public CratesCommand(ConfigManager configManager, CommandSettings commandSettings, MessagesManager messages,
                          GuiConfig guiConfig, CrateService crateService, KeyService keyService, KeysConfig keysConfig,
                          RaritiesConfig raritiesConfig, RewardPresentationService presentationService,
                          HologramManager hologramManager, CrateModelManager crateModelManager,
                          CrateNexoModelManager nexoModelManager,
                          CrateEffectsManager effectsManager,
                          InputRequestService inputService, Keys keys,
                          ResourcePackService packService, CommandExtras extras, Runnable reloadAll) {
        this.extras = extras;
        this.packService = packService;
        this.effectsManager = effectsManager;
        this.crateModelManager = crateModelManager;
        this.nexoModelManager = nexoModelManager;
        this.configManager = configManager;
        this.commandSettings = commandSettings;
        this.messages = messages;
        this.guiConfig = guiConfig;
        this.crateService = crateService;
        this.keyService = keyService;
        this.keysConfig = keysConfig;
        this.raritiesConfig = raritiesConfig;
        this.presentationService = presentationService;
        this.hologramManager = hologramManager;
        this.inputService = inputService;
        this.keys = keys;
        this.reloadAll = reloadAll;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            openMainMenu(sender);
            return true;
        }

        String sub = commandSettings.resolveSubcommand(args[0]);
        switch (sub) {
            case "reload" -> handleReload(sender);
            case "create" -> handleCreate(sender, args);
            case "edit" -> handleEdit(sender, args);
            case "delete" -> handleDelete(sender, args);
            case "list" -> openList(sender);
            case "key" -> handleKey(sender, args);
            case "keyall" -> handleKeyAll(sender, args);
            case "rarity" -> handleRarity(sender, args);
            case "pack" -> handlePack(sender);
            case "open" -> extras.actions().open(sender, args);
            case "preview" -> extras.actions().preview(sender, args);
            case "assign" -> extras.actions().assign(sender, args);
            default -> messages.send(sender, "command.unknown-subcommand");
        }
        return true;
    }

    /** Buduje paczkę zasobów animacji ROLL na żądanie (także przy build-on-start: false). */
    private void handlePack(CommandSender sender) {
        if (!sender.hasPermission("dccrates.pack")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        messages.send(sender, "command.pack-building");
        packService.exportAsync(result -> {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("file", result.file().toString());
            placeholders.put("sha1", result.sha1());
            messages.send(sender, "command.pack-built", placeholders);
            if (result.cloneError() != null) {
                placeholders.put("target", result.cloneTarget());
                placeholders.put("error", result.cloneError());
                messages.send(sender, "command.pack-clone-failed", placeholders);
            } else if (result.cloneTarget() != null) {
                placeholders.put("target", result.cloneTarget());
                messages.send(sender, "command.pack-cloned", placeholders);
            }
        }, e -> messages.send(sender, "command.pack-failed", Map.of("error", String.valueOf(e.getMessage()))));
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("dccrates.reload")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        reloadAll.run();
        messages.send(sender, "general.reload-success");
    }

    private void handleCreate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 3) {
            messages.send(sender, "command.usage-create");
            return;
        }
        String id = args[1].toLowerCase();
        Material material = Material.matchMaterial(args[2].toUpperCase());
        if (material == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("material", args[2]);
            messages.send(sender, "command.unknown-material", placeholders);
            return;
        }
        if (crateService.get(id) != null) {
            messages.send(sender, "command.crate-already-exists");
            return;
        }
        crateService.create(id, material);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("id", id);
        messages.send(sender, "crate.created", placeholders);
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.usage-edit");
            return;
        }
        Crate crate = crateService.get(args[1].toLowerCase());
        if (crate == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", args[1]);
            messages.send(sender, "general.unknown-crate", placeholders);
            return;
        }
        openEditor(player, crate);
    }

    private void openEditor(Player player, Crate crate) {
        CrateEditorGui editor = new CrateEditorGui(guiConfig, messages, inputService, crateService, configManager,
                hologramManager, crateModelManager, nexoModelManager, effectsManager, raritiesConfig, presentationService, keys, keyService,
                extras.binder(), extras.cooldowns(), extras.rewardLimits(), crate, () -> openListForPlayer(player));
        player.openInventory(editor.getInventory());
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.usage-delete");
            return;
        }
        String id = args[1].toLowerCase();
        if (crateService.get(id) == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", id);
            messages.send(sender, "general.unknown-crate", placeholders);
            return;
        }
        crateService.delete(id);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("id", id);
        messages.send(sender, "crate.deleted", placeholders);
    }

    private void openMainMenu(CommandSender sender) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        openMainMenu(player);
    }

    /** Menu główne edytora - także z przycisku powrotu w każdym menu edytora (InventoryListener). */
    public void openMainMenu(Player player) {
        if (!player.hasPermission("dccrates.admin")) {
            player.closeInventory();
            return;
        }
        MainMenuGui mainMenu = new MainMenuGui(guiConfig,
                () -> openListForPlayer(player),
                () -> openKeyListForPlayer(player),
                () -> openRarityList(player));
        player.openInventory(mainMenu.getInventory());
    }

    /** Edytor rzadkości (z menu głównego). */
    private void openRarityList(Player player) {
        player.openInventory(new RarityListGui(guiConfig, messages, inputService, raritiesConfig, extras.numbers(),
                () -> openMainMenu(player), 0).getInventory());
    }

    private void openList(CommandSender sender) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        openListForPlayer(player);
    }

    private void openListForPlayer(Player player) {
        CrateListGui listGui = new CrateListGui(guiConfig, keys, crateService.getAll(), nexoModelManager::icon,
                crate -> openEditor(player, crate),
                p -> inputService.requestText(p, messages.raw("editor.set-id-title"), id -> {
                    if (crateService.get(id) != null) {
                        messages.send(p, "command.crate-already-exists");
                        return;
                    }
                    String defaultMaterialName = guiConfig.raw().getConfigurationSection("crate-list")
                            .getString("new-crate-block-material", "CHEST");
                    Material defaultMaterial = Material.matchMaterial(defaultMaterialName);
                    Crate crate = crateService.create(id, defaultMaterial == null ? Material.CHEST : defaultMaterial);
                    openEditor(p, crate);
                }));
        player.openInventory(listGui.getInventory());
    }

    private void openKeyList(CommandSender sender) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        openKeyListForPlayer(player);
    }

    private void openKeyListForPlayer(Player player) {
        KeyListGui listGui = new KeyListGui(guiConfig, keys, keyService, keysConfig.getKeys(),
                key -> openKeyEditor(player, key),
                p -> inputService.requestText(p, messages.raw("editor.set-key-id-title"), id -> {
                    if (keysConfig.get(id) != null) {
                        messages.send(p, "command.key-already-exists");
                        return;
                    }
                    String defaultMaterialName = guiConfig.raw().getConfigurationSection("key-list")
                            .getString("new-key-material", "TRIPWIRE_HOOK");
                    Material defaultMaterial = Material.matchMaterial(defaultMaterialName);
                    CrateKey key = new CrateKey(id, defaultMaterial == null ? Material.TRIPWIRE_HOOK : defaultMaterial, null, null, false, null);
                    keysConfig.put(key);
                    keysConfig.save();
                    openKeyEditor(p, key);
                }));
        player.openInventory(listGui.getInventory());
    }

    private void openKeyEditor(Player player, CrateKey key) {
        KeyEditorGui editor = new KeyEditorGui(guiConfig, messages, inputService, keyService, crateService, nexoModelManager::icon, key,
                () -> openKeyListForPlayer(player));
        player.openInventory(editor.getInventory());
    }

    private void handleKey(CommandSender sender, String[] args) {
        if (args.length < 2) {
            messages.send(sender, "command.usage-key");
            return;
        }
        String action = commandSettings.resolveKeySubcommand(args[1]);
        switch (action) {
            case "create" -> handleKeyCreate(sender, args);
            case "edit" -> handleKeyEdit(sender, args);
            case "delete" -> handleKeyDelete(sender, args);
            case "give" -> handleKeyGive(sender, args);
            case "list" -> openKeyList(sender);
            case "balance" -> handleKeyBalance(sender, args);
            case "remove" -> extras.actions().keyRemove(sender, args);
            case "redeem" -> extras.actions().keyRedeem(sender);
            default -> messages.send(sender, "command.usage-key");
        }
    }

    /**
     * Sprawdza liczbę posiadanych kluczy danego typu - przydatne zwłaszcza dla kluczy
     * wirtualnych, które (w przeciwieństwie do fizycznych) nie są widoczne w ekwipunku.
     * Bez argumentu gracza sprawdza własny stan, z argumentem (wymaga dccrates.admin) -
     * stan innego gracza online.
     */
    private void handleKeyBalance(CommandSender sender, String[] args) {
        if (args.length < 3) {
            messages.send(sender, "command.usage-key-balance");
            return;
        }
        String keyId = args[2].toLowerCase();
        CrateKey key = keysConfig.get(keyId);
        if (key == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", keyId);
            messages.send(sender, "general.unknown-key", placeholders);
            return;
        }

        Player target;
        if (args.length >= 4) {
            if (!sender.hasPermission("dccrates.admin")) {
                messages.send(sender, "general.no-permission");
                return;
            }
            target = Bukkit.getPlayer(args[3]);
            if (target == null) {
                messages.send(sender, "command.player-must-be-online");
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            messages.send(sender, "general.player-only");
            return;
        }

        int amount = keyService.countKeys(target, keyId);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", target.getName());
        placeholders.put("id", keyId);
        placeholders.put("amount", String.valueOf(amount));
        messages.send(sender, "key.balance", placeholders);
    }

    private void handleKeyCreate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 4) {
            messages.send(sender, "command.usage-key-create");
            return;
        }
        String id = args[2].toLowerCase();
        // nexo:<id> - klucz z wyglądem przedmiotu Nexo (materiał zapasowy z tego przedmiotu)
        String nexoId = NexoHook.configId(args[3]);
        ItemStack nexoItem = keyService.getNexoHook().item(nexoId);
        Material material = nexoId != null
                ? (nexoItem == null ? null : nexoItem.getType())
                : Material.matchMaterial(args[3].toUpperCase());
        if (material == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("material", args[3]);
            messages.send(sender, "command.unknown-material", placeholders);
            return;
        }
        if (keysConfig.get(id) != null) {
            messages.send(sender, "command.key-already-exists");
            return;
        }
        CrateKey key = new CrateKey(id, material, null, null, false, null);
        key.setNexoId(nexoId);
        keysConfig.put(key);
        keysConfig.save();
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("id", id);
        messages.send(sender, "key.created", placeholders);
    }

    private void handleKeyDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 3) {
            messages.send(sender, "command.usage-key-delete");
            return;
        }
        String id = args[2].toLowerCase();
        if (keysConfig.get(id) == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", id);
            messages.send(sender, "general.unknown-key", placeholders);
            return;
        }
        keysConfig.remove(id);
        keysConfig.save();
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("id", id);
        messages.send(sender, "key.deleted", placeholders);
    }

    private void handleKeyEdit(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.admin")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "general.player-only");
            return;
        }
        if (args.length < 3) {
            messages.send(sender, "command.usage-key-edit");
            return;
        }
        CrateKey key = keysConfig.get(args[2].toLowerCase());
        if (key == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", args[2]);
            messages.send(sender, "general.unknown-key", placeholders);
            return;
        }
        KeyEditorGui editor = new KeyEditorGui(guiConfig, messages, inputService, keyService, crateService, nexoModelManager::icon, key,
                () -> openKeyListForPlayer(player));
        player.openInventory(editor.getInventory());
    }

    private void handleKeyGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.give")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 5) {
            messages.send(sender, "command.usage-key-give");
            return;
        }
        OfflinePlayer target = CommandTargets.findPlayer(args[2]);
        if (target == null) {
            messages.send(sender, "command.player-not-found", Map.of("player", args[2]));
            return;
        }
        CrateKey key = keysConfig.get(args[3].toLowerCase());
        if (key == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", args[3]);
            messages.send(sender, "general.unknown-key", placeholders);
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[4]);
        } catch (NumberFormatException e) {
            messages.send(sender, "general.invalid-number");
            return;
        }
        if (amount <= 0) {
            messages.send(sender, "general.invalid-number");
            return;
        }
        KeyDeliveryService.Delivery delivery = extras.keyDelivery().deliver(target, key, amount);
        String name = target.getName() == null ? args[2] : target.getName();

        Map<String, String> givenPlaceholders = new HashMap<>();
        givenPlaceholders.put("amount", String.valueOf(amount));
        givenPlaceholders.put("id", key.getId());
        givenPlaceholders.put("player", name);
        messages.send(sender, "key.given", givenPlaceholders);
        if (delivery.stored() > 0) {
            givenPlaceholders.put("amount", String.valueOf(delivery.stored()));
            messages.send(sender, "key.given-unclaimed", givenPlaceholders);
        }
        notifyReceived(target.getPlayer(), key, delivery);
    }

    /** Komunikaty dla gracza online, który dostał klucze (wydane i czekające jako nieodebrane). */
    private void notifyReceived(Player target, CrateKey key, KeyDeliveryService.Delivery delivery) {
        if (target == null) return;
        if (delivery.given() > 0) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("amount", String.valueOf(delivery.given()));
            placeholders.put("crate", key.getLinkedCrateId() == null ? key.getId() : key.getLinkedCrateId());
            messages.send(target, "key.received", placeholders);
        }
        if (delivery.stored() > 0) {
            messages.send(target, "key.unclaimed-stored", Map.of("amount", extras.numbers().format(delivery.stored())));
        }
    }

    /**
     * /crates keyall &lt;skrzynia&gt; &lt;ilość&gt; - klucz powiązany ze skrzynią dla każdego gracza online.
     * Zamiast skrzyni można podać ID klucza (gdy nie ma skrzyni o takim ID).
     */
    private void handleKeyAll(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dccrates.give")) {
            messages.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 3) {
            messages.send(sender, "command.usage-keyall");
            return;
        }
        String id = args[1].toLowerCase();
        Crate crate = crateService.get(id);
        CrateKey key;
        if (crate != null) {
            key = crate.getKeyId() == null ? null : keysConfig.get(crate.getKeyId());
            if (key == null) {
                messages.send(sender, "key.keyall-no-key", Map.of("crate", crate.getDisplayName()));
                return;
            }
        } else {
            key = keysConfig.get(id);
            if (key == null) {
                messages.send(sender, "general.unknown-crate", Map.of("id", args[1]));
                return;
            }
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            messages.send(sender, "general.invalid-number");
            return;
        }
        if (amount <= 0) {
            messages.send(sender, "general.invalid-number");
            return;
        }

        String crateName = crate != null ? crate.getDisplayName() : keyService.displayName(key);
        Map<String, String> placeholders = Map.of(
                "amount", String.valueOf(amount),
                "crate", crateName,
                "player", sender.getName());
        int players = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            KeyDeliveryService.Delivery delivery = extras.keyDelivery().deliver(target, key, amount);
            messages.send(target, "key.keyall-received", placeholders);
            if (delivery.stored() > 0) {
                messages.send(target, "key.unclaimed-stored", Map.of("amount", extras.numbers().format(delivery.stored())));
            }
            players++;
        }
        messages.send(sender, "key.keyall-given", Map.of(
                "amount", String.valueOf(amount),
                "crate", crateName,
                "players", String.valueOf(players)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length <= 1) {
            return filter(List.of("create", "edit", "delete", "list", "key", "keyall", "rarity", "pack", "reload",
                    "open", "preview", "assign"), arg(args, 0));
        }
        String sub = commandSettings.resolveSubcommand(arg(args, 0));

        if (sub.equalsIgnoreCase("keyall")) {
            if (args.length <= 2) {
                return filter(crateService.getAll().keySet().stream().toList(), arg(args, 1));
            }
            return List.of();
        }

        if (sub.equalsIgnoreCase("rarity")) {
            if (args.length <= 2) {
                return filter(List.of("list"), arg(args, 1));
            }
            return List.of();
        }

        if (sub.equals("open") || sub.equals("preview")) {
            if (args.length <= 2) return filter(crateService.getAll().keySet().stream().toList(), arg(args, 1));
            if (args.length <= 3) return filter(onlineNames(), arg(args, 2));
            return List.of();
        }

        if (sub.equalsIgnoreCase("edit") || sub.equalsIgnoreCase("delete") || sub.equals("assign")) {
            if (args.length <= 2) {
                return filter(crateService.getAll().keySet().stream().toList(), arg(args, 1));
            }
            return List.of();
        }

        if (sub.equalsIgnoreCase("key")) {
            if (args.length <= 2) {
                return filter(List.of("create", "edit", "delete", "give", "list", "balance", "remove", "redeem"), arg(args, 1));
            }
            String keyAction = commandSettings.resolveKeySubcommand(arg(args, 1));
            if (keyAction.equalsIgnoreCase("create") && args.length == 4) {
                // Materiał klucza: podpowiadane przedmioty Nexo jako nexo:<id> (zwykły materiał wpisuje się ręcznie)
                return filter(keyService.getNexoHook().itemIds().stream().map(id -> NexoHook.PREFIX + id).toList(),
                        arg(args, 3));
            }
            if (keyAction.equalsIgnoreCase("edit") || keyAction.equalsIgnoreCase("delete")) {
                if (args.length <= 3) {
                    return filter(keysConfig.getKeys().keySet().stream().toList(), arg(args, 2));
                }
                return List.of();
            }
            if (keyAction.equalsIgnoreCase("give") || keyAction.equals("remove")) {
                if (args.length <= 3) {
                    return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), arg(args, 2));
                }
                if (args.length <= 4) {
                    return filter(keysConfig.getKeys().keySet().stream().toList(), arg(args, 3));
                }
                return List.of();
            }
        }

        return List.of();
    }

    private void handleRarity(CommandSender sender, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("list")) {
            if (raritiesConfig.getRarities().isEmpty()) {
                messages.send(sender, "rarity.list-empty");
                return;
            }
            messages.send(sender, "rarity.list-header");
            for (var rarity : raritiesConfig.getRarities().values()) {
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("id", rarity.getId());
                placeholders.put("rarity", rarity.getDisplayName());
                messages.send(sender, "rarity.list-entry", placeholders);
            }
            return;
        }
        messages.send(sender, "command.usage-rarity");
    }

    /**
     * Bezpieczny dostęp do argumentu komendy - zwraca pusty string, jeśli danego indeksu
     * jeszcze nie ma w tablicy (np. gracz nacisnął Tab zaraz po spacji, zanim zaczął pisać).
     */
    private static List<String> onlineNames() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }

    /**
     * Bezpieczny dostęp do argumentu.
     */
    private String arg(String[] args, int index) {
        return index < args.length ? args[index] : "";
    }

    private List<String> filter(List<String> options, String current) {
        return options.stream().filter(o -> o.toLowerCase().startsWith(current.toLowerCase())).collect(Collectors.toList());
    }
}
