package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.List;

/**
 * GUI zarządzania opisem skrzyni - dodawanie nowych linii, usuwanie pojedynczych (PPM)
 * oraz czyszczenie wszystkich naraz. Wszystkie teksty/lore z menus/<menu>.yml (plik
 * crate-description). Służy do opisu skrzyni i opisu nagrody - linie i zapis podaje wywołujący.
 */
public class CrateDescriptionGui extends AbstractCrateGui {

    private final List<String> lines;
    private final Runnable onSave;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;
    private final Keys keys;
    private final Runnable onBack;

    private final List<Integer> lineSlots;
    private final int addSlot;
    private final int clearSlot;
    private final int backSlot;

    public CrateDescriptionGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                                Keys keys, String titleName, List<String> lines, Runnable onSave, Runnable onBack) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.keys = keys;
        this.lines = lines;
        this.onSave = onSave;
        this.onBack = onBack;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", "<white>Opis: <crate_name>")
                .replace("<crate_name>", titleName)), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.lineSlots = section.getIntegerList("line-slots");
        this.addSlot = section.getInt("add-slot", 21);
        this.clearSlot = section.getInt("clear-slot", 23);
        this.backSlot = section.getInt("back-slot", 26);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("crate-description");
    }

    private void render() {
        ConfigurationSection section = section();

        for (int slot : lineSlots) {
            inventory.setItem(slot, null);
        }

        Material lineMaterial = Material.matchMaterial(section.getString("line-item-material", "WRITABLE_BOOK"));
        List<String> lineLore = section.getStringList("line-item-lore");
        for (int i = 0; i < lineSlots.size() && i < lines.size(); i++) {
            ItemStack item = new ItemBuilder(lineMaterial == null ? Material.WRITABLE_BOOK : lineMaterial)
                    .name(lines.get(i))
                    .lore(lineLore)
                    .pdc(keys.guiValue, PersistentDataType.INTEGER, i)
                    .build();
            inventory.setItem(lineSlots.get(i), item);
        }

        Material addMaterial = Material.matchMaterial(section.getString("add-item-material", "LIME_DYE"));
        inventory.setItem(addSlot, new ItemBuilder(addMaterial)
                .name(section.getString("add-item-name", "<color:#05fa11>Dodaj linię"))
                .build());

        Material clearMaterial = Material.matchMaterial(section.getString("clear-item-material", "BARRIER"));
        inventory.setItem(clearSlot, new ItemBuilder(clearMaterial)
                .name(section.getString("clear-item-name", "<red>Wyczyść cały opis"))
                .build());

        Material backMaterial = Material.matchMaterial(section.getString("back-item-material", "ARROW"));
        inventory.setItem(backSlot, new ItemBuilder(backMaterial)
                .name(section.getString("back-item-name", "<gray>« Powrót"))
                .build());
    }

    private void refresh(Player player) {
        render();
        player.openInventory(inventory);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == backSlot) {
            onBack.run();
            return;
        }

        if (slot == addSlot) {
            inputService.requestText(player, messages.raw("editor.prompt-description-line"), value -> {
                lines.add(value);
                onSave.run();
                messages.send(player, "editor.description-line-added");
                refresh(player);
            });
            return;
        }

        if (slot == clearSlot) {
            lines.clear();
            onSave.run();
            messages.send(player, "editor.description-cleared");
            refresh(player);
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        Integer index = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.INTEGER);
        if (index == null || index < 0 || index >= lines.size()) {
            return;
        }

        lines.remove((int) index);
        onSave.run();
        messages.send(player, "editor.description-line-removed");
        refresh(player);
    }
}
