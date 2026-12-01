package pl.dcplugins.crates.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.util.ItemBuilder;

public abstract class AbstractCrateGui implements CrateGui, InventoryHolder {

    protected Inventory inventory;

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

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
