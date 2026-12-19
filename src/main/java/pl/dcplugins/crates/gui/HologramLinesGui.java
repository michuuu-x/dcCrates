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
import pl.dcplugins.crates.service.HologramManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.List;

/**
 * GUI zarządzania liniami hologramu danej skrzynki - dodawanie nowych linii, usuwanie
 * pojedynczych (PPM) oraz czyszczenie wszystkich naraz (powrót do domyślnej treści
 * z messages.yml). Wszystkie teksty/lore z menus/<menu>.yml (plik hologram-lines). Każda zmiana
 * od razu odświeża fizyczne hologramy nad wszystkimi blokami tej skrzynki.
 */
public class HologramLinesGui extends AbstractCrateGui {

    private final Crate crate;
    private final CrateService crateService;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;
    private final HologramManager hologramManager;
    private final Keys keys;
    private final Runnable onBack;

    private final List<Integer> lineSlots;
    private final int addSlot;
    private final int clearSlot;
    private final int toggleSlot;
    private final int backSlot;

    public HologramLinesGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                             CrateService crateService, HologramManager hologramManager, Keys keys, Crate crate, Runnable onBack) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.crateService = crateService;
        this.hologramManager = hologramManager;
        this.keys = keys;
        this.crate = crate;
        this.onBack = onBack;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", "<white>Hologram: <crate_name>")
                .replace("<crate_name>", crate.getDisplayName())), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.lineSlots = section.getIntegerList("line-slots");
        this.addSlot = section.getInt("add-slot", 21);
        this.clearSlot = section.getInt("clear-slot", 23);
        this.toggleSlot = section.getInt("toggle-slot", 19);
        this.backSlot = section.getInt("back-slot", 26);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("hologram-lines");
    }

    private void render() {
        ConfigurationSection section = section();

        for (int slot : lineSlots) {
            inventory.setItem(slot, null);
        }

        Material lineMaterial = Material.matchMaterial(section.getString("line-item-material", "PAPER"));
        List<String> lineLore = section.getStringList("line-item-lore");
        List<String> lines = crate.getHologramLines();
        for (int i = 0; i < lineSlots.size() && i < lines.size(); i++) {
            ItemStack item = new ItemBuilder(lineMaterial == null ? Material.PAPER : lineMaterial)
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
                .name(section.getString("clear-item-name", "<red>Wyczyść wszystkie linie"))
                .lore(section.getStringList("clear-item-lore"))
                .build());

        renderToggleButton();

        Material backMaterial = Material.matchMaterial(section.getString("back-item-material", "ARROW"));
        inventory.setItem(backSlot, new ItemBuilder(backMaterial)
                .name(section.getString("back-item-name", "<gray>« Powrót"))
                .build());
    }

    private void refresh(Player player) {
        render();
        player.openInventory(inventory);
    }

    private void renderToggleButton() {
        ConfigurationSection section = section();
        String materialKey = crate.isHologramEnabled() ? "toggle-item-material-on" : "toggle-item-material-off";
        Material material = Material.matchMaterial(section.getString(materialKey, crate.isHologramEnabled() ? "LIME_DYE" : "GRAY_DYE"));
        String label = crate.isHologramEnabled() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        String name = section.getString("toggle-item-name", "<yellow>Stan hologramu: <value>").replace("<value>", label);

        inventory.setItem(toggleSlot, new ItemBuilder(material == null ? Material.LIME_DYE : material)
                .name(name)
                .lore(section.getStringList("toggle-item-lore"))
                .build());
    }

    private void refreshWorldHolograms() {
        for (CrateLocation location : crateService.getLocationsForCrate(crate.getId())) {
            hologramManager.spawn(location);
        }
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
            inputService.requestText(player, messages.raw("editor.prompt-hologram-line"), value -> {
                crate.getHologramLines().add(value);
                crateService.save(crate);
                refreshWorldHolograms();
                messages.send(player, "editor.hologram-line-added");
                refresh(player);
            });
            return;
        }

        if (slot == clearSlot) {
            crate.getHologramLines().clear();
            crateService.save(crate);
            refreshWorldHolograms();
            messages.send(player, "editor.hologram-cleared");
            refresh(player);
            return;
        }

        if (slot == toggleSlot) {
            crate.setHologramEnabled(!crate.isHologramEnabled());
            crateService.save(crate);
            refreshWorldHolograms();
            messages.send(player, "editor.hologram-enabled-updated");
            refresh(player);
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        Integer index = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.INTEGER);
        if (index == null || index < 0 || index >= crate.getHologramLines().size()) {
            return;
        }

        crate.getHologramLines().remove((int) index);
        crateService.save(crate);
        refreshWorldHolograms();
        messages.send(player, "editor.hologram-line-removed");
        refresh(player);
    }

    public Crate getCrate() {
        return crate;
    }
}
