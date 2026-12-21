package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.service.NumberFormatter;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Edycja jednej rzadkości: nazwa, waga (Rarity Weights), kolor tła w animacji ROLL, poświata i usunięcie.
 * Zmiany od razu zapisywane do rarities.yml. Wygląd w menus/rarity-edit.yml.
 */
public class RarityEditGui extends AbstractCrateGui {

    private static final String MENU = "rarity-edit";
    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final String CLEAR_COLOR = "-";
    private static final String ENABLED = "enabled";
    private static final String DISABLED = "disabled";

    private final GuiConfig guiConfig;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final RaritiesConfig raritiesConfig;
    private final NumberFormatter numbers;
    private final Rarity rarity;
    private final Runnable onBack;
    private final Map<Integer, String> buttons = new HashMap<>();

    public RarityEditGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                         RaritiesConfig raritiesConfig, NumberFormatter numbers, Rarity rarity, Runnable onBack) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.raritiesConfig = raritiesConfig;
        this.numbers = numbers;
        this.rarity = rarity;
        this.onBack = onBack;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", ""), Map.of("id", rarity.getId())), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "BLACK_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);
        render();
    }

    /** Placeholdery rzadkości dla menu: {@code <id>}, {@code <name>}, {@code <weight>}, {@code <color>}, {@code <glow>}. */
    static Map<String, String> placeholders(Rarity rarity, MessagesManager messages, NumberFormatter numbers) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("id", rarity.getId());
        placeholders.put("name", rarity.getDisplayName());
        placeholders.put("weight", numbers.format(rarity.getWeight()));
        placeholders.put("color", rarity.getColor() == null ? messages.raw("editor.value-default") : rarity.getColor());
        placeholders.put("glow", messages.raw(rarity.isGlow() ? "editor.value-enabled" : "editor.value-disabled"));
        return placeholders;
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection(MENU);
    }

    private void render() {
        Map<String, String> placeholders = placeholders(rarity, messages, numbers);
        buttons.clear();
        for (String key : List.of("slot-name", "slot-weight", "slot-color", "slot-glow", "slot-delete", "slot-back")) {
            place(key, placeholders);
        }
    }

    private void place(String key, Map<String, String> placeholders) {
        ConfigurationSection section = section();
        int slot = section.getInt(key, -1);
        if (slot < 0 || slot >= inventory.getSize()) return;
        Material material = Material.matchMaterial(section.getString(key + "-material", "PAPER"));
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList(key + "-lore")) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                line = line.replace("<" + entry.getKey() + ">", entry.getValue());
            }
            lore.add(line);
        }
        inventory.setItem(slot, new ItemBuilder(material == null ? Material.PAPER : material)
                .name(section.getString(key + "-name", ""), placeholders)
                .lore(lore)
                .glow(key.equals("slot-glow") && rarity.isGlow())
                .build());
        buttons.put(slot, key);
    }

    private void saveAndRefresh(Player player) {
        raritiesConfig.put(rarity);
        raritiesConfig.save();
        messages.send(player, "editor.rarity-saved");
        render();
        player.openInventory(inventory);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        String button = buttons.get(event.getRawSlot());
        if (button == null) return;
        switch (button) {
            case "slot-name" -> inputService.requestText(player, messages.raw("editor.prompt-rarity-name"), value -> {
                rarity.setDisplayName(value);
                saveAndRefresh(player);
            });
            case "slot-weight" -> inputService.requestNumber(player, messages.raw("editor.prompt-rarity-weight"), value -> {
                rarity.setWeight(Math.max(0, value));
                saveAndRefresh(player);
            });
            case "slot-color" -> inputService.requestText(player, messages.raw("editor.prompt-rarity-color"), value -> {
                String color = value.trim();
                if (color.equals(CLEAR_COLOR)) {
                    rarity.setColor(null);
                } else if (HEX_COLOR.matcher(color).matches()) {
                    rarity.setColor(color.toUpperCase(Locale.ROOT));
                } else {
                    messages.send(player, "editor.rarity-invalid-color");
                    player.openInventory(inventory);
                    return;
                }
                saveAndRefresh(player);
            });
            case "slot-glow" -> inputService.requestChoice(player, messages.raw("input.prompt-rarity-glow"), List.of(
                            new InputRequestService.Choice(ENABLED, messages.raw("editor.value-enabled")),
                            new InputRequestService.Choice(DISABLED, messages.raw("editor.value-disabled"))),
                    rarity.isGlow() ? ENABLED : DISABLED, id -> {
                        rarity.setGlow(ENABLED.equals(id));
                        saveAndRefresh(player);
                    });
            case "slot-delete" -> {
                raritiesConfig.remove(rarity.getId());
                raritiesConfig.save();
                messages.send(player, "editor.rarity-deleted", Map.of("id", rarity.getId()));
                onBack.run();
            }
            case "slot-back" -> onBack.run();
            default -> { }
        }
    }
}
