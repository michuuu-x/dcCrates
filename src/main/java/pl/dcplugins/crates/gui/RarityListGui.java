package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.service.NumberFormatter;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Edytor rzadkości: lista rzadkości z rarities.yml ze stronami, przycisk dodawania nowej (ID w oknie
 * dialogowym) i edycja po kliknięciu ({@link RarityEditGui}). Wygląd w menus/rarity-list.yml.
 */
public class RarityListGui extends AbstractListGui {

    private static final String MENU = "rarity-list";
    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9_-]+");

    private final GuiConfig guiConfig;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final RaritiesConfig raritiesConfig;
    private final NumberFormatter numbers;
    private final Runnable onBack;
    private final int addSlot;

    public RarityListGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                         RaritiesConfig raritiesConfig, NumberFormatter numbers, Runnable onBack, int page) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.raritiesConfig = raritiesConfig;
        this.numbers = numbers;
        this.onBack = onBack;
        build(guiConfig, MENU, new ArrayList<>(raritiesConfig.getRarities().keySet()), page, Map.of());
        this.addSlot = section.getInt("add-slot", 49);
        if (addSlot >= 0 && addSlot < inventory.getSize()) {
            inventory.setItem(addSlot, button("add", Material.LIME_DYE));
        }
    }

    @Override
    protected ItemStack entry(String id) {
        Rarity rarity = raritiesConfig.get(id);
        Map<String, String> placeholders = RarityEditGui.placeholders(rarity, messages, numbers);
        return new ItemBuilder(material("entry-material", Material.NAME_TAG))
                .name(section.getString("entry-name", "<name>"), placeholders)
                .lore(lore("entry-lore", placeholders))
                .glow(rarity.isGlow())
                .build();
    }

    @Override
    protected void onEntryClick(String id, ClickType click, Player player) {
        Rarity rarity = raritiesConfig.get(id);
        if (rarity != null) openEditor(player, rarity);
    }

    @Override
    protected boolean onOtherClick(int slot, ClickType click, Player player) {
        if (slot != addSlot) return false;
        inputService.requestText(player, messages.raw("editor.prompt-rarity-id"), value -> {
            String id = value.trim().toLowerCase(Locale.ROOT);
            if (!VALID_ID.matcher(id).matches()) {
                messages.send(player, "editor.rarity-invalid-id");
                openPage(player, page);
                return;
            }
            if (raritiesConfig.get(id) != null) {
                messages.send(player, "editor.rarity-exists", Map.of("id", id));
                openPage(player, page);
                return;
            }
            Rarity rarity = new Rarity(id, id, false, 1.0, null);
            raritiesConfig.put(rarity);
            raritiesConfig.save();
            messages.send(player, "editor.rarity-created", Map.of("id", id));
            openEditor(player, rarity);
        });
        return true;
    }

    private void openEditor(Player player, Rarity rarity) {
        RarityEditGui editor = new RarityEditGui(guiConfig, messages, inputService, raritiesConfig, numbers, rarity,
                () -> openPage(player, page));
        player.openInventory(editor.getInventory());
    }

    @Override
    protected void openPage(Player player, int page) {
        player.openInventory(new RarityListGui(guiConfig, messages, inputService, raritiesConfig, numbers, onBack, page)
                .getInventory());
    }

    @Override
    protected void onBack(Player player) {
        onBack.run();
    }
}
