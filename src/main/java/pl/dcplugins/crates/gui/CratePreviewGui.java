package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.OpenMode;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * GUI podglądu skrzynki - odwzorowuje "Skrzynka Pospolita" ze screenshotów:
 * przedmiot "otwierający" z trzema trybami (LPM = animacja, SHIFT+LPM = bez animacji,
 * PPM = masowe otwieranie) oraz podgląd puli nagród (z lore rzadkości i efektem świecenia).
 */
public class CratePreviewGui extends AbstractCrateGui {

    private final Crate crate;
    private final BiConsumer<Player, OpenMode> onOpenRequest;
    private final int openSlot;

    public CratePreviewGui(GuiConfig guiConfig, RewardPresentationService presentationService, Crate crate,
                           BiConsumer<Player, OpenMode> onOpenRequest) {
        this.crate = crate;
        this.onOpenRequest = onOpenRequest;

        var section = guiConfig.raw().getConfigurationSection("preview");
        int size = section.getInt("size", 45);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("crate_name", crate.getDisplayName());

        create(TextUtil.parse(section.getString("title", "<white>Skrzynka <crate_name>"), placeholders), size);
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));

        List<Integer> rewardSlots = section.getIntegerList("reward-slots");
        List<CrateReward> rewards = crate.getRewards();
        for (int i = 0; i < rewardSlots.size() && i < rewards.size(); i++) {
            CrateReward reward = rewards.get(i);
            inventory.setItem(rewardSlots.get(i), presentationService.buildDetailed(reward));
        }

        this.openSlot = section.getInt("open-slot", 40);
        Material openMaterial = Material.matchMaterial(section.getString("open-item-material", "CHEST"));
        ItemStack openItem = new ItemBuilder(openMaterial)
                .name(section.getString("open-item-name", "<green>Kliknij, aby otworzyć"))
                .lore(section.getStringList("open-item-lore"))
                .build();
        inventory.setItem(openSlot, openItem);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        if (event.getRawSlot() != openSlot) {
            return;
        }

        ClickType click = event.getClick();
        if (click == ClickType.RIGHT) {
            onOpenRequest.accept(player, OpenMode.MASS);
        } else if (click == ClickType.SHIFT_LEFT) {
            onOpenRequest.accept(player, OpenMode.INSTANT);
        } else if (click == ClickType.LEFT) {
            onOpenRequest.accept(player, OpenMode.ANIMATION);
        }
    }

    public Crate getCrate() {
        return crate;
    }
}
