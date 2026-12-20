package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Lista modeli do wyboru, ze stronami i wyszukiwarką: modele Nexo dla wyglądu klucza (z prawdziwą teksturą
 * przedmiotu) i modele ModelEngine dla skrzynki (przedmiot z menu). Kliknięcie modelu przekazuje jego ID
 * do {@code onSelect}, a SHIFT + PPM (gdy podano {@code onShowAnimations}) otwiera listę animacji modelu.
 * Przycisk wyszukiwania pyta o fragment ID w oknie dialogowym i zawęża listę. Wygląd w menus/model-select.yml.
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

    /**
     * Stałe ustawienia listy (te same na każdej stronie i przy każdym wyszukiwaniu).
     *
     * @param selected         aktualny model (wyróżniony na liście) albo {@code null}
     * @param icon             przedmiot pokazujący model (np. przedmiot Nexo) albo {@code null} = entry-material;
     *                         gdy zwróci {@code null}, też używany jest entry-material
     * @param onSelect         wywoływane z ID klikniętego modelu
     * @param onShowAnimations SHIFT + PPM na modelu (lista jego animacji) albo {@code null} = bez animacji;
     *                         dostaje ID modelu i akcję powrotu na tę samą stronę i wyszukiwanie listy
     * @param onBack           powrót do edytora bez zmian
     */
    public record Setup(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                        Source source, List<String> models, @Nullable String selected,
                        @Nullable Function<String, ItemStack> icon, Consumer<String> onSelect,
                        @Nullable BiConsumer<String, Runnable> onShowAnimations, Runnable onBack) {
    }

    private final Setup setup;
    private final String query;
    private final int searchSlot;

    public ModelSelectGui(Setup setup) {
        this(setup, "", 0);
    }

    /**
     * @param query wyszukiwany fragment ID (pusty = wszystkie modele)
     * @param page  strona (np. powrót z listy animacji na tę samą stronę)
     */
    public ModelSelectGui(Setup setup, String query, int page) {
        this.setup = setup;
        this.query = query == null ? "" : query.trim();
        String sourceLabel = setup.guiConfig().raw().getString(MENU + "." + setup.source().labelKey,
                setup.source().name());
        build(setup.guiConfig(), MENU, filtered(), page, Map.of("source", sourceLabel));
        this.searchSlot = section.getInt("search-slot", 8);
        if (searchSlot >= 0 && searchSlot < inventory.getSize()) {
            inventory.setItem(searchSlot, searchButton());
        }
    }

    private List<String> filtered() {
        if (query.isEmpty()) return setup.models();
        String needle = query.toLowerCase(Locale.ROOT);
        return setup.models().stream().filter(id -> id.toLowerCase(Locale.ROOT).contains(needle)).toList();
    }

    private ItemStack searchButton() {
        boolean active = !query.isEmpty();
        Map<String, String> placeholders = Map.of("query", query);
        return new ItemBuilder(material("search-material", Material.COMPASS))
                .name(section.getString("search-name", ""), placeholders)
                .lore(lore(active ? "search-active-lore" : "search-lore", placeholders))
                .glow(active && section.getBoolean("search-active-glow", true))
                .build();
    }

    @Override
    protected ItemStack entry(String model) {
        boolean isSelected = model.equals(setup.selected());
        Map<String, String> placeholders = Map.of("model", model);
        List<String> lore = new ArrayList<>(lore(isSelected ? "selected-lore" : "entry-lore", placeholders));
        if (setup.onShowAnimations() != null) {
            lore.addAll(lore("animations-hint", placeholders));
        }
        return builderFor(model)
                .name(section.getString("entry-name", "<model>"), placeholders)
                .lore(lore)
                .glow(isSelected && section.getBoolean("selected-glow", true))
                .build();
    }

    /** Prawdziwy wygląd modelu (gdy jest i włączony w menu), inaczej entry-material. */
    private ItemBuilder builderFor(String model) {
        if (setup.icon() != null && section.getBoolean("entry-use-model-item", true)) {
            ItemStack item = setup.icon().apply(model);
            if (item != null && !item.isEmpty()) {
                ItemStack single = item.clone();
                single.setAmount(1);
                return new ItemBuilder(single);
            }
        }
        return new ItemBuilder(material("entry-material", Material.PAPER));
    }

    @Override
    protected String emptyButton() {
        return query.isEmpty() ? "empty" : "no-results";
    }

    @Override
    protected void onEntryClick(String model, ClickType click, Player player) {
        if (click == ClickType.SHIFT_RIGHT) {
            if (setup.onShowAnimations() != null) {
                setup.onShowAnimations().accept(model, () -> open(player, query, page));
            }
            return;
        }
        setup.onSelect().accept(model);
    }

    @Override
    protected boolean onOtherClick(int slot, ClickType click, Player player) {
        if (slot != searchSlot || searchSlot < 0) return false;
        if (click.isRightClick()) {
            if (!query.isEmpty()) open(player, "", 0);
            return true;
        }
        setup.inputService().requestText(player, setup.messages().raw("editor.prompt-model-search"),
                value -> open(player, value, 0));
        return true;
    }

    @Override
    protected void openPage(Player player, int target) {
        open(player, query, target);
    }

    private void open(Player player, String newQuery, int target) {
        player.openInventory(new ModelSelectGui(setup, newQuery, target).getInventory());
    }

    @Override
    protected void onBack(Player player) {
        setup.onBack().run();
    }
}
