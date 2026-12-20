package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lista modeli do wyboru (papier z ID modelu), ze stronami: modele Nexo dla wyglądu klucza i modele
 * ModelEngine dla skrzynki. Kliknięcie modelu przekazuje jego ID do {@code onSelect}, a SHIFT + PPM
 * (gdy podano {@code onShowAnimations}) otwiera listę animacji modelu. Wygląd w menus/model-select.yml.
 */
public class ModelSelectGui extends AbstractListGui {

    private static final String MENU = "model-select";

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
    private final Consumer<String> onShowAnimations;
    private final Runnable onBack;

    /**
     * @param selected         aktualny model (wyróżniony na liście) albo {@code null}
     * @param onSelect         wywoływane z ID klikniętego modelu
     * @param onShowAnimations SHIFT + PPM na modelu (lista jego animacji) albo {@code null} = bez animacji
     * @param onBack           powrót do edytora bez zmian
     */
    public ModelSelectGui(GuiConfig guiConfig, Source source, List<String> models, String selected,
                          Consumer<String> onSelect, Consumer<String> onShowAnimations, Runnable onBack) {
        this(guiConfig, source, models, selected, onSelect, onShowAnimations, onBack, 0);
    }

    /** Jak wyżej, od strony {@code page} (np. powrót z listy animacji na tę samą stronę). */
    public ModelSelectGui(GuiConfig guiConfig, Source source, List<String> models, String selected,
                           Consumer<String> onSelect, Consumer<String> onShowAnimations, Runnable onBack, int page) {
        this.guiConfig = guiConfig;
        this.source = source;
        this.models = models;
        this.selected = selected;
        this.onSelect = onSelect;
        this.onShowAnimations = onShowAnimations;
        this.onBack = onBack;
        String sourceLabel = guiConfig.raw().getString(MENU + "." + source.labelKey, source.name());
        build(guiConfig, MENU, models, page, Map.of("source", sourceLabel));
    }

    @Override
    protected ItemStack entry(String model) {
        boolean isSelected = model.equals(selected);
        Map<String, String> placeholders = Map.of("model", model);
        List<String> lore = new java.util.ArrayList<>(lore(isSelected ? "selected-lore" : "entry-lore", placeholders));
        if (onShowAnimations != null) {
            lore.addAll(lore("animations-hint", placeholders));
        }
        return new ItemBuilder(material("entry-material", Material.PAPER))
                .name(section.getString("entry-name", "<model>"), placeholders)
                .lore(lore)
                .glow(isSelected && section.getBoolean("selected-glow", true))
                .build();
    }

    @Override
    protected void onEntryClick(String model, ClickType click, Player player) {
        if (click == ClickType.SHIFT_RIGHT) {
            if (onShowAnimations != null) onShowAnimations.accept(model);
            return;
        }
        onSelect.accept(model);
    }

    @Override
    protected void openPage(Player player, int target) {
        player.openInventory(new ModelSelectGui(guiConfig, source, models, selected, onSelect, onShowAnimations,
                onBack, target).getInventory());
    }

    @Override
    protected void onBack(Player player) {
        onBack.run();
    }
}
