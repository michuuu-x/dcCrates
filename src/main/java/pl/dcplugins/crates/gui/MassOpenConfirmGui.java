package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Opcjonalny ekran potwierdzenia przed masowym otwarciem (włączany/wyłączany przez
 * config.yml -> mass-open.confirm-enabled). Pokazuje ilość i koszt, po czym gracz
 * albo potwierdza, albo anuluje.
 */
public class MassOpenConfirmGui extends AbstractCrateGui {

    private final Crate crate;
    private final int amount;
    private final int confirmSlot;
    private final int cancelSlot;
    private final BiConsumer<Player, Integer> onConfirm;
    private final Consumer<Player> onCancel;

    public MassOpenConfirmGui(GuiConfig guiConfig, Crate crate, int amount,
                               BiConsumer<Player, Integer> onConfirm, Consumer<Player> onCancel) {
        this.crate = crate;
        this.amount = amount;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;

        var section = guiConfig.raw().getConfigurationSection("mass-open-confirm");
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("amount", String.valueOf(amount));
        placeholders.put("crate_name", crate.getDisplayName());

        create(TextUtil.parse(section.getString("title", "<white>Potwierdź otwarcie x<amount>"), placeholders), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));

        int infoSlot = section.getInt("info-slot", 13);
        Material infoMaterial = Material.matchMaterial(section.getString("info-material", "CHEST"));
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList("info-lore")) {
            String replaced = line;
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                replaced = replaced.replace("<" + entry.getKey() + ">", entry.getValue());
            }
            lore.add(replaced);
        }
        inventory.setItem(infoSlot, new ItemBuilder(infoMaterial)
                .name(section.getString("info-name", "<yellow><crate_name>"), placeholders)
                .lore(lore)
                .build());

        this.confirmSlot = section.getInt("confirm-slot", 11);
        Material confirmMaterial = Material.matchMaterial(section.getString("confirm-material", "LIME_DYE"));
        inventory.setItem(confirmSlot, new ItemBuilder(confirmMaterial)
                .name(section.getString("confirm-name", "<color:#05fa11>Potwierdź"))
                .build());

        this.cancelSlot = section.getInt("cancel-slot", 15);
        Material cancelMaterial = Material.matchMaterial(section.getString("cancel-material", "RED_DYE"));
        inventory.setItem(cancelSlot, new ItemBuilder(cancelMaterial)
                .name(section.getString("cancel-name", "<color:#f01f1f>Anuluj"))
                .build());
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == confirmSlot) {
            onConfirm.accept(player, amount);
        } else if (slot == cancelSlot) {
            onCancel.accept(player);
            player.closeInventory();
        }
    }

    public Crate getCrate() {
        return crate;
    }
}
