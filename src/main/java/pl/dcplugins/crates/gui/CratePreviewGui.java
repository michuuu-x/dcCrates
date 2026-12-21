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
 * GUI podglądu skrzynki: pula nagród ze stronami (lore z rzadkością, szansą oraz limitami i cooldownem dla
 * oglądającego gracza) i trzy osobne przyciski otwierania - z animacją, bez animacji i masowo. Przyciski
 * i strzałki stron mają własne sloty w menus/preview.yml ({@code open-*}, {@code previous-page-*}, {@code next-page-*}).
 */
public class CratePreviewGui extends AbstractCrateGui {

    private static final int NO_SLOT = -1;

    private final GuiConfig guiConfig;
    private final RewardPresentationService presentationService;
    private final Crate crate;
    private final Player viewer;
    private final BiConsumer<Player, OpenMode> onOpenRequest;
    private final int page;
    /** Slot przycisku -> tryb otwierania. */
    private final Map<Integer, OpenMode> openButtons = new HashMap<>();
    private int previousSlot = NO_SLOT;
    private int nextSlot = NO_SLOT;

    public CratePreviewGui(GuiConfig guiConfig, RewardPresentationService presentationService, Crate crate,
                           Player viewer, BiConsumer<Player, OpenMode> onOpenRequest) {
        this(guiConfig, presentationService, crate, viewer, 0, onOpenRequest);
    }

    public CratePreviewGui(GuiConfig guiConfig, RewardPresentationService presentationService, Crate crate,
                           Player viewer, int requestedPage, BiConsumer<Player, OpenMode> onOpenRequest) {
        this.guiConfig = guiConfig;
        this.presentationService = presentationService;
        this.crate = crate;
        this.viewer = viewer;
        this.onOpenRequest = onOpenRequest;

        ConfigurationSection section = guiConfig.raw().getConfigurationSection("preview");
        List<Integer> rewardSlots = section.getIntegerList("reward-slots");
        List<CrateReward> rewards = crate.getRewards();
        int perPage = Math.max(1, rewardSlots.size());
        int pages = Math.max(1, (rewards.size() + perPage - 1) / perPage);
        this.page = Math.clamp(requestedPage, 0, pages - 1);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("crate_name", crate.getDisplayName());
        placeholders.put("page", String.valueOf(page + 1));
        placeholders.put("pages", String.valueOf(pages));
        create(TextUtil.parse(section.getString("title", "<white>Skrzynka <crate_name>"), placeholders),
                section.getInt("size", 45));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));

        int from = page * perPage;
        for (int i = 0; i < rewardSlots.size() && from + i < rewards.size(); i++) {
            inventory.setItem(rewardSlots.get(i), presentationService.buildDetailed(crate, rewards.get(from + i), false, viewer));
        }

        Map<OpenMode, String> buttons = new EnumMap<>(OpenMode.class);
        buttons.put(OpenMode.ANIMATION, "open-animation");
        buttons.put(OpenMode.INSTANT, "open-instant");
        buttons.put(OpenMode.MASS, "open-mass");
        buttons.forEach((mode, key) -> {
            int slot = placeButton(section, key);
            if (slot != NO_SLOT) openButtons.put(slot, mode);
        });
        if (page > 0) previousSlot = placeButton(section, "previous-page");
        if (page < pages - 1) nextSlot = placeButton(section, "next-page");
    }

    /** Przycisk z kluczy {@code <key>-slot/-material/-name/-lore}; zwraca slot albo -1 (bez przycisku). */
    private int placeButton(ConfigurationSection section, String key) {
        int slot = section.getInt(key + "-slot", NO_SLOT);
        if (slot < 0 || slot >= inventory.getSize()) return NO_SLOT;
        Material material = Material.matchMaterial(section.getString(key + "-material", "CHEST"));
        inventory.setItem(slot, new ItemBuilder(material == null ? Material.CHEST : material)
                .name(section.getString(key + "-name", ""))
                .lore(section.getStringList(key + "-lore"))
                .build());
        return slot;
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == previousSlot || slot == nextSlot) {
            int target = slot == previousSlot ? page - 1 : page + 1;
            player.openInventory(new CratePreviewGui(guiConfig, presentationService, crate, viewer, target, onOpenRequest)
                    .getInventory());
            return;
        }
        OpenMode mode = openButtons.get(slot);
        if (mode != null) onOpenRequest.accept(player, mode);
    }

    public Crate getCrate() {
        return crate;
    }
}
