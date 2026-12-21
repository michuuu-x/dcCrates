package pl.dcplugins.crates.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.util.ItemBuilder;

public abstract class AbstractCrateGui implements CrateGui, InventoryHolder {

    /** Wygląd przycisku powrotu do menu głównego edytora - wspólny dla wszystkich menu (menus/global.yml). */
    private static final String MAIN_MENU_BUTTON = "global.main-menu-button";
    private static final int NO_SLOT = -1;

    protected Inventory inventory;
    private int mainMenuSlot = NO_SLOT;
    /** Plugin do ponownego otwarcia menu, gdy zamykanie jest zablokowane; {@code null} = bez blokady. */
    private JavaPlugin closeLockPlugin;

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

    /**
     * Blokuje zamykanie menu przez gracza (Escape / E): menu otwiera się z powrotem tick później.
     * Zamknięcia z innych powodów (wyjście z serwera, śmierć, inne menu) nie są blokowane.
     */
    protected void lockClose(JavaPlugin plugin) {
        this.closeLockPlugin = plugin;
    }

    /** Zdejmuje blokadę z {@link #lockClose} - od teraz gracz może zamknąć menu. */
    public void unlockClose() {
        this.closeLockPlugin = null;
    }

    /**
     * Zamyka menu graczowi po {@code ticks} tickach, jeśli wciąż ma je otwarte (nie zamyka menu, które otworzył
     * w międzyczasie); {@code ticks <= 0} = menu zostaje otwarte.
     */
    public void closeLater(JavaPlugin plugin, Player player, long ticks) {
        if (ticks <= 0) return;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && player.getOpenInventory().getTopInventory() == inventory) {
                player.closeInventory();
            }
        }, ticks);
    }

    @Override
    public void onClose(Player player, InventoryCloseEvent.Reason reason) {
        JavaPlugin plugin = closeLockPlugin;
        if (plugin == null || reason != InventoryCloseEvent.Reason.PLAYER) {
            onClose(player);
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (closeLockPlugin != null && player.isOnline()) player.openInventory(inventory);
        });
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
