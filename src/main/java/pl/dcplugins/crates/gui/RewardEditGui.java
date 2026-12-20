package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.model.RewardType;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pełny edytor pojedynczej nagrody: typ (ITEM/COMMAND), szansa, rzadkość, lista komend
 * (tylko dla typu COMMAND), flagi przedmiotu oraz usunięcie. Wszystkie teksty/lore z menus/<menu>.yml (plik
 * reward-edit), komunikaty z messages.yml.
 */
public class RewardEditGui extends AbstractCrateGui {

    private final Crate crate;
    private final CrateReward reward;
    private final CrateService crateService;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;
    private final RaritiesConfig raritiesConfig;
    private final RewardPresentationService presentationService;
    private final Keys keys;
    private final Runnable onBack;
    private final Runnable onDeleted;

    private final int previewSlot;
    private final int slotHint;
    private final int slotName;
    private final int slotType;
    private final int slotChance;
    private final int slotRarity;
    private final int slotCommands;
    private final int slotItemFlags;
    private final int slotDelete;
    private final int slotBack;

    public RewardEditGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                          CrateService crateService, RaritiesConfig raritiesConfig, RewardPresentationService presentationService,
                          Keys keys, Crate crate, CrateReward reward, Runnable onBack, Runnable onDeleted) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.crateService = crateService;
        this.raritiesConfig = raritiesConfig;
        this.presentationService = presentationService;
        this.keys = keys;
        this.crate = crate;
        this.reward = reward;
        this.onBack = onBack;
        this.onDeleted = onDeleted;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", "<white>Edycja nagrody")), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.previewSlot = section.getInt("preview-slot", 13);
        this.slotHint = section.getInt("slot-hint", 9);
        this.slotName = section.getInt("slot-name", 16);
        this.slotType = section.getInt("slot-type", 10);
        this.slotChance = section.getInt("slot-chance", 11);
        this.slotRarity = section.getInt("slot-rarity", 12);
        this.slotCommands = section.getInt("slot-commands", 14);
        this.slotItemFlags = section.getInt("slot-item-flags", 17);
        this.slotDelete = section.getInt("slot-delete", 15);
        this.slotBack = section.getInt("slot-back", 22);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("reward-edit");
    }

    private void render() {
        inventory.setItem(previewSlot, presentationService.buildDetailed(reward));
        inventory.setItem(slotHint, button("slot-hint", Map.of()));
        inventory.setItem(slotName, button("slot-name", Map.of("value", reward.getDisplayName())));
        inventory.setItem(slotType, button("slot-type", Map.of("value", reward.getRewardType().name())));
        inventory.setItem(slotChance, button("slot-chance", Map.of("value", String.valueOf(reward.getChance()))));

        Rarity rarity = raritiesConfig.get(reward.getRarityId());
        inventory.setItem(slotRarity, button("slot-rarity", Map.of("value", rarity != null ? rarity.getDisplayName() : messages.raw("editor.value-not-set"))));

        inventory.setItem(slotCommands, button("slot-commands", Map.of("amount", String.valueOf(reward.getCommands().size()))));
        org.bukkit.inventory.meta.ItemMeta meta = reward.getDisplayItem().getItemMeta();
        int enabledFlags = meta == null ? 0 : meta.getItemFlags().size();
        inventory.setItem(slotItemFlags, button("slot-item-flags", Map.of("amount", String.valueOf(enabledFlags))));
        inventory.setItem(slotDelete, button("slot-delete", Map.of()));
        inventory.setItem(slotBack, button("slot-back", Map.of()));
    }

    private void refresh(Player player) {
        render();
        player.openInventory(inventory);
    }

    private org.bukkit.inventory.ItemStack button(String prefix, Map<String, String> placeholders) {
        ConfigurationSection section = section();
        Material material = Material.matchMaterial(section.getString(prefix + "-material", "STONE"));
        String name = resolve(section.getString(prefix + "-name", prefix), placeholders);

        java.util.List<String> lore = new java.util.ArrayList<>();
        for (String line : section.getStringList(prefix + "-lore")) {
            lore.add(resolve(line, placeholders));
        }

        return new ItemBuilder(material == null ? Material.STONE : material)
                .name(name)
                .lore(lore)
                .build();
    }

    private String resolve(String raw, Map<String, String> placeholders) {
        String result = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("<" + entry.getKey() + ">", entry.getValue());
        }
        return result;
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == slotBack) {
            onBack.run();
        } else if (slot == previewSlot) {
            org.bukkit.inventory.ItemStack cursor = event.getCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                reward.setDisplayItem(cursor.clone());
                event.getView().setCursor(null);
                crateService.save(crate);
                messages.send(player, "editor.reward-item-updated");
                refresh(player);
            }
        } else if (slot == slotName) {
            inputService.requestText(player, messages.raw("editor.prompt-reward-name"), value -> {
                reward.setDisplayName(value);
                crateService.save(crate);
                messages.send(player, "editor.reward-name-updated");
                refresh(player);
            });
        } else if (slot == slotType) {
            List<InputRequestService.Choice> choices = new ArrayList<>();
            for (RewardType type : RewardType.values()) {
                choices.add(new InputRequestService.Choice(type.name(), type.name(),
                        messages.raw("choice-info.reward-type." + type.name())));
            }
            inputService.requestChoice(player, messages.raw("input.prompt-reward-type"), choices,
                    reward.getRewardType().name(), id -> {
                        reward.setRewardType(RewardType.valueOf(id));
                        crateService.save(crate);
                        messages.send(player, "editor.reward-type-updated");
                        refresh(player);
                    });
        } else if (slot == slotChance) {
            inputService.requestNumber(player, messages.raw("editor.prompt-reward-chance-edit"), chance -> {
                reward.setChance(chance);
                crateService.save(crate);
                messages.send(player, "editor.reward-chance-updated");
                refresh(player);
            });
        } else if (slot == slotRarity) {
            RaritySelectGui raritySelectGui = new RaritySelectGui(guiConfig, raritiesConfig, keys,
                    selectedRarityId -> {
                        reward.setRarityId(selectedRarityId);
                        crateService.save(crate);
                        messages.send(player, "editor.reward-rarity-updated");
                        refresh(player);
                    },
                    () -> refresh(player));
            player.openInventory(raritySelectGui.getInventory());
        } else if (slot == slotCommands) {
            CommandListGui commandListGui = new CommandListGui(guiConfig, messages, inputService, crateService, keys, crate, reward,
                    () -> refresh(player));
            player.openInventory(commandListGui.getInventory());
        } else if (slot == slotItemFlags) {
            ItemFlagsGui itemFlagsGui = new ItemFlagsGui(guiConfig, crateService, crate, reward, () -> refresh(player));
            player.openInventory(itemFlagsGui.getInventory());
        } else if (slot == slotDelete) {
            crate.getRewards().remove(reward);
            crateService.save(crate);
            messages.send(player, "editor.reward-removed");
            onDeleted.run();
        }
    }
}
