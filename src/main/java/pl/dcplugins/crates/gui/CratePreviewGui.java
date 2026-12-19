package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.OpenMode;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * GUI podglądu skrzynki: pula nagród (z lore rzadkości i efektem świecenia) i trzy osobne przyciski
 * otwierania - z animacją, bez animacji i masowo. Każdy przycisk ma własny slot, przedmiot, nazwę i opis
 * w menus/preview.yml ({@code open-animation-*}, {@code open-instant-*}, {@code open-mass-*}).
 */
public class CratePreviewGui extends AbstractCrateGui {

    private static final int NO_SLOT = -1;

    private final Crate crate;
    private final BiConsumer<Player, OpenMode> onOpenRequest;
    /** Slot przycisku -> tryb otwierania. */
    private final Map<Integer, OpenMode> openButtons = new HashMap<>();

    public CratePreviewGui(GuiConfig guiConfig, RewardPresentationService presentationService, Crate crate,
                           BiConsumer<Player, OpenMode> onOpenRequest) {
        this.crate = crate;
        this.onOpenRequest = onOpenRequest;

        ConfigurationSection section = guiConfig.raw().getConfigurationSection("preview");
        int size = section.getInt("size", 45);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("crate_name", crate.getDisplayName());

        create(TextUtil.parse(section.getString("title", "<white>Skrzynka <crate_name>"), placeholders), size);
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));

        List<Integer> rewardSlots = section.getIntegerList("reward-slots");
        List<CrateReward> rewards = crate.getRewards();
        for (int i = 0; i < rewardSlots.size() && i < rewards.size(); i++) {
            inventory.setItem(rewardSlots.get(i), presentationService.buildDetailed(rewards.get(i)));
        }

        Map<OpenMode, String> buttons = new EnumMap<>(OpenMode.class);
        buttons.put(OpenMode.ANIMATION, "open-animation");
        buttons.put(OpenMode.INSTANT, "open-instant");
        buttons.put(OpenMode.MASS, "open-mass");
        buttons.forEach((mode, key) -> placeOpenButton(section, key, mode));
    }

    /** Przycisk otwierania z kluczy {@code <key>-slot/-material/-name/-lore}; slot -1 = bez przycisku. */
    private void placeOpenButton(ConfigurationSection section, String key, OpenMode mode) {
        int slot = section.getInt(key + "-slot", NO_SLOT);
        if (slot < 0 || slot >= inventory.getSize()) return;
        Material material = Material.matchMaterial(section.getString(key + "-material", "CHEST"));
        inventory.setItem(slot, new ItemBuilder(material == null ? Material.CHEST : material)
                .name(section.getString(key + "-name", ""))
                .lore(section.getStringList(key + "-lore"))
                .build());
        openButtons.put(slot, mode);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        OpenMode mode = openButtons.get(event.getRawSlot());
        if (mode != null) onOpenRequest.accept(player, mode);
    }

    public Crate getCrate() {
        return crate;
    }
}
