package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.List;
import java.util.function.Consumer;

/**
 * GUI wyboru poziomu rzadkości dla nagrody. Wybór "Brak rzadkości" usuwa przypisanie.
 * Rzadkości pochodzą z rarities.yml.
 */
public class RaritySelectGui extends AbstractCrateGui {

    private final Consumer<String> onSelect;
    private final Runnable onBack;
    private final Keys keys;

    private final int noneSlot;
    private final int backSlot;

    public RaritySelectGui(GuiConfig guiConfig, RaritiesConfig raritiesConfig, Keys keys,
                            Consumer<String> onSelect, Runnable onBack) {
        this.keys = keys;
        this.onSelect = onSelect;
        this.onBack = onBack;

        ConfigurationSection section = guiConfig.raw().getConfigurationSection("rarity-select");
        create(TextUtil.parse(section.getString("title", "<white>Wybierz rzadkość")), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        List<Integer> raritySlots = section.getIntegerList("rarity-slots");
        Material rarityMaterial = Material.matchMaterial(section.getString("rarity-item-material", "PAPER"));

        int i = 0;
        for (Rarity rarity : raritiesConfig.getRarities().values()) {
            if (i >= raritySlots.size()) break;
            ItemStack item = new ItemBuilder(rarityMaterial == null ? Material.PAPER : rarityMaterial)
                    .name(rarity.getDisplayName())
                    .pdc(keys.guiValue, PersistentDataType.STRING, rarity.getId())
                    .build();
            inventory.setItem(raritySlots.get(i), item);
            i++;
        }

        this.noneSlot = section.getInt("none-slot", 21);
        Material noneMaterial = Material.matchMaterial(section.getString("none-item-material", "GRAY_DYE"));
        inventory.setItem(noneSlot, new ItemBuilder(noneMaterial == null ? Material.GRAY_DYE : noneMaterial)
                .name(section.getString("none-item-name", "<gray>Brak rzadkości"))
                .build());

        this.backSlot = section.getInt("back-slot", 26);
        Material backMaterial = Material.matchMaterial(section.getString("back-item-material", "ARROW"));
        inventory.setItem(backSlot, new ItemBuilder(backMaterial == null ? Material.ARROW : backMaterial)
                .name(section.getString("back-item-name", "<gray>« Powrót"))
                .build());
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == backSlot) {
            onBack.run();
            return;
        }
        if (slot == noneSlot) {
            onSelect.accept(null);
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        String rarityId = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.STRING);
        if (rarityId != null) {
            onSelect.accept(rarityId);
        }
    }
}
