package pl.dcplugins.crates.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;

public abstract class AbstractCrateGui implements CrateGui, InventoryHolder {

    /** Wygląd przycisku powrotu do menu głównego edytora - wspólny dla wszystkich menu (menus/global.yml). */
    private static final String MAIN_MENU_BUTTON = "global.main-menu-button";
    private static final int NO_SLOT = -1;

    protected Inventory inventory;
    private int mainMenuSlot = NO_SLOT;

    protected Inventory create(Component title, int size) {
        this.inventory = org.bukkit.Bukkit.createInventory(this, size, title);
        return inventory;
    }

    protected void fillBorder(Material material) {
        ItemStack filler = new ItemBuilder(material).name(" ").build();
        int size = inventory.getSize();
        for (int i = 0; i < size; i++) {
            if (i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, filler);
            }
        }
    }

    /**
     * Przycisk powrotu do menu głównego edytora w slocie {@code main-menu-slot} z pliku menu
     * ({@code -1} albo slot poza menu = bez przycisku). Kliknięcie obsługuje InventoryListener.
     */
    protected void placeMainMenuButton(GuiConfig guiConfig, ConfigurationSection section) {
        int slot = section.getInt("main-menu-slot", NO_SLOT);
        if (slot < 0 || slot >= inventory.getSize()) return;
        ConfigurationSection button = guiConfig.raw().getConfigurationSection(MAIN_MENU_BUTTON);
        Material material = button != null ? Material.matchMaterial(button.getString("material", "")) : null;
        inventory.setItem(slot, new ItemBuilder(material != null ? material : Material.COMPASS)
                .name(button != null ? button.getString("name", "") : "")
                .lore(button != null ? button.getStringList("lore") : java.util.List.of())
                .build());
        mainMenuSlot = slot;
    }

    /** Czy {@code slot} to przycisk powrotu do menu głównego edytora. */
    public boolean isMainMenuSlot(int slot) {
        return mainMenuSlot != NO_SLOT && slot == mainMenuSlot;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
