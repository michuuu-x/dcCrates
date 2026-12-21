package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.service.CooldownService;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.service.RewardLimitService;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GUI listy nagród danej skrzynki - pozwala dodawać nowe nagrody (z trzymanego przedmiotu)
 * oraz otwiera pełny edytor pojedynczej nagrody (typ, szansa, rzadkość, komendy, usuwanie)
 * po kliknięciu na dowolną z nich. Wszystkie teksty/lore z menus/<menu>.yml (plik reward-list),
 * komunikaty z messages.yml.
 */
public class RewardListGui extends AbstractCrateGui {

    private final Crate crate;
    private final CrateService crateService;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;
    private final RaritiesConfig raritiesConfig;
    private final RewardPresentationService presentationService;
    private final Keys keys;
    private final Runnable onBack;
    private final CooldownService cooldowns;
    private final RewardLimitService rewardLimits;
    private final int sortSlot;

    private final List<Integer> rewardSlots;
    private final int addSlot;
    private final int backSlot;

    public RewardListGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                          CrateService crateService, RaritiesConfig raritiesConfig, RewardPresentationService presentationService,
                          Keys keys, CooldownService cooldowns, RewardLimitService rewardLimits,
                          Crate crate, Runnable onBack) {
        this.cooldowns = cooldowns;
        this.rewardLimits = rewardLimits;
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.crateService = crateService;
        this.raritiesConfig = raritiesConfig;
        this.presentationService = presentationService;
        this.keys = keys;
        this.crate = crate;
        this.onBack = onBack;

        ConfigurationSection section = section();
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("crate_name", crate.getDisplayName());

        create(TextUtil.parse(section.getString("title", "<white>Nagrody: <crate_name>"), placeholders), section.getInt("size", 54));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.rewardSlots = section.getIntegerList("reward-slots");
        this.addSlot = section.getInt("add-slot", 49);
        this.backSlot = section.getInt("back-slot", 45);
        this.sortSlot = section.getInt("sort-slot", 51);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("reward-list");
    }

    private void render() {
        ConfigurationSection section = section();

        for (int slot : rewardSlots) {
            inventory.setItem(slot, null);
        }

        List<CrateReward> rewards = crate.getRewards();
        for (int i = 0; i < rewardSlots.size() && i < rewards.size(); i++) {
            CrateReward reward = rewards.get(i);
            ItemStack item = new ItemBuilder(presentationService.buildDetailed(crate, reward, true))
                    .pdc(keys.guiValue, PersistentDataType.STRING, reward.getId())
                    .build();
            inventory.setItem(rewardSlots.get(i), item);
        }

        Material addMaterial = Material.matchMaterial(section.getString("add-item-material", "LIME_DYE"));
        inventory.setItem(addSlot, new ItemBuilder(addMaterial)
                .name(section.getString("add-item-name", "<color:#05fa11>Dodaj nagrodę"))
                .lore(section.getStringList("add-item-lore"))
                .build());

        if (sortSlot >= 0 && sortSlot < inventory.getSize()) {
            Material sortMaterial = Material.matchMaterial(section.getString("sort-item-material", "HOPPER"));
            inventory.setItem(sortSlot, new ItemBuilder(sortMaterial == null ? Material.HOPPER : sortMaterial)
                    .name(section.getString("sort-item-name", ""))
                    .lore(section.getStringList("sort-item-lore"))
                    .build());
        }

        Material backMaterial = Material.matchMaterial(section.getString("back-item-material", "ARROW"));
        inventory.setItem(backSlot, new ItemBuilder(backMaterial)
                .name(section.getString("back-item-name", "<gray>« Powrót"))
                .build());
    }

    private void refresh(Player player) {
        render();
        player.openInventory(inventory);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == backSlot) {
            onBack.run();
            return;
        }

        // Klik w ekwipunek gracza (dolna część okna): kliknięty przedmiot zostaje nową nagrodą
        if (slot >= inventory.getSize()) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) return;
            addReward(player, clicked.clone());
            return;
        }

        if (slot == addSlot) {
            messages.send(player, "editor.pick-reward-item");
            return;
        }

        if (slot == sortSlot) {
            sortRewards(player);
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        String rewardId = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.STRING);
        if (rewardId == null) {
            return;
        }
        CrateReward reward = findReward(rewardId);
        if (reward == null) {
            return;
        }

        RewardEditGui editGui = new RewardEditGui(guiConfig, messages, inputService, crateService, raritiesConfig, presentationService, keys,
                cooldowns, rewardLimits, crate, reward,
                () -> refresh(player),
                () -> refresh(player));
        player.openInventory(editGui.getInventory());
    }

    /** Trwale układa nagrody skrzynki wg wybranego klucza (kolejność w podglądzie i na liście). */
    private void sortRewards(Player player) {
        inputService.requestChoice(player, messages.raw("input.prompt-reward-sort"), List.of(
                new InputRequestService.Choice("weight", messages.raw("editor.sort-weight")),
                new InputRequestService.Choice("rarity", messages.raw("editor.sort-rarity")),
                new InputRequestService.Choice("name", messages.raw("editor.sort-name")),
                new InputRequestService.Choice("id", messages.raw("editor.sort-id"))
        ), null, id -> {
            crate.getRewards().sort(comparator(id));
            crateService.save(crate);
            messages.send(player, "editor.rewards-sorted");
            refresh(player);
        });
    }

    private Comparator<CrateReward> comparator(String id) {
        Comparator<CrateReward> byWeight = Comparator.comparingDouble(CrateReward::getWeight).reversed();
        return switch (id) {
            case "rarity" -> Comparator.comparingDouble(this::rarityWeight).reversed().thenComparing(byWeight);
            case "name" -> Comparator.comparing(reward -> plain(reward.getDisplayName()), String.CASE_INSENSITIVE_ORDER);
            case "id" -> Comparator.comparing(CrateReward::getId);
            default -> byWeight;
        };
    }

    /** Waga rzadkości nagrody (częstsze rzadkości pierwsze); bez rzadkości - na końcu. */
    private double rarityWeight(CrateReward reward) {
        var rarity = raritiesConfig.get(reward.getRarityId());
        return rarity == null ? -1 : rarity.getWeight();
    }

    private static String plain(String miniMessage) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(TextUtil.parse(miniMessage));
    }

    /** Pyta o wagę i dodaje przedmiot (cały stos, z komponentami) jako nagrodę. */
    private void addReward(Player player, ItemStack toAdd) {
        inputService.requestNumber(player, messages.raw("editor.prompt-reward-weight"), weight -> {
            String name = displayNameOf(toAdd);
            crate.getRewards().add(CrateReward.create(toAdd, weight, name));
            crateService.save(crate);
            messages.send(player, "editor.reward-added");
            refresh(player);
        });
    }

    private CrateReward findReward(String id) {
        for (CrateReward reward : crate.getRewards()) {
            if (reward.getId().equals(id)) {
                return reward;
            }
        }
        return null;
    }

    private String displayNameOf(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(item.getItemMeta().displayName());
        }
        return item.getType().name();
    }

    public Crate getCrate() {
        return crate;
    }
}
