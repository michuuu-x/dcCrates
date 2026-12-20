package pl.dcplugins.crates.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Lista do wyboru klucza albo skrzynki (zamiast wpisywania ID na czacie), ze stronami. Pozycja ma wygląd
 * prawdziwego przedmiotu (klucz / blok skrzynki), a nazwę i opis z pliku menu ({@code <id>}, {@code <name>}).
 * Kliknięcie przekazuje ID do {@code onSelect}. Wygląd w menus/key-select.yml i menus/crate-select.yml.
 */
public class IdSelectGui extends AbstractListGui {

    /** Co wybieramy - wskazuje plik menu. */
    public enum Type {
        KEY("key-select"),
        CRATE("crate-select");

        private final String menu;

        Type(String menu) {
            this.menu = menu;
        }
    }

    private final GuiConfig guiConfig;
    private final Type type;
    private final List<String> ids;
    private final Function<String, ItemStack> icon;
    private final Function<String, String> nameOf;
    private final String selected;
    private final Consumer<String> onSelect;
    private final Runnable onBack;

    /**
     * @param icon     przedmiot pozycji (klucz / blok skrzynki) dla ID
     * @param nameOf   wyświetlana nazwa ({@code <name>}) dla ID
     * @param selected aktualnie wybrane ID (wyróżnione) albo {@code null}
     * @param onSelect wywoływane z klikniętym ID
     * @param onBack   powrót do edytora bez zmian
     */
    public IdSelectGui(GuiConfig guiConfig, Type type, List<String> ids, Function<String, ItemStack> icon,
                       Function<String, String> nameOf, String selected, Consumer<String> onSelect,
                       Runnable onBack, int page) {
        this.guiConfig = guiConfig;
        this.type = type;
        this.ids = ids;
        this.icon = icon;
        this.nameOf = nameOf;
        this.selected = selected;
        this.onSelect = onSelect;
        this.onBack = onBack;
        build(guiConfig, type.menu, ids, page, Map.of());
    }

    @Override
    protected ItemStack entry(String id) {
        boolean isSelected = id.equals(selected);
        Map<String, String> placeholders = Map.of("id", id, "name", nameOf.apply(id));
        return new ItemBuilder(icon.apply(id))
                .name(section.getString("entry-name", "<name>"), placeholders)
                .lore(lore(isSelected ? "selected-lore" : "entry-lore", placeholders))
                .glow(isSelected && section.getBoolean("selected-glow", true))
                .build();
    }

    @Override
    protected void onEntryClick(String id, ClickType click, Player player) {
        onSelect.accept(id);
    }

    @Override
    protected void openPage(Player player, int target) {
        player.openInventory(new IdSelectGui(guiConfig, type, ids, icon, nameOf, selected, onSelect, onBack, target)
                .getInventory());
    }

    @Override
    protected void onBack(Player player) {
        onBack.run();
    }
}
