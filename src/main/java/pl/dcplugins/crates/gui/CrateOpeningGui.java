package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.List;
import java.util.Map;

/**
 * Osobne menu animacji otwierania w trybie GUI (menus/opening.yml). Ruletka kręci się w nim zamiast
 * w podglądzie skrzynki, więc w trakcie animacji nie ma przycisków, którymi dałoby się otworzyć
 * skrzynkę drugi raz. Wszystkie kliknięcia są blokowane, a przy {@code lock-while-rolling}
 * menu nie da się zamknąć, dopóki ruletka się kręci.
 */
public class CrateOpeningGui extends AbstractCrateGui {

    private static final int ROW = 9;
    private static final int MAX_SIZE = 54;

    /** Domyślne {@code close-delay-ticks}: 2 s na obejrzenie wygranej. */
    private static final long DEFAULT_CLOSE_DELAY = 40;

    private final List<Integer> rouletteSlots;
    private final int finalSlot;
    private final long closeDelayTicks;

    public CrateOpeningGui(JavaPlugin plugin, GuiConfig guiConfig, Crate crate) {
        ConfigurationSection section = guiConfig.raw().getConfigurationSection("opening");
        if (section == null) section = new org.bukkit.configuration.MemoryConfiguration();
        // Blokada zdejmowana po zatrzymaniu ruletki (CrateOpenService)
        if (section.getBoolean("lock-while-rolling", true)) lockClose(plugin);
        this.closeDelayTicks = section.getLong("close-delay-ticks", DEFAULT_CLOSE_DELAY);

        int size = Math.clamp(section.getInt("size", 27) / ROW * ROW, ROW, MAX_SIZE);
        create(TextUtil.parse(section.getString("title", ""), Map.of("crate_name", crate.getDisplayName())), size);

        this.rouletteSlots = section.getIntegerList("roulette-slots").stream()
                .filter(slot -> slot >= 0 && slot < size).toList();
        int configuredFinal = section.getInt("final-slot", 13);
        this.finalSlot = configuredFinal >= 0 && configuredFinal < size ? configuredFinal
                : (rouletteSlots.isEmpty() ? 0 : rouletteSlots.get(rouletteSlots.size() / 2));

        Material filler = Material.matchMaterial(section.getString("filler-material", ""));
        if (filler != null && !filler.isAir()) {
            ItemStack fillerItem = new ItemBuilder(filler).name(" ").build();
            for (int slot = 0; slot < size; slot++) {
                if (!rouletteSlots.contains(slot) && slot != finalSlot) inventory.setItem(slot, fillerItem);
            }
        }
        Material marker = Material.matchMaterial(section.getString("marker-material", ""));
        if (marker != null && !marker.isAir()) {
            ItemStack markerItem = new ItemBuilder(marker).name(" ").build();
            for (int slot : section.getIntegerList("marker-slots")) {
                if (slot >= 0 && slot < size && !rouletteSlots.contains(slot) && slot != finalSlot) {
                    inventory.setItem(slot, markerItem);
                }
            }
        }
    }

    public List<Integer> rouletteSlots() {
        return rouletteSlots;
    }

    public int finalSlot() {
        return finalSlot;
    }

    /** Po ilu tickach od wylosowania menu zamyka się samo ({@code 0} = zostaje otwarte). */
    public long closeDelayTicks() {
        return closeDelayTicks;
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
    }
}
