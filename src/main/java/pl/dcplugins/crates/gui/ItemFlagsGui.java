package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Przełączniki flag przedmiotu (ItemFlag) nagrody. Flagi zapisują się na przedmiocie nagrody,
 * więc działają w podglądzie, animacjach i na przedmiocie, który dostaje gracz.
 * Wygląd i sloty z menus/item-flags.yml.
 */
public class ItemFlagsGui extends AbstractCrateGui {

    private final GuiConfig guiConfig;
    private final CrateService crateService;
    private final Crate crate;
    private final CrateReward reward;
    private final Runnable onBack;

    private final Map<Integer, ItemFlag> flagSlots = new HashMap<>();
    private final int backSlot;

    public ItemFlagsGui(GuiConfig guiConfig, CrateService crateService, Crate crate, CrateReward reward, Runnable onBack) {
        this.guiConfig = guiConfig;
        this.crateService = crateService;
        this.crate = crate;
        this.reward = reward;
        this.onBack = onBack;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", "<white>Flagi przedmiotu")), section.getInt("size", 36));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        ConfigurationSection slots = section.getConfigurationSection("flag-slots");
        if (slots != null) {
            for (String name : slots.getKeys(false)) {
                ItemFlag flag = parseFlag(name);
                int slot = slots.getInt(name, -1);
                if (flag != null && slot >= 0 && slot < inventory.getSize()) {
                    flagSlots.put(slot, flag);
                }
            }
        }

        this.backSlot = section.getInt("back-slot", 31);
        Material backMaterial = Material.matchMaterial(section.getString("back-item-material", "ARROW"));
        inventory.setItem(backSlot, new ItemBuilder(backMaterial == null ? Material.ARROW : backMaterial)
                .name(section.getString("back-item-name", "<gray>« Powrót"))
                .build());

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("item-flags");
    }

    private static ItemFlag parseFlag(String name) {
        try {
            return ItemFlag.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void render() {
        ConfigurationSection section = section();
        ItemMeta meta = reward.getDisplayItem().getItemMeta();
        for (Map.Entry<Integer, ItemFlag> entry : flagSlots.entrySet()) {
            boolean enabled = meta != null && meta.hasItemFlag(entry.getValue());
            Material material = Material.matchMaterial(section.getString(enabled ? "flag-material-on" : "flag-material-off", "PAPER"));
            String status = section.getString(enabled ? "status-on" : "status-off", "");
            String description = section.getString("flag-descriptions." + entry.getValue().name(), "");

            List<String> lore = new ArrayList<>();
            for (String line : section.getStringList("flag-lore")) {
                lore.add(line.replace("<status>", status).replace("<description>", description));
            }
            inventory.setItem(entry.getKey(), new ItemBuilder(material == null ? Material.PAPER : material)
                    .name(section.getString("flag-name", "<flag>").replace("<flag>", entry.getValue().name()))
                    .lore(lore)
                    .build());
        }
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == backSlot) {
            onBack.run();
            return;
        }
        ItemFlag flag = flagSlots.get(slot);
        if (flag == null) return;

        ItemStack item = reward.getDisplayItem().clone();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        if (meta.hasItemFlag(flag)) {
            meta.removeItemFlags(flag);
        } else {
            meta.addItemFlags(flag);
        }
        item.setItemMeta(meta);
        reward.setDisplayItem(item);
        crateService.save(crate);
        render();
    }
}
