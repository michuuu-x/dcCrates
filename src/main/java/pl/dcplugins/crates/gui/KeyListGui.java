package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.service.KeyService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * GUI listy kluczy - odpowiednik CrateListGui dla kluczy. Kliknięcie na klucz otwiera
 * jego edytor, przycisk "Dodaj nowy klucz" pozwala utworzyć nowy.
 */
public class KeyListGui extends AbstractCrateGui {

    private final Keys keys;
    private final Map<String, CrateKey> keyById;
    private final Consumer<CrateKey> onEdit;
    private final Consumer<Player> onCreateRequest;
    private final int addSlot;

    public KeyListGui(GuiConfig guiConfig, Keys keys, KeyService keyService, Map<String, CrateKey> keysById,
                       Consumer<CrateKey> onEdit, Consumer<Player> onCreateRequest) {
        this.keys = keys;
        this.keyById = keysById;
        this.onEdit = onEdit;
        this.onCreateRequest = onCreateRequest;

        var section = guiConfig.raw().getConfigurationSection("key-list");
        create(TextUtil.parse(section.getString("title", "<white>Lista kluczy")), section.getInt("size", 54));
        fillBorder(Material.matchMaterial(section.getString("border-material", "BLACK_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        int slot = section.getInt("start-slot", 10);
        List<String> loreTemplate = section.getStringList("entry-lore");
        for (CrateKey key : keysById.values()) {
            if (slot >= inventory.getSize() - 9) break;

            List<String> lore = new ArrayList<>();
            for (String line : loreTemplate) {
                lore.add(line.replace("<id>", key.getId()).replace("<virtual>", key.isVirtual() ? "Tak" : "Nie"));
            }

            var item = new ItemBuilder(keyService.buildKeyItem(key, 1))
                    .lore(lore)
                    .pdc(keys.guiValue, PersistentDataType.STRING, key.getId())
                    .build();
            inventory.setItem(slot, item);
            slot++;
        }

        this.addSlot = section.getInt("add-slot", 53);
        var addItem = new ItemBuilder(Material.matchMaterial(section.getString("add-item-material", "LIME_DYE")))
                .name(section.getString("add-item-name", "<color:#05fa11>Dodaj nowy klucz"))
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
        CrateKey key = keyById.get(id);
        if (key != null) {
            onEdit.accept(key);
        }
    }
}
