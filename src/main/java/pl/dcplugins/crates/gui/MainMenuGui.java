package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

/**
 * Główne menu administracyjne pluginu ("/crates" bez argumentów): spawner otwiera
 * listę skrzynek, klucz (tripwire hook) otwiera listę kluczy.
 */
public class MainMenuGui extends AbstractCrateGui {

    private final Runnable onOpenCrates;
    private final Runnable onOpenKeys;
    private final Runnable onOpenRarities;

    private final int slotCrates;
    private final int slotKeys;
    private final int slotRarities;

    public MainMenuGui(GuiConfig guiConfig, Runnable onOpenCrates, Runnable onOpenKeys, Runnable onOpenRarities) {
        this.onOpenRarities = onOpenRarities;
        this.onOpenCrates = onOpenCrates;
        this.onOpenKeys = onOpenKeys;

        ConfigurationSection section = guiConfig.raw().getConfigurationSection("main-menu");
        create(TextUtil.parse(section.getString("title", "<white>dcCrates - Menu główne")), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));

        this.slotCrates = section.getInt("slot-crates", 10);
        Material cratesMaterial = Material.matchMaterial(section.getString("slot-crates-material", "SPAWNER"));
        inventory.setItem(slotCrates, new ItemBuilder(cratesMaterial == null ? Material.SPAWNER : cratesMaterial)
                .name(section.getString("slot-crates-name", "<yellow>Zarządzaj skrzynkami"))
                .lore(section.getStringList("slot-crates-lore"))
                .build());

        this.slotKeys = section.getInt("slot-keys", 16);
        Material keysMaterial = Material.matchMaterial(section.getString("slot-keys-material", "TRIPWIRE_HOOK"));
        inventory.setItem(slotKeys, new ItemBuilder(keysMaterial == null ? Material.TRIPWIRE_HOOK : keysMaterial)
                .name(section.getString("slot-keys-name", "<yellow>Zarządzaj kluczami"))
                .lore(section.getStringList("slot-keys-lore"))
                .build());

        this.slotRarities = section.getInt("slot-rarities", 13);
        Material raritiesMaterial = Material.matchMaterial(section.getString("slot-rarities-material", "NETHER_STAR"));
        if (slotRarities >= 0 && slotRarities < inventory.getSize()) {
            inventory.setItem(slotRarities, new ItemBuilder(raritiesMaterial == null ? Material.NETHER_STAR : raritiesMaterial)
                    .name(section.getString("slot-rarities-name", ""))
                    .lore(section.getStringList("slot-rarities-lore"))
                    .build());
        }
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == slotCrates) {
            onOpenCrates.run();
        } else if (slot == slotKeys) {
            onOpenKeys.run();
        } else if (slot == slotRarities) {
            onOpenRarities.run();
        }
    }
}
