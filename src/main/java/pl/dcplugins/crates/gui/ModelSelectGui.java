package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lista modeli do wyboru (papier z ID modelu), ze stronami: modele Nexo dla wyglądu klucza i modele
 * ModelEngine dla skrzynki. Kliknięcie modelu przekazuje jego ID do {@code onSelect}; wygląd
 * w menus/model-select.yml.
 */
public class ModelSelectGui extends AbstractCrateGui {

    /** Skąd pochodzą modele - wybiera napis {@code <source>} z pliku menu. */
    public enum Source {
        NEXO("source-nexo"),
        MODELENGINE("source-modelengine");

        private final String labelKey;

        Source(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private final GuiConfig guiConfig;
    private final Source source;
    private final List<String> models;
    private final String selected;
    private final Consumer<String> onSelect;
    private final Runnable onBack;
    private final int page;
    /** Slot -> ID modelu na tej stronie. */
    private final Map<Integer, String> modelBySlot = new HashMap<>();
    private final int previousSlot;
    private final int nextSlot;
    private final int backSlot;
    private final int pages;

    /**
     * @param selected aktualny model (wyróżniony na liście) albo {@code null}
     * @param onSelect wywoływane z ID klikniętego modelu
     * @param onBack   powrót do edytora bez zmian
     */
    public ModelSelectGui(GuiConfig guiConfig, Source source, List<String> models, String selected,
                          Consumer<String> onSelect, Runnable onBack) {
        this(guiConfig, source, models, selected, onSelect, onBack, 0);
    }

    private ModelSelectGui(GuiConfig guiConfig, Source source, List<String> models, String selected,
                           Consumer<String> onSelect, Runnable onBack, int page) {
        this.guiConfig = guiConfig;
        this.source = source;
        this.models = models;
        this.selected = selected;
        this.onSelect = onSelect;
        this.onBack = onBack;

        ConfigurationSection section = guiConfig.raw().getConfigurationSection("model-select");
        int size = section.getInt("size", 54);
        List<Integer> slots = innerSlots(size);
        this.pages = Math.max(1, (models.size() + slots.size() - 1) / Math.max(1, slots.size()));
        this.page = Math.clamp(page, 0, pages - 1);

        Map<String, String> titlePlaceholders = Map.of(
                "source", section.getString(source.labelKey, source.name()),
                "page", String.valueOf(this.page + 1),
                "pages", String.valueOf(pages));
        create(TextUtil.parse(section.getString("title", "<black>Wybór modelu"), titlePlaceholders), size);
        fillBorder(material(section, "border-material", Material.BLACK_STAINED_GLASS_PANE));

        int from = this.page * slots.size();
        for (int i = 0; i < slots.size() && from + i < models.size(); i++) {
            String model = models.get(from + i);
            inventory.setItem(slots.get(i), entry(section, model));
            modelBySlot.put(slots.get(i), model);
        }
        if (models.isEmpty()) {
            inventory.setItem(section.getInt("empty-slot", 22), button(section, "empty", Material.BARRIER));
        }

        this.previousSlot = this.page > 0 ? section.getInt("previous-slot", 48) : -1;
        this.nextSlot = this.page < pages - 1 ? section.getInt("next-slot", 50) : -1;
        this.backSlot = section.getInt("back-slot", 45);
        if (previousSlot >= 0) inventory.setItem(previousSlot, button(section, "previous", Material.ARROW));
        if (nextSlot >= 0) inventory.setItem(nextSlot, button(section, "next", Material.ARROW));
        inventory.setItem(backSlot, button(section, "back", Material.ARROW));
        placeMainMenuButton(guiConfig, section);
    }

    /** Sloty wewnątrz ramki (bez pierwszego i ostatniego rzędu oraz skrajnych kolumn). */
    private static List<Integer> innerSlots(int size) {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 9; slot < size - 9; slot++) {
            int column = slot % 9;
            if (column != 0 && column != 8) slots.add(slot);
        }
        return slots;
    }

    private ItemStack entry(ConfigurationSection section, String model) {
        boolean isSelected = model.equals(selected);
        Map<String, String> placeholders = Map.of("model", model);
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList(isSelected ? "selected-lore" : "entry-lore")) {
            lore.add(line.replace("<model>", model));
        }
        return new ItemBuilder(material(section, "entry-material", Material.PAPER))
                .name(section.getString("entry-name", "<model>"), placeholders)
                .lore(lore)
                .glow(isSelected && section.getBoolean("selected-glow", true))
                .build();
    }

    private static ItemStack button(ConfigurationSection section, String prefix, Material fallback) {
        return new ItemBuilder(material(section, prefix + "-material", fallback))
                .name(section.getString(prefix + "-name", ""))
                .lore(section.getStringList(prefix + "-lore"))
                .build();
    }

    private static Material material(ConfigurationSection section, String path, Material fallback) {
        Material material = Material.matchMaterial(section.getString(path, ""));
        return material == null ? fallback : material;
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        String model = modelBySlot.get(slot);
        if (model != null) {
            onSelect.accept(model);
        } else if (slot == backSlot) {
            onBack.run();
        } else if (slot == previousSlot || slot == nextSlot) {
            int target = slot == nextSlot ? page + 1 : page - 1;
            player.openInventory(new ModelSelectGui(guiConfig, source, models, selected, onSelect, onBack, target)
                    .getInventory());
        }
    }
}
