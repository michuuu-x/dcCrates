package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wspólna lista tekstowych pozycji (modele, animacje) ze stronami: pozycje wewnątrz ramki, przyciski
 * poprzedniej / następnej strony, powrotu i menu głównego oraz informacja o pustej liście. Klucze
 * (title, size, border-material, empty-*, previous-*, next-*, back-*, main-menu-slot) są takie same
 * w każdym pliku menu listy. Podklasa rysuje pozycję i obsługuje jej kliknięcie.
 */
public abstract class AbstractListGui extends AbstractCrateGui {

    private final Map<Integer, String> entryBySlot = new HashMap<>();
    protected ConfigurationSection section;
    protected int page;
    private int previousSlot = -1;
    private int nextSlot = -1;
    private int backSlot = -1;

    /** Rysuje menu; wywoływane na końcu konstruktora podklasy, gdy jej pola są już ustawione. */
    protected void build(GuiConfig guiConfig, String menu, List<String> entries, int requestedPage,
                         Map<String, String> titlePlaceholders) {
        this.section = guiConfig.raw().getConfigurationSection(menu);
        int size = section.getInt("size", 54);
        List<Integer> slots = innerSlots(size);
        int pages = Math.max(1, (entries.size() + slots.size() - 1) / Math.max(1, slots.size()));
        this.page = Math.clamp(requestedPage, 0, pages - 1);

        Map<String, String> placeholders = new HashMap<>(titlePlaceholders);
        placeholders.put("page", String.valueOf(page + 1));
        placeholders.put("pages", String.valueOf(pages));
        create(TextUtil.parse(section.getString("title", ""), placeholders), size);
        fillBorder(material("border-material", Material.BLACK_STAINED_GLASS_PANE));

        int from = page * slots.size();
        for (int i = 0; i < slots.size() && from + i < entries.size(); i++) {
            String entry = entries.get(from + i);
            inventory.setItem(slots.get(i), entry(entry));
            entryBySlot.put(slots.get(i), entry);
        }
        if (entries.isEmpty()) {
            inventory.setItem(section.getInt("empty-slot", 22), button(emptyButton(), Material.BARRIER));
        }

        previousSlot = page > 0 ? section.getInt("previous-slot", 48) : -1;
        nextSlot = page < pages - 1 ? section.getInt("next-slot", 50) : -1;
        backSlot = section.getInt("back-slot", 45);
        if (previousSlot >= 0) inventory.setItem(previousSlot, button("previous", Material.ARROW));
        if (nextSlot >= 0) inventory.setItem(nextSlot, button("next", Material.ARROW));
        inventory.setItem(backSlot, button("back", Material.ARROW));
        placeMainMenuButton(guiConfig, section);
    }

    /** Aktualna strona (od 0). */
    public int getPage() {
        return page;
    }

    /** Przedmiot pozycji listy. */
    protected abstract ItemStack entry(String entry);

    /** Kliknięcie pozycji listy. */
    protected abstract void onEntryClick(String entry, ClickType click, Player player);

    /** Otwiera tę samą listę na innej stronie. */
    protected abstract void openPage(Player player, int page);

    /** Przycisk powrotu. */
    protected abstract void onBack(Player player);

    /** Prefiks kluczy informacji o pustej liście ({@code <prefix>-material}, {@code -name}, {@code -lore}). */
    protected String emptyButton() {
        return "empty";
    }

    /** Kliknięcie slotu spoza listy i przycisków stron (np. własny przycisk podklasy); {@code true} = obsłużone. */
    protected boolean onOtherClick(int slot, ClickType click, Player player) {
        return false;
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

    /** Linie opisu z pliku menu z podmienionymi placeholderami. */
    protected List<String> lore(String path, Map<String, String> placeholders) {
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList(path)) {
            for (Map.Entry<String, String> placeholder : placeholders.entrySet()) {
                line = line.replace("<" + placeholder.getKey() + ">", placeholder.getValue());
            }
            lore.add(line);
        }
        return lore;
    }

    protected Material material(String path, Material fallback) {
        Material material = Material.matchMaterial(section.getString(path, ""));
        return material == null ? fallback : material;
    }

    protected ItemStack button(String prefix, Material fallback) {
        return new ItemBuilder(material(prefix + "-material", fallback))
                .name(section.getString(prefix + "-name", ""))
                .lore(section.getStringList(prefix + "-lore"))
                .build();
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        String entry = entryBySlot.get(slot);
        if (entry != null) {
            onEntryClick(entry, event.getClick(), player);
        } else if (slot == backSlot) {
            onBack(player);
        } else if (slot == previousSlot) {
            openPage(player, page - 1);
        } else if (slot == nextSlot) {
            openPage(player, page + 1);
        } else {
            onOtherClick(slot, event.getClick(), player);
        }
    }
}
