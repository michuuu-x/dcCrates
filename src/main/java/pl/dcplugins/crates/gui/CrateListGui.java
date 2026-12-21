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

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public class CrateListGui extends AbstractCrateGui {

    private final Keys keys;
    private final Map<String, Crate> crateById;
    private final Consumer<Crate> onEdit;
    private final Consumer<Player> onCreateRequest;
    private final int addSlot;

    /** @param icon ikona skrzyni (przedmiot modelu Nexo albo materiał bloku) */
    public CrateListGui(GuiConfig guiConfig, Keys keys, Map<String, Crate> crates, Function<Crate, ItemStack> icon,
                         Consumer<Crate> onEdit, Consumer<Player> onCreateRequest) {
        this.keys = keys;
        this.crateById = crates;
        this.onEdit = onEdit;
        this.onCreateRequest = onCreateRequest;

        var section = guiConfig.raw().getConfigurationSection("crate-list");
        create(TextUtil.parse(section.getString("title", "<white>Lista skrzynek")), section.getInt("size", 54));
        fillBorder(Material.matchMaterial(section.getString("border-material", "BLACK_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        int slot = section.getInt("start-slot", 10);
        List<String> loreTemplate = section.getStringList("entry-lore");
        String nameFormat = section.getString("entry-name-format", "<yellow><crate_name>");
        for (Crate crate : crates.values()) {
            if (slot >= inventory.getSize() - 9) break;

            List<String> lore = new java.util.ArrayList<>();
            for (String line : loreTemplate) {
                lore.add(line.replace("<id>", crate.getId()).replace("<amount>", String.valueOf(crate.getRewards().size())));
            }
            String name = nameFormat.replace("<crate_name>", crate.getDisplayName());

            var item = new ItemBuilder(icon.apply(crate))
                    .name(name)
                    .lore(lore)
                    .pdc(keys.guiValue, PersistentDataType.STRING, crate.getId())
                    .build();
            inventory.setItem(slot, item);
            slot++;
        }

        this.addSlot = section.getInt("add-slot", 53);
        var addItem = new ItemBuilder(Material.matchMaterial(section.getString("add-item-material", "LIME_DYE")))
                .name(section.getString("add-item-name", "<color:#05fa11>Dodaj nową skrzynkę"))
                .build();
        inventory.setItem(addSlot, addItem);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        if (event.getRawSlot() == addSlot) {
            onCreateRequest.accept(player);
            return;
        }
        var clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String id = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.STRING);
        if (id == null) return;
        Crate crate = crateById.get(id);
        if (crate != null) {
            onEdit.accept(crate);
        }
    }
}
