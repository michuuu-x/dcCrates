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
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.List;

/**
 * GUI listy komend wykonywanych zawsze po otwarciu skrzyni (niezależnie od tego, jaka
 * nagroda padła) - różne od komend przypisanych do konkretnej nagrody typu COMMAND.
 */
public class CrateCommandsGui extends AbstractCrateGui {

    private final Crate crate;
    private final CrateService crateService;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;
    private final Keys keys;
    private final Runnable onBack;

    private final List<Integer> commandSlots;
    private final int addSlot;
    private final int backSlot;

    public CrateCommandsGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                             CrateService crateService, Keys keys, Crate crate, Runnable onBack) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.crateService = crateService;
        this.keys = keys;
        this.crate = crate;
        this.onBack = onBack;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", "<white>Komendy po otwarciu: <crate_name>")
                .replace("<crate_name>", crate.getDisplayName())), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.commandSlots = section.getIntegerList("command-slots");
        this.addSlot = section.getInt("add-slot", 21);
        this.backSlot = section.getInt("back-slot", 26);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("crate-open-commands");
    }

    private void render() {
        ConfigurationSection section = section();

        for (int slot : commandSlots) {
            inventory.setItem(slot, null);
        }

        Material commandMaterial = Material.matchMaterial(section.getString("command-item-material", "COMMAND_BLOCK"));
        List<String> commandLore = section.getStringList("command-item-lore");
        List<String> commands = crate.getOpenCommands();
        for (int i = 0; i < commandSlots.size() && i < commands.size(); i++) {
            ItemStack item = new ItemBuilder(commandMaterial == null ? Material.COMMAND_BLOCK : commandMaterial)
                    .name("<white>/" + commands.get(i))
                    .lore(commandLore)
                    .pdc(keys.guiValue, PersistentDataType.INTEGER, i)
                    .build();
            inventory.setItem(commandSlots.get(i), item);
        }

        Material addMaterial = Material.matchMaterial(section.getString("add-item-material", "LIME_DYE"));
        inventory.setItem(addSlot, new ItemBuilder(addMaterial)
                .name(section.getString("add-item-name", "<color:#05fa11>Dodaj komendę"))
                .lore(section.getStringList("add-item-lore"))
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
            inputService.requestText(player, messages.raw("editor.prompt-open-command"), value -> {
                String cleaned = value.startsWith("/") ? value.substring(1) : value;
                crate.getOpenCommands().add(cleaned);
                crateService.save(crate);
                messages.send(player, "editor.open-command-added");
                refresh(player);
            });
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        Integer index = clicked.getItemMeta().getPersistentDataContainer().get(keys.guiValue, PersistentDataType.INTEGER);
        if (index == null || index < 0 || index >= crate.getOpenCommands().size()) {
            return;
        }

        crate.getOpenCommands().remove((int) index);
        crateService.save(crate);
        messages.send(player, "editor.open-command-removed");
        refresh(player);
    }

    public Crate getCrate() {
        return crate;
    }
}
