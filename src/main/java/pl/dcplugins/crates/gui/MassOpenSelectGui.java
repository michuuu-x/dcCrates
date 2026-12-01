package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * GUI wyboru ilości skrzynek do otwarcia naraz ("Ile skrzynek otworzyć?" ze screenshota).
 * W przeciwieństwie do poprzedniej wersji, kliknięcie w konkretną ilość od razu
 * uruchamia otwieranie - bez osobnego przycisku "Potwierdź".
 */
public class MassOpenSelectGui extends AbstractCrateGui {

    private final Crate crate;
    private final Keys keys;
    private final BiConsumer<Player, Integer> onSelect;

    public MassOpenSelectGui(GuiConfig guiConfig, Keys keys, Crate crate, int available, int maxAmount,
                              BiConsumer<Player, Integer> onSelect) {
        this.crate = crate;
        this.keys = keys;
        this.onSelect = onSelect;

        var section = guiConfig.raw().getConfigurationSection("mass-open-select");
        create(TextUtil.parse(section.getString("title", "<white>Ile skrzynek otworzyć?")), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));

        Material amountMaterial = Material.matchMaterial(section.getString("amount-item-material", "CHEST"));
        int limit = Math.min(available, maxAmount);
        int startSlot = section.getInt("start-slot", 11);

        for (int amount = 1; amount <= limit; amount++) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("amount", String.valueOf(amount));

            ItemStack item = new ItemBuilder(amountMaterial)
                    .name(section.getString("amount-item-name", "<color:#05fa11>Otwórz x<amount>"), placeholders)
                    .lore(replacePlaceholders(section.getStringList("amount-item-lore"), placeholders))
                    .amount(Math.min(amount, 64))
                    .pdc(keys.guiValue, PersistentDataType.INTEGER, amount)
                    .build();
            inventory.setItem(startSlot + (amount - 1), item);
        }
    }

    private List<String> replacePlaceholders(List<String> raw, Map<String, String> placeholders) {
        List<String> result = new ArrayList<>();
        for (String line : raw) {
            String replaced = line;
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                replaced = replaced.replace("<" + entry.getKey() + ">", entry.getValue());
            }
            result.add(replaced);
        }
        return result;
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        Integer amount = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.INTEGER);
        if (amount == null) {
            return;
        }
        onSelect.accept(player, amount);
    }

    public Crate getCrate() {
        return crate;
    }
}
